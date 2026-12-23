package io.github.roony11_1.specification.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.specification.core.filter.FilterPolicy;

/**
 * Auto-configuracion de roony-specification-spring para Spring Boot 4.
 * <p>
 * Se registra mediante
 * {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}
 * (<b>no</b> {@code spring.factories}).
 * <p>
 * <b>Condiciones:</b>
 * <ul>
 *   <li>{@link ConditionalOnClass} {@link Specification}: solo si Spring Data
 *       JPA esta en el classpath;</li>
 *   <li>{@link ConditionalOnProperty} {@code roony.specification.enabled}
 *       con {@code matchIfMissing=true} (prefijo {@code roony.specification}):
 *       activa por defecto; {@code roony.specification.enabled=false} la apaga;</li>
 *   <li>{@link ConditionalOnMissingBean} en <b>todos</b> los beans: el usuario
 *       puede sobrescribir.</li>
 * </ul>
 * <b>No</b> se registra un {@link FilterSpecificationBuilder} singleton: es
 * mutable y no thread-safe. Se expone un
 * {@link FilterSpecificationBuilderFactory} (singleton sin estado) que entrega
 * un builder nuevo por llamada.
 */
@AutoConfiguration
@ConditionalOnClass(Specification.class)
@ConditionalOnProperty(prefix = "roony.specification", name = "enabled", matchIfMissing = true)
public class RoonySpecificationAutoConfiguration
{
    /**
     * Factoria de {@link FilterSpecificationBuilder}. Se puede sobrescribir
     * declarando un {@link FilterSpecificationBuilderFactory} propio.
     * <p>
     * Propiedad global opcional {@code roony.specification.filter-policy}
     * ({@link FilterPolicy}, por defecto {@code STRICT}). El override
     * {@code builder.policy(...)} y {@code @FilterMode} en el modelo tienen
     * prioridad sobre esta propiedad.
     *
     * @return una {@link FilterSpecificationBuilderFactory} nueva; cada
     *         {@code create(...)} produce un {@link FilterSpecificationBuilder}
     *         independiente
     */
    @Bean
    @ConditionalOnMissingBean
    public FilterSpecificationBuilderFactory filterSpecificationBuilderFactory(
        @Value("${roony.specification.filter-policy:STRICT}") FilterPolicy defaultPolicy)
    {
        return new FilterSpecificationBuilderFactory(defaultPolicy);
    }
}
