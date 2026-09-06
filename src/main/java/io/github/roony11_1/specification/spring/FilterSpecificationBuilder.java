package io.github.roony11_1.specification.spring;

import io.github.roony11_1.specification.core.FilterCondition;
import io.github.roony11_1.specification.core.FilterConditions;
import io.github.roony11_1.specification.jpa.JpaPredicateBuilder;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

/**
 * Construye una {@link Specification} de Spring Data JPA a partir de las
 * condiciones de filtro de roony-specification-core.
 * <p>
 * Es el puente entre {@link FilterConditions} y {@code Specification}: delega
 * la generacion del {@code Predicate} en {@link JpaPredicateBuilder}
 * (roony-specification-jpa) sin duplicar logica de paths ni conversion de valores.
 * <p>
 * La conversion {@code Map<String, String> → FilterConditions} pertenece a
 * roony-specification-query-params y queda fuera de este modulo.
 *
 * @param <T> tipo de la entidad
 */
public class FilterSpecificationBuilder<T>
{
    private final JpaPredicateBuilder delegate;

    public FilterSpecificationBuilder()
    {
        this.delegate = new JpaPredicateBuilder();
    }

    public FilterSpecificationBuilder(FilterConditions conditions)
    {
        this.delegate = new JpaPredicateBuilder(conditions);
    }

    public FilterSpecificationBuilder(List<FilterCondition> conditions)
    {
        this.delegate = new JpaPredicateBuilder(conditions);
    }

    public FilterSpecificationBuilder<T> withCondition(FilterCondition condition)
    {
        delegate.withCondition(condition);
        return this;
    }

    public FilterSpecificationBuilder<T> withConditions(List<FilterCondition> conditions)
    {
        delegate.withConditions(conditions);
        return this;
    }

    public FilterSpecificationBuilder<T> withConditions(FilterConditions conditions)
    {
        delegate.withConditions(conditions.getConditions());
        return this;
    }

    public Specification<T> build()
    {
        return (root, query, cb) -> delegate.toPredicate(root, query, cb);
    }
}