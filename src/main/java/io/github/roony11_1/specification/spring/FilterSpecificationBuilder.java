package io.github.roony11_1.specification.spring;

import io.github.roony11_1.specification.core.FilterCondition;
import io.github.roony11_1.specification.core.FilterPredicateBuilder;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Map;

/**
 * Construye una {@link Specification} de Spring Data JPA a partir de las
 * condiciones de filtro de roony-specification-core.
 * <p>
 * Es la versión "Spring" de {@link FilterPredicateBuilder}: en lugar de exponer
 * un {@code Predicate} de Criteria API, expone una {@link Specification} lista
 * para usarse con {@code JpaSpecificationExecutor}.
 *
 * @param <T> tipo de la entidad
 */
public class FilterSpecificationBuilder<T> 
{
    private final FilterPredicateBuilder delegate = new FilterPredicateBuilder();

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

    public FilterSpecificationBuilder<T> withAliases(Map<String, String> aliases) 
    {
        delegate.withAliases(aliases);
        return this;
    }

    public FilterSpecificationBuilder<T> withConditions(Map<String, String> filters) 
    {
        delegate.withConditions(filters);
        return this;
    }

    public Specification<T> build() 
    {
        return delegate::toPredicate;
    }
}