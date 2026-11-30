package io.github.roony11_1.specification.spring;

import java.util.List;
import java.util.Objects;

import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.specification.core.converter.IValueConverter;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterExpression;
import io.github.roony11_1.specification.core.filter.FilterableFields;
import io.github.roony11_1.specification.core.filter.FilterableModel;
import io.github.roony11_1.specification.jpa.JpaPredicateBuilder;
import io.github.roony11_1.specification.jpa.PathResolver;

/**
 * Construye una {@link Specification} de Spring Data JPA a partir de las
 * condiciones de filtro de roony-specification-core.
 * <p>
 * Es el puente entre {@link FilterConditions} / {@link FilterExpression} y
 * {@code Specification}: delega la generacion del {@code Predicate} en
 * {@link JpaPredicateBuilder} (roony-specification-jpa) sin duplicar logica
 * de paths ni conversion de valores.
 * <p>
 * <b>No es thread-safe.</b> Es un builder mutable: {@link #withCondition},
 * {@link #withConditions}, {@link #withExpression}, {@link #withConverter},
 * {@link #withPathResolver} y {@link #withFilterable} mutan la instancia y
 * devuelven {@code this}. No debe compartirse entre hilos ni registrarse como
 * bean singleton de Spring. En aplicaciones Spring usar
 * {@link FilterSpecificationBuilderFactory} (bean singleton que entrega un
 * builder nuevo por llamada) en lugar de inyectar un
 * {@code FilterSpecificationBuilder}. Cada {@link Specification} producida por
 * {@link #build()} es inmutable y no retiene referencias a este builder.
 * <p>
 * <b>Condiciones:</b> las condiciones se acumulan como <b>AND</b>
 * ({@link FilterConditions}); para <b>OR</b>/<b>NOT</b>/agrupacion usar
 * {@link FilterExpression} ({@link #withExpression} / {@link #build(FilterExpression)}),
 * que se combina con las condiciones acumuladas mediante <b>AND</b>. Vacio ->
 * {@code cb.conjunction()}. La conversion {@code Map<String, String> ->
 * FilterConditions} pertenece a roony-specification-query-params y queda fuera
 * de este modulo.
 * <p>
 * <b>Allowlist (opcional):</b> {@link #withFilterable} valida que cada hoja
 * {@link FilterCondition} use un campo filtrable y un operador permitido
 * ({@code INVALID_FIELD} / {@code INVALID_OPERATOR}, <b>default-deny</b>),
 * recorriendo todo el arbol {@link FilterExpression}; los alias se resuelven
 * para validar pero <b>no</b> se reescribe {@code FilterCondition.field} (JPA
 * necesita el nombre interno; la normalizacion la hace aguas arriba). La
 * allowlist <b>no</b> es control de acceso a la base de datos ni sustituye a
 * la autorizacion; no es {@code Hibernate @Filter}. No se concatena SQL. Ver
 * {@link FilterableFields}.
 * <p>
 * <b>Semantica SQL</b>: se hereda de JPA/Criteria (logica trivalente SQL,
 * <b>3VL</b>); no se promete equivalencia con {@code InMemoryFilter}.
 *
 * @param <T> tipo de la entidad
 */
public class FilterSpecificationBuilder<T>
{
    /** Condiciones acumuladas (AND plano). Mutable; se copia en defensa. */
    private final FilterConditions conditions = new FilterConditions();

    /** Conversor de valores; {@code null} -> {@code DefaultValueConverter}. */
    private IValueConverter converter;

    /** Resolucion de paths; {@code null} -> {@code PathResolver.defaultResolver()}. */
    private PathResolver pathResolver;

    /** Expresion logica combinada con las condiciones mediante AND; {@code null} si no hay. */
    private FilterExpression expression;

    /** Allowlist opcional; {@code null} -> sin validacion. */
    private FilterableFields filterableFields;

    /** Crea un builder sin condiciones ni expresion. */
    public FilterSpecificationBuilder()
    {
    }

    /**
     * Crea un builder con las condiciones dadas (AND plano).
     * Se hace una copia defensiva: mutar el argumento despues no afecta al builder.
     * {@code null} -> sin condiciones.
     */
    public FilterSpecificationBuilder(FilterConditions conditions)
    {
        copyConditions(conditions);
    }

    /**
     * Crea un builder con las condiciones dadas (AND plano).
     * Se hace una copia defensiva. {@code null} -> sin condiciones; elemento
     * {@code null} no permitido.
     */
    public FilterSpecificationBuilder(List<FilterCondition> conditions)
    {
        if (conditions != null)
            this.conditions.addAll(conditions);
    }

    /** Crea un builder con una {@link FilterExpression} (AND + OR + NOT). {@code null} se ignora. */
    public FilterSpecificationBuilder(FilterExpression expression)
    {
        this.expression = expression;
    }

    /** Crea un builder con un {@link IValueConverter} custom. {@code null} -> conversor por defecto. */
    public FilterSpecificationBuilder(IValueConverter converter)
    {
        this.converter = converter;
    }

    /** Crea un builder con condiciones y {@link IValueConverter}. Copia defensiva; {@code null} condiciones -> vacio. */
    public FilterSpecificationBuilder(FilterConditions conditions, IValueConverter converter)
    {
        copyConditions(conditions);
        this.converter = converter;
    }

    /** Crea un builder con condiciones, {@link IValueConverter} y {@link PathResolver}. Copia defensiva. */
    public FilterSpecificationBuilder(FilterConditions conditions, IValueConverter converter, PathResolver pathResolver)
    {
        copyConditions(conditions);
        this.converter = converter;
        this.pathResolver = pathResolver;
    }

    /** Atajo para obtener un builder nuevo. Equivalente a {@code new FilterSpecificationBuilder<T>()}. */
    public static <T> FilterSpecificationBuilder<T> builder()
    {
        return new FilterSpecificationBuilder<>();
    }

    /** {@link Specification} one-shot con una unica condicion. */
    public static <T> Specification<T> specification(FilterCondition condition)
    {
        return new FilterSpecificationBuilder<T>().withCondition(condition).build();
    }

    /** {@link Specification} one-shot con condiciones (AND plano). */
    public static <T> Specification<T> specification(FilterConditions conditions)
    {
        return new FilterSpecificationBuilder<T>(conditions).build();
    }

    /** {@link Specification} one-shot con lista de condiciones (AND plano). */
    public static <T> Specification<T> specification(List<FilterCondition> conditions)
    {
        return new FilterSpecificationBuilder<T>(conditions).build();
    }

    /** {@link Specification} one-shot con una {@link FilterExpression}. */
    public static <T> Specification<T> specification(FilterExpression expression)
    {
        return new FilterSpecificationBuilder<T>(expression).build();
    }

    /**
     * Anade una condicion. {@code null} no permitido.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withCondition(FilterCondition condition)
    {
        conditions.add(condition);
        return this;
    }

    /**
     * Anade condiciones (AND plano). {@code null} lista -> no-op; elemento
     * {@code null} no permitido. No muta el argumento.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withConditions(List<FilterCondition> conditions)
    {
        if (conditions != null)
            this.conditions.addAll(conditions);
        return this;
    }

    /**
     * Anade las condiciones de un {@link FilterConditions}. {@code null} -> no-op;
     * se copia; no muta el argumento.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withConditions(FilterConditions conditions)
    {
        copyConditions(conditions);
        return this;
    }

    /**
     * Fija una {@link FilterExpression} (AND + OR + NOT) combinada con las
     * condiciones acumuladas mediante AND. {@code null} -> se ignora.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withExpression(FilterExpression expression)
    {
        if (expression != null)
            this.expression = expression;
        return this;
    }

    /**
     * Fija un {@link IValueConverter} custom. {@code null} -> conversor por defecto.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withConverter(IValueConverter converter)
    {
        this.converter = converter;
        return this;
    }

    /**
     * Fija un {@link PathResolver}. {@code null} -> {@code PathResolver.defaultResolver()}.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withPathResolver(PathResolver pathResolver)
    {
        this.pathResolver = pathResolver;
        return this;
    }

    /**
     * Activa la allowlist con un {@link FilterableFields} ya construido. {@code null} -> sin validacion.
     * @return {@code this}
     */
    public FilterSpecificationBuilder<T> withFilterable(FilterableFields fields)
    {
        this.filterableFields = fields;
        return this;
    }

    /** Activa la allowlist con {@code FilterableFields.of(entityType)}. @return {@code this} */
    public FilterSpecificationBuilder<T> withFilterable(Class<T> entityType)
    {
        Objects.requireNonNull(entityType, "entityType must not be null");
        this.filterableFields = FilterableFields.of(entityType);
        return this;
    }

    /** Activa la allowlist con {@code FilterableFields.of(entityType, model)}. @return {@code this} */
    public FilterSpecificationBuilder<T> withFilterable(Class<T> entityType, FilterableModel model)
    {
        Objects.requireNonNull(entityType, "entityType must not be null");
        this.filterableFields = FilterableFields.of(entityType, model);
        return this;
    }

    /** Construye una {@link Specification}. Nunca {@code null}; vacio -> {@code cb.conjunction()}. */
    public Specification<T> build()
    {
        return buildInternal(mergeExpressions(this.expression, null));
    }

    /**
     * Variante one-shot: construye combinando (AND) las condiciones acumuladas,
     * la expresion fijada con {@link #withExpression} y {@code expression},
     * <b>sin mutar</b> este builder. {@code null} -> se ignora.
     */
    public Specification<T> build(FilterExpression expression)
    {
        return buildInternal(mergeExpressions(this.expression, expression));
    }

    private Specification<T> buildInternal(FilterExpression expression)
    {
        List<FilterCondition> snapshot = conditions.getConditions();
        FilterExpression effective = combineConditions(snapshot, expression);

        if (filterableFields != null)
            filterableFields.validateExpression(effective);

        JpaPredicateBuilder delegate =
            new JpaPredicateBuilder(converter, pathResolver);

        return (root, query, cb) -> delegate.toPredicate(root, query, cb, effective);
    }

    private void copyConditions(FilterConditions source)
    {
        if (source == null)
            return;
        this.conditions.addAll(source.getConditions());
    }

    /** Combina la expresion fijada con la one-shot mediante AND. */
    private static FilterExpression mergeExpressions(FilterExpression fixed, FilterExpression oneShot)
    {
        if (fixed == null)
            return oneShot;
        if (oneShot == null)
            return fixed;
        return FilterExpression.and(fixed, oneShot);
    }

    /** Replica la combinacion de roony-specification-jpa: condiciones (AND) + expresion. */
    private static FilterExpression combineConditions(List<FilterCondition> conditions, FilterExpression expression)
    {
        FilterExpression conditionsExpression = FilterConditions.copyOf(conditions).toExpression();

        if (expression == null)
            return conditionsExpression;
        if (conditions.isEmpty())
            return expression;
        return FilterExpression.and(conditionsExpression, expression);
    }
}
