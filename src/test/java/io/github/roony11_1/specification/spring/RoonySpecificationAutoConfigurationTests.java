package io.github.roony11_1.specification.spring;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.specification.core.filter.FilterPolicy;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de auto-configuracion con {@link ApplicationContextRunner}, igual que
 * el patron de roony-error-spring-starter.
 */
class RoonySpecificationAutoConfigurationTests
{
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(RoonySpecificationAutoConfiguration.class));

    @Test
    void exponeFilterSpecificationBuilderFactoryPorDefecto()
    {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(FilterSpecificationBuilderFactory.class);
            // NO se registra un FilterSpecificationBuilder singleton
            assertThat(context).doesNotHaveBean(FilterSpecificationBuilder.class);
        });
    }

    @Test
    void condicionalOnClassSpecification()
    {
        contextRunner
            .withClassLoader(new FilteredClassLoader(Specification.class))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).doesNotHaveBean(FilterSpecificationBuilderFactory.class);
            });
    }

    @Test
    void condicionalOnPropertyMatchIfMissing()
    {
        // sin propiedad -> activa (matchIfMissing=true)
        contextRunner.run(context ->
            assertThat(context).hasSingleBean(FilterSpecificationBuilderFactory.class));
    }

    @Test
    void condicionalOnPropertyEnabledTrue()
    {
        contextRunner
            .withPropertyValues("roony.specification.enabled=true")
            .run(context -> assertThat(context).hasSingleBean(FilterSpecificationBuilderFactory.class));
    }

    @Test
    void condicionalOnPropertyEnabledFalse()
    {
        contextRunner
            .withPropertyValues("roony.specification.enabled=false")
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).doesNotHaveBean(FilterSpecificationBuilderFactory.class);
            });
    }

    @Test
    void condicionalOnMissingBeanPermiteSobrescribir()
    {
        FilterSpecificationBuilderFactory custom = new FilterSpecificationBuilderFactory();
        contextRunner
            .withBean(FilterSpecificationBuilderFactory.class, () -> custom)
            .run(context -> {
                assertThat(context).hasSingleBean(FilterSpecificationBuilderFactory.class);
                assertThat(context.getBean(FilterSpecificationBuilderFactory.class)).isSameAs(custom);
            });
    }

    @Test
    void factoryEntregaBuilderNuevoPorLlamada()
    {
        contextRunner.run(context -> {
            FilterSpecificationBuilderFactory factory = context.getBean(FilterSpecificationBuilderFactory.class);
            FilterSpecificationBuilder<Object> a = factory.create();
            FilterSpecificationBuilder<Object> b = factory.create();
            assertThat(a).isNotSameAs(b);
            // el bean factory es singleton, pero los builders no
            assertThat(context.getBean(FilterSpecificationBuilderFactory.class)).isSameAs(factory);
        });
    }

    @Test
    void propiedadGlobalFilterPolicySeInyectaEnLaFactoria()
    {
        contextRunner
            .withPropertyValues("roony.specification.filter-policy=OPEN")
            .run(context -> {
                assertThat(context).hasSingleBean(FilterSpecificationBuilderFactory.class);
                assertThat(context.getBean(FilterSpecificationBuilderFactory.class).defaultPolicy())
                    .isEqualTo(FilterPolicy.OPEN);
            });

        contextRunner.run(context ->
            assertThat(context.getBean(FilterSpecificationBuilderFactory.class).defaultPolicy())
                .isEqualTo(FilterPolicy.STRICT));
    }
}
