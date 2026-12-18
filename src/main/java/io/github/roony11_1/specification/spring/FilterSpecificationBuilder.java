package io.github.roony11_1.specification.spring;

import java.util.List;
import java.util.Objects;

import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.specification.core.converter.IValueConverter;
import io.github.roony11_1.specification.core.filter.AbstractFilterBuilder;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterExpression;
import io.github.roony11_1.specification.core.filter.FilterableFields;
import io.github.roony11_1.specification.core.filter.FilterableModel;
import io.github.roony11_1.specification.jpa.JpaPredicateBuilder;
import io.github.roony11_1.specification.jpa.PathResolver;

public class FilterSpecificationBuilder<T> extends AbstractFilterBuilder<FilterSpecificationBuilder<T>>
{
    private IValueConverter converter;
    private PathResolver pathResolver;
    private FilterableFields filterableFields;

    public FilterSpecificationBuilder()
    {
        super();
    }

    public FilterSpecificationBuilder(FilterConditions conditions)
    {
        super(conditions);
    }

    public FilterSpecificationBuilder(List<FilterCondition> conditions)
    {
        super(conditions);
    }

    public FilterSpecificationBuilder(FilterExpression expression)
    {
        super();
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

    @Override
    protected FilterSpecificationBuilder<T> self()
    {
        return this;
    }

    public static <T> FilterSpecificationBuilder<T> builder()
    {
        return new FilterSpecificationBuilder<>();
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

    public FilterSpecificationBuilder<T> withFilterable(FilterableFields fields)
    {
        this.filterableFields = fields;
        return this;
    }

    public FilterSpecificationBuilder<T> withFilterable(Class<T> entityType)
    {
        Objects.requireNonNull(entityType, "entityType must not be null");
        this.filterableFields = FilterableFields.of(entityType);
        return this;
    }

    public FilterSpecificationBuilder<T> withFilterable(Class<T> entityType, FilterableModel model)
    {
        Objects.requireNonNull(entityType, "entityType must not be null");
        this.filterableFields = FilterableFields.of(entityType, model);
        return this;
    }

    public Specification<T> build()
    {
        return buildInternal(resolveEffectiveExpression());
    }

    public Specification<T> build(FilterExpression expression)
    {
        FilterExpression base = resolveEffectiveExpression();
        FilterExpression effective = mergeExpressions(base, expression);
        return buildInternal(effective);
    }

    private Specification<T> buildInternal(FilterExpression effective)
    {
        if (filterableFields != null)
            filterableFields.validateExpression(effective);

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