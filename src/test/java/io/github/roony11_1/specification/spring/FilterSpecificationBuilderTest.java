package io.github.roony11_1.specification.spring;

import io.github.roony11_1.specification.core.FilterCondition;
import io.github.roony11_1.specification.core.FilterOperator;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FilterSpecificationBuilderTest {

    private final CriteriaBuilder cb = mock(CriteriaBuilder.class);
    private final Root<Object> root = mock(Root.class);
    private final CriteriaQuery<Object> query = mock(CriteriaQuery.class);
    private final Predicate predicate = mock(Predicate.class);

    @SuppressWarnings("unchecked")
    private void stubPath(String field, Class<?> javaType) {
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
    void buildDevuelveUnaSpecificationQueTraduceFiltros() {
        var builder = new FilterSpecificationBuilder<Object>()
                .withAliases(Map.of("sucursal", "sucursal.nombre"))
                .withConditions(Map.of("sucursal", "Central", "page", "1"));

        stubPath("sucursal.nombre", String.class);
        when(cb.equal(any(), eq("Central"))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<Object> specification = builder.build();

        assertThat(specification).isNotNull();
        Predicate result = specification.toPredicate(root, query, cb);

        assertThat(result).isSameAs(predicate);
        verify(cb).equal(any(), eq("Central"));
    }

    @Test
    void buildConCondicionDirecta() {
        var builder = new FilterSpecificationBuilder<Object>()
                .withCondition(new FilterCondition("id", FilterOperator.EQ, "5"));

        stubPath("id", Long.class);
        when(cb.equal(any(), eq(5L))).thenReturn(predicate);
        when(cb.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<Object> specification = builder.build();

        assertThat(specification.toPredicate(root, query, cb)).isSameAs(predicate);
        verify(cb).equal(any(), eq(5L));
    }
}