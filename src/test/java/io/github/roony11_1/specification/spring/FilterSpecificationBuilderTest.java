package io.github.roony11_1.specification.spring;

import io.github.roony11_1.specification.core.exceptions.FilterException;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterExpression;
import io.github.roony11_1.specification.core.filter.FilterMode;
import io.github.roony11_1.specification.core.filter.FilterOperator;
import io.github.roony11_1.specification.core.filter.FilterPolicy;
import io.github.roony11_1.specification.core.filter.Filterable;
import io.github.roony11_1.specification.core.filter.FilterableFields;
import io.github.roony11_1.specification.core.filter.NotFilterable;
import io.github.roony11_1.specification.jpa.PathResolver;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FilterSpecificationBuilderTest 
{
    private final CriteriaBuilder cb = mock(CriteriaBuilder.class);
    private final Root<Object> root = mock(Root.class);
    private final CriteriaQuery<Object> query = mock(CriteriaQuery.class);
    private final Predicate predicate = mock(Predicate.class);

    @SuppressWarnings("unchecked")
    private void stubPath(String field, Class<?> javaType) 
    {
        Path<Object> path = mock(Path.class);
        when(path.getJavaType()).thenReturn((Class) javaType);
        String[] parts = field.split("\\.");
        Path<Object> current = root;
        for (int i = 0; i < parts.length; i++) {
            Path<Object> next = (i == parts.length - 1) ? path : mock(Path.class);
            when(current.get(parts[i])).thenReturn(next);
            current = next;
        }
    }

    @Test
    void buildSinCondicionesDevuelveConjuncion() 
    {
        when(cb.conjunction()).thenReturn(predicate);

        Specification<Object> specification = new FilterSpecificationBuilder<Object>().build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).conjunction();
    }

    @Test
    void buildConCondicionDirectaDelegaEnJpaPredicateBuilder() 
    {
        var builder = new FilterSpecificationBuilder<Object>()
                .withCondition(new FilterCondition("id", FilterOperator.EQ, "5"));

        stubPath("id", Long.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<Object> specification = builder.build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).equal(any(), eq(5L));
    }

    @Test
    void buildConListaDeCondiciones() 
    {
        var builder = new FilterSpecificationBuilder<Object>()
                .withConditions(List.of(
                        new FilterCondition("id", FilterOperator.EQ, "5"),
                        new FilterCondition("activo", FilterOperator.EQ, "true")));

        stubPath("id", Long.class);
        stubPath("activo", Boolean.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.equal(any(), eq(true))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<Object> specification = builder.build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).and(any(Predicate[].class));
    }

    @Test
    void buildConFilterConditionsConCampoAnidado() 
    {
        FilterConditions conditions = new FilterConditions()
                .add(new FilterCondition("sucursal.nombre", FilterOperator.EQ, "Central"));

        var builder = new FilterSpecificationBuilder<Object>().withConditions(conditions);

        stubPath("sucursal.nombre", String.class);
        when(cb.equal(any(), eq("Central"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<Object> specification = builder.build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).equal(any(), eq("Central"));
    }

    // ---- Paso 3: copia defensiva, nulls, no-mutacion ----

    @Test
    void constructorConFilterConditionsCopiaDefensiva() 
    {
        FilterConditions conditions = new FilterConditions()
                .add(new FilterCondition("id", FilterOperator.EQ, "5"));
        var builder = new FilterSpecificationBuilder<Object>(conditions);

        conditions.add(new FilterCondition("activo", FilterOperator.EQ, "true")); // no debe afectar

        when(cb.conjunction()).thenReturn(predicate);
        stubPath("id", Long.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        builder.build().toPredicate(root, query, cb);
        verify(cb).equal(any(), eq(5L));
    }

    @Test
    void nullsSonTolerados() 
    {
        var builder = new FilterSpecificationBuilder<Object>((FilterConditions) null)
                .withConditions((List<FilterCondition>) null)
                .withConditions((FilterConditions) null)
                .withExpression(null)
                .withConverter(null)
                .withPathResolver(null)
                .withFilterable((FilterableFields) null);

        when(cb.conjunction()).thenReturn(predicate);
        assertThat(builder.build().toPredicate(root, query, cb)).isSameAs(predicate);
    }

    @Test
    void withConditionsNoMutaElArgumento() 
    {
        List<FilterCondition> input = new ArrayList<>();
        input.add(new FilterCondition("id", FilterOperator.EQ, "5"));
        var builder = new FilterSpecificationBuilder<Object>().withConditions(input);

        input.add(new FilterCondition("activo", FilterOperator.EQ, "true")); // no debe afectar

        stubPath("id", Long.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        builder.build().toPredicate(root, query, cb);
        verify(cb).equal(any(), eq(5L));
    }

    // ---- Paso 4: FilterExpression AND + OR + NOT ----

    @Test
    void withExpressionOrSeCombinaConCondicionesPorAnd() 
    {
        Predicate eqPredicate = mock(Predicate.class);
        Predicate orPredicate = mock(Predicate.class);
        Predicate andPredicate = mock(Predicate.class);

        var builder = new FilterSpecificationBuilder<Object>()
                .withCondition(new FilterCondition("activo", FilterOperator.EQ, "true"))
                .withExpression(FilterExpression.or(
                        FilterExpression.condition(new FilterCondition("nombre", FilterOperator.EQ, "Ana")),
                        FilterExpression.condition(new FilterCondition("nombre", FilterOperator.EQ, "Beto"))));

        stubPath("activo", Boolean.class);
        stubPath("nombre", String.class);
        when(cb.equal(any(), eq(true))).thenReturn(eqPredicate);
        when(cb.equal(any(), eq("Ana"))).thenReturn(orPredicate);
        when(cb.equal(any(), eq("Beto"))).thenReturn(orPredicate);
        when(cb.or(any(Predicate[].class))).thenReturn(orPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(andPredicate);

        Specification<Object> specification = builder.build();
        assertThat(specification.toPredicate(root, query, cb)).isSameAs(andPredicate);
        verify(cb).or(any(Predicate[].class));
        verify(cb, atLeastOnce()).and(any(Predicate[].class));
    }

    @Test
    void buildConExpresionOneShotNoMutaElBuilder() 
    {
        Predicate conjunction = mock(Predicate.class);
        var builder = new FilterSpecificationBuilder<Object>();

        FilterExpression not = FilterExpression.not(
                FilterExpression.condition(new FilterCondition("nombre", FilterOperator.EQ, "Ana")));

        stubPath("nombre", String.class);
        when(cb.equal(any(), eq("Ana"))).thenReturn(predicate);
        when(cb.not(any())).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        when(cb.conjunction()).thenReturn(conjunction);

        builder.build(not); // one-shot

        // el builder no se muta: siguiente build sin expresion -> conjunction
        assertThat(builder.build().toPredicate(root, query, cb)).isSameAs(conjunction);
    }

    // ---- Paso 5: allowlist FilterableFields ----

    @Test
    void withFilterableRechazaCampoNoFiltrable() 
    {
        var builder = new FilterSpecificationBuilder<Entidad>()
                .withCondition(new FilterCondition("secreto", FilterOperator.EQ, "x"))
                .withFilterable(Entidad.class);

        assertThatThrownBy(builder::build).isInstanceOf(FilterException.class);
    }

    @Test
    void withFilterableAceptaCampoFiltrable() 
    {
        var builder = new FilterSpecificationBuilder<Entidad>()
                .withCondition(new FilterCondition("nombre", FilterOperator.EQ, "Ana"))
                .withFilterable(Entidad.class);

        stubPath("nombre", String.class);
        when(cb.equal(any(), eq("Ana"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        // build no lanza; la allowlist valida la hoja
        assertThat(builder.build()).isNotNull();
    }

    @Test
    void withFilterableNoAbreCampoEnNotNiOr() 
    {
        var builder = new FilterSpecificationBuilder<Entidad>()
                .withExpression(FilterExpression.not(
                        FilterExpression.condition(new FilterCondition("secreto", FilterOperator.EQ, "x"))))
                .withFilterable(Entidad.class);

        assertThatThrownBy(builder::build).isInstanceOf(FilterException.class);
    }

    // ---- Paso 6/7: converter + PathResolver ----

    @Test
    void withPathResolverCustom() 
    {
        PathResolver resolver = (path, field) -> path; // no-op custom
        var builder = new FilterSpecificationBuilder<Object>()
                .withCondition(new FilterCondition("id", FilterOperator.EQ, "5"))
                .withPathResolver(resolver);

        stubPath("id", Long.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        assertThat(builder.build().toPredicate(root, query, cb)).isSameAs(predicate);
    }

    // ---- Paso 8: factories estaticas ----

    @Test
    void factoriesEstaticas() 
    {
        assertThat(FilterSpecificationBuilder.builder()).isNotNull();
        assertThat(FilterSpecificationBuilder.specification(new FilterCondition("id", FilterOperator.EQ, "5"))).isNotNull();
        assertThat(FilterSpecificationBuilder.specification(new FilterConditions())).isNotNull();
        assertThat(FilterSpecificationBuilder.specification(List.of(new FilterCondition("id", FilterOperator.EQ, "5")))).isNotNull();
        assertThat(FilterSpecificationBuilder.specification(FilterExpression.and())).isNotNull();
    }

    // ---- Factory bean ----

    @Test
    void factoryDevuelveBuilderNuevoPorLlamada() {
        FilterSpecificationBuilderFactory factory = new FilterSpecificationBuilderFactory();
        FilterSpecificationBuilder<Object> a = factory.create();
        FilterSpecificationBuilder<Object> b = factory.create();
        assertThat(a).isNotSameAs(b);
    }

    // ---- Ergonomia (AbstractFilterBuilder) ----

    @Test
    void withWhenPredicateOmiteNullYPredicadoFalsoYAplicaCuandoPasa() 
    {
        AtomicInteger calls = new AtomicInteger();

        var builder = new FilterSpecificationBuilder<Object>()
                .withWhen((String) null, v -> !v.isBlank(), v -> {
                    calls.incrementAndGet();
                    return new FilterCondition("nombre", FilterOperator.EQ, v);
                })
                .withWhen("   ", v -> !v.isBlank(), v -> {
                    calls.incrementAndGet();
                    return new FilterCondition("nombre", FilterOperator.EQ, v);
                })
                .withWhen("Ana", v -> !v.isBlank(), v -> {
                    calls.incrementAndGet();
                    return new FilterCondition("nombre", FilterOperator.EQ, v);
                });

        stubPath("nombre", String.class);
        when(cb.equal(any(), eq("Ana"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        assertThat(builder.build().toPredicate(root, query, cb)).isSameAs(predicate);
        assertThat(calls.get()).isEqualTo(1);
        verify(cb).equal(any(), eq("Ana"));
        verify(cb, never()).conjunction();
    }

    @Test
    void withWhenBooleanoYWithGroupSeValidanConAllowlist() 
    {
        var builder = new FilterSpecificationBuilder<Entidad>()
                .withWhen(true, () -> new FilterCondition("nombre", FilterOperator.EQ, "Ana"))
                .withGroup(group -> group.add(new FilterCondition("secreto", FilterOperator.EQ, "x")))
                .withFilterable(Entidad.class);

        assertThatThrownBy(builder::build).isInstanceOf(FilterException.class);
    }

    @Test
    void withGroupVacioNoAgregaCondiciones() 
    {
        when(cb.conjunction()).thenReturn(predicate);

        Specification<Object> specification = new FilterSpecificationBuilder<Object>()
                .withGroup(group -> { /* vacio */ })
                .build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).conjunction();
    }

    /** Entidad de prueba para allowlist. */
    static class Entidad 
    {
        @Filterable
        String nombre;
        String secreto;
    }

    @FilterMode(FilterPolicy.OPEN)
    static class EntidadAbierta
    {
        String libre;
        @NotFilterable
        String bloqueado;
    }

    @FilterMode(FilterPolicy.STRICT)
    static class EntidadStrict
    {
        @Filterable
        String nombre;
        String libre;
    }

    // ---- politica / constructor con clase ----

    @Test
    void constructorConClaseAplicaStrictPorDefecto()
    {
        var builder = new FilterSpecificationBuilder<Entidad>(Entidad.class)
                .withCondition(new FilterCondition("secreto", FilterOperator.EQ, "x"));

        assertThatThrownBy(builder::build).isInstanceOf(FilterException.class);
    }

    @Test
    void constructorConClaseAceptaCampoFiltrable()
    {
        var builder = new FilterSpecificationBuilder<Entidad>(Entidad.class)
                .equalTo("nombre", "Ana");

        stubPath("nombre", String.class);
        when(cb.equal(any(), eq("Ana"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        assertThat(builder.build()).isNotNull();
    }

    @Test
    void filterModeOpenPermiteLibreYNotFilterableSiempreGana()
    {
        var permitido = new FilterSpecificationBuilder<EntidadAbierta>(EntidadAbierta.class)
                .equalTo("libre", "x");

        stubPath("libre", String.class);
        when(cb.equal(any(), eq("x"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        assertThat(permitido.build()).isNotNull();

        var bloqueado = new FilterSpecificationBuilder<EntidadAbierta>(EntidadAbierta.class)
                .policy(FilterPolicy.OPEN)
                .equalTo("bloqueado", "x");

        assertThatThrownBy(bloqueado::build).isInstanceOf(FilterException.class);
    }

    @Test
    void policyDelBuilderGanaSobreFilterModeDelModelo()
    {
        var builder = new FilterSpecificationBuilder<EntidadAbierta>(EntidadAbierta.class)
                .policy(FilterPolicy.STRICT)
                .equalTo("libre", "x");

        assertThatThrownBy(builder::build).isInstanceOf(FilterException.class);
    }

    @Test
    void propiedadGlobalOpenSeUsaPorDefectoPeroFilterModeYOverrideGanan()
    {
        var factory = new FilterSpecificationBuilderFactory(FilterPolicy.OPEN);

        // sin @FilterMode y sin override => global OPEN
        var globalOpen = factory.create(Entidad.class).equalTo("secreto", "x");
        stubPath("secreto", String.class);
        when(cb.equal(any(), eq("x"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);
        assertThat(globalOpen.build()).isNotNull();

        // @FilterMode(STRICT) en el modelo gana sobre global OPEN
        assertThatThrownBy(() -> factory.create(EntidadStrict.class).equalTo("libre", "x").build())
                .isInstanceOf(FilterException.class);

        // override del builder gana sobre global OPEN
        assertThatThrownBy(() -> factory.create(Entidad.class)
                .policy(FilterPolicy.STRICT)
                .equalTo("secreto", "x")
                .build())
                .isInstanceOf(FilterException.class);
    }
}