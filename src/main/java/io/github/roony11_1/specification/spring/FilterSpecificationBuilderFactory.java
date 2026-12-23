package io.github.roony11_1.specification.spring;

import java.util.List;

import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterPolicy;
import org.springframework.data.jpa.domain.Specification;

/**
 * Factoria de {@link FilterSpecificationBuilder}.
 * <p>
 * {@link FilterSpecificationBuilder} es <b>mutable</b> y <b>no thread-safe</b>,
 * por lo que no debe exponerse como bean singleton ni compartirse entre hilos.
 * Esta factoria es <b>sin estado</b> y <b>thread-safe</b>: cada llamada devuelve
 * un builder <b>nuevo</b> listo para usar, con ownership exclusivo del llamador.
 * <p>
 * En Spring se registra como bean singleton
 * ({@code RoonySpecificationAutoConfiguration}); es preferible inyectar esta
 * factoria (o un {@code ObjectProvider<FilterSpecificationBuilder>}) a inyectar
 * un {@code FilterSpecificationBuilder}. Una alternativa equivalente seria
 * {@code @Scope("prototype")}; se elige factoria por claridad y porque funciona
 * inyectandola en un singleton sin {@code ObjectProvider}. Cada builder devuelto
 * es de un solo uso; la {@link Specification} que produce {@code build()} es
 * inmutable.
 */
public class FilterSpecificationBuilderFactory
{
    private final FilterPolicy defaultPolicy;

    public FilterSpecificationBuilderFactory()
    {
        this(FilterPolicy.STRICT);
    }

    public FilterSpecificationBuilderFactory(FilterPolicy defaultPolicy)
    {
        this.defaultPolicy = defaultPolicy != null ? defaultPolicy : FilterPolicy.STRICT;
    }

    /** @return politica global configurada para esta factoria. */
    public FilterPolicy defaultPolicy()
    {
        return defaultPolicy;
    }

    /** @return un {@link FilterSpecificationBuilder} nuevo, sin condiciones. */
    public <T> FilterSpecificationBuilder<T> create()
    {
        return new FilterSpecificationBuilder<>(defaultPolicy);
    }

    /**
     * @param entityType tipo de entidad para la allowlist del builder (la clase
     *        se pasa directa; el builder resuelve {@code @FilterMode} y el
     *        override {@code policy(...)})
     * @return un {@link FilterSpecificationBuilder} nuevo, sin condiciones
     */
    public <T> FilterSpecificationBuilder<T> create(Class<T> entityType)
    {
        return new FilterSpecificationBuilder<>(entityType, defaultPolicy);
    }

    /** @return un {@link FilterSpecificationBuilder} nuevo con condiciones (AND plano); copia defensiva; {@code null} -> vacio. */
    public <T> FilterSpecificationBuilder<T> create(FilterConditions conditions)
    {
        return new FilterSpecificationBuilder<>(conditions, defaultPolicy);
    }

    /** @return builder nuevo con condiciones y entidad; copia defensiva; {@code null} -> vacio. */
    public <T> FilterSpecificationBuilder<T> create(FilterConditions conditions, Class<T> entityType)
    {
        return new FilterSpecificationBuilder<>(conditions, entityType, defaultPolicy);
    }

    /** @return un {@link FilterSpecificationBuilder} nuevo con lista de condiciones; copia defensiva; {@code null} -> vacio. */
    public <T> FilterSpecificationBuilder<T> create(List<FilterCondition> conditions)
    {
        return new FilterSpecificationBuilder<>(conditions, defaultPolicy);
    }

    /** @return builder nuevo con lista de condiciones y entidad; copia defensiva; {@code null} -> vacio. */
    public <T> FilterSpecificationBuilder<T> create(List<FilterCondition> conditions, Class<T> entityType)
    {
        return new FilterSpecificationBuilder<>(conditions, entityType, defaultPolicy);
    }
}
