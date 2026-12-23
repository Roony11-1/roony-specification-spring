package io.github.roony11_1.specification.spring;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.specification.core.converter.IValueConverter;
import io.github.roony11_1.specification.core.filter.AbstractFilterBuilder;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterExpression;
import io.github.roony11_1.specification.core.filter.FilterPolicy;
import io.github.roony11_1.specification.jpa.JpaPredicateBuilder;
import io.github.roony11_1.specification.jpa.PathResolver;

public class FilterSpecificationBuilder<T> extends AbstractFilterBuilder<FilterSpecificationBuilder<T>>
{
    private IValueConverter converter;
    private PathResolver pathResolver;

    public FilterSpecificationBuilder()
    {
        super();
    }

    public FilterSpecificationBuilder(Class<T> entityType)
    {
        super(entityType);
    }

    public FilterSpecificationBuilder(FilterConditions conditions)
    {
        super(conditions);
    }

    public FilterSpecificationBuilder(FilterConditions conditions, Class<T> entityType)
    {
        super(conditions, entityType);
    }

    public FilterSpecificationBuilder(List<FilterCondition> conditions)
    {
        super(conditions);
    }

    public FilterSpecificationBuilder(List<FilterCondition> conditions, Class<T> entityType)
    {
        super(conditions, entityType);
    }

    public FilterSpecificationBuilder(FilterExpression expression)
    {
        super();
        setExpression(expression);
    }

    public FilterSpecificationBuilder(FilterExpression expression, Class<T> entityType)
    {
        super(entityType);
        setExpression(expression);
    }

    public FilterSpecificationBuilder(IValueConverter converter)
    {
        super();
        this.converter = converter;
    }

    public FilterSpecificationBuilder(FilterConditions conditions, IValueConverter converter)
    {
        super(conditions);
        this.converter = converter;
    }

    public FilterSpecificationBuilder(FilterConditions conditions, IValueConverter converter, PathResolver pathResolver)
    {
        super(conditions);
        this.converter = converter;
        this.pathResolver = pathResolver;
    }

    public FilterSpecificationBuilder(FilterPolicy defaultPolicy)
    {
        super(defaultPolicy);
    }

    public FilterSpecificationBuilder(Class<T> entityType, FilterPolicy defaultPolicy)
    {
        super(entityType, defaultPolicy);
    }

    public FilterSpecificationBuilder(FilterConditions conditions, FilterPolicy defaultPolicy)
    {
        super(conditions, (Class<?>) null, defaultPolicy);
    }

    public FilterSpecificationBuilder(
        FilterConditions conditions, Class<T> entityType, FilterPolicy defaultPolicy)
    {
        super(conditions, entityType, defaultPolicy);
    }

    public FilterSpecificationBuilder(List<FilterCondition> conditions, FilterPolicy defaultPolicy)
    {
        super(conditions, (Class<?>) null, defaultPolicy);
    }

    public FilterSpecificationBuilder(
        List<FilterCondition> conditions, Class<T> entityType, FilterPolicy defaultPolicy)
    {
        super(conditions, entityType, defaultPolicy);
    }

    @Override
    protected FilterSpecificationBuilder<T> self()
    {
        return this;
    }

    public static <T> FilterSpecificationBuilder<T> builder()
    {
        return new FilterSpecificationBuilder<>();
    }

    public static <T> FilterSpecificationBuilder<T> builder(Class<T> entityType)
    {
        return new FilterSpecificationBuilder<>(entityType);
    }

    public static <T> Specification<T> specification(FilterCondition condition)
    {
        return new FilterSpecificationBuilder<T>().withCondition(condition).build();
    }

    public static <T> Specification<T> specification(FilterConditions conditions)
    {
        return new FilterSpecificationBuilder<T>(conditions).build();
    }

    public static <T> Specification<T> specification(List<FilterCondition> conditions)
    {
        return new FilterSpecificationBuilder<T>(conditions).build();
    }

    public static <T> Specification<T> specification(FilterExpression expression)
    {
        return new FilterSpecificationBuilder<T>(expression).build();
    }

    public FilterSpecificationBuilder<T> withConverter(IValueConverter converter)
    {
        this.converter = converter;
        return this;
    }

    public FilterSpecificationBuilder<T> withPathResolver(PathResolver pathResolver)
    {
        this.pathResolver = pathResolver;
        return this;
    }

    // withFilterable(FilterableFields), withFilterable(Class<?>) y
    // withFilterable(Class<?>, FilterableModel) se heredan de
    // AbstractFilterBuilder (misma API que R2DBC y JPA).

    public Specification<T> build()
    {
        return buildInternal(effectiveExpression());
    }

    public Specification<T> build(FilterExpression expression)
    {
        FilterExpression base = effectiveExpression();
        FilterExpression effective = mergeExpressions(base, expression);
        return buildInternal(effective);
    }

    private Specification<T> buildInternal(FilterExpression effective)
    {
        validateExpression(effective);

        JpaPredicateBuilder delegate = new JpaPredicateBuilder(converter, pathResolver);
        return (root, query, cb) -> delegate.toPredicate(root, query, cb, effective);
    }

    private static FilterExpression mergeExpressions(FilterExpression base, FilterExpression extra)
    {
        if (extra == null)
            return base;
        if (base == null)
            return extra;
        return FilterExpression.and(base, extra);
    }
}