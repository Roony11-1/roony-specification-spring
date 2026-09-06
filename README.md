# roony-specification-spring

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Java](https://img.shields.io/badge/Java-21%2B-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green)

Adaptador de **`roony-specification-core`** para Spring Data JPA. Expone `FilterSpecificationBuilder<T>`, puente entre `FilterConditions` y una `Specification` de Spring Data lista para usar con `JpaSpecificationExecutor` (`findAll(Specification)`). La generación del `Predicate` se delega en `roony-specification-jpa` (`JpaPredicateBuilder`).

## Arquitectura

```text
HTTP/query params
       ↓
roony-specification-query-params → QueryParamsFilterParser (Map<String,String> → FilterConditions) [módulo separado]
       ↓
roony-specification-core         → FilterCondition, FilterConditions, FilterOperator, FilterParser, FilterException, ValueConverter
       ↓
roony-specification-jpa          → JpaPredicateBuilder (FilterConditions → Predicate)
       ↓
roony-specification-spring       → FilterSpecificationBuilder (FilterConditions → Specification<T>) ← ESTE MÓDULO
       ↓
Spring Data Specification<T>
```

Cada conversión vive en su módulo; este módulo solo implementa `FilterConditions → Specification<T>`.

## Instalación

```xml
<dependency>
    <groupId>io.github.roony11-1</groupId>
    <artifactId>roony-specification-spring</artifactId>
    <version>1.1.0</version>
</dependency>
```

> `spring-data-jpa` se declara con scope `provided`: tu proyecto ya lo trae.
> `jakarta.persistence-api` llega de forma transitiva desde `roony-specification-jpa`.

## Uso

Convierte tu *query string* a `FilterConditions` usando `roony-specification-query-params` (módulo separado) y luego construye la `Specification`:

```java
import io.github.roony11_1.specification.core.FilterConditions;
import io.github.roony11_1.specification.queryparams.QueryParamsFilterParser;
import io.github.roony11_1.specification.spring.FilterSpecificationBuilder;
import org.springframework.data.jpa.domain.Specification;

Map<String, String> params = Map.of("sucursal", "like:Central", "precio", "gte:100");
Map<String, String> aliases = Map.of("sucursal", "sucursal.nombre", "precio", "precio");

FilterConditions conditions = QueryParamsFilterParser.parse(params, aliases);

Specification<Usuario> specification = new FilterSpecificationBuilder<Usuario>()
        .withConditions(conditions)
        .build();

repository.findAll(specification);
```

La conversión `Map<String, String> → FilterConditions` pertenece a `roony-specification-query-params`; este módulo no incluye esa responsabilidad ni declara esa dependencia: solo está disponible como módulo separado que convierte el *query string* en `FilterConditions`. `roony-specification-spring` nunca recibe un `Map<String, String>`.

## API de `FilterSpecificationBuilder`

```java
new FilterSpecificationBuilder<Usuario>()                     // sin condiciones
new FilterSpecificationBuilder<Usuario>(List<FilterCondition>)
new FilterSpecificationBuilder<Usuario>(FilterConditions)

.withCondition(FilterCondition)                               // agrega una condición
.withConditions(List<FilterCondition>)                        // agrega varias condiciones
.withConditions(FilterConditions)                             // agrega un conjunto de condiciones

.build()                                                      // → Specification<Usuario>
```

Los tres métodos `with*` son acumulativos y retornan el mismo builder. `build()` es invocable múltiples veces y siempre refleja las condiciones agregadas.

> En `1.1.0` se eliminaron `withAliases(...)` y `withConditions(Map<String, String>)`: esas responsabilidades viven solo en `roony-specification-query-params`. No hay shims ni compatibilidad temporal.

## Sintaxis de filtros

Es idéntica a la de `roony-specification-core` (consulta ese README para la tabla completa). Resumen de operadores que `JpaPredicateBuilder` entiende:

| Operador | Predicado |
|---|---|
| `EQ` | `campo = valor` |
| `NE` | `campo <> valor` |
| `GT` / `GTE` / `LT` / `LTE` | comparaciones |
| `IN` | `campo IN (…)` |
| `BETWEEN` | `campo BETWEEN a AND b` |
| `LIKE` | `campo LIKE '%valor%'` |
| `ILIKE` | `campo UPPER LIKE '%VALOR%'` (case-insensitive) |
| `IS_NULL` / `IS_NOT_NULL` | `campo IS [NOT] NULL` |

## Construcción manual

Combinable con condiciones programáticas y con otras `Specification` (por ejemplo, filtros de seguridad/ámbito):

```java
Specification<Producto> spec = new FilterSpecificationBuilder<Producto>()
        .withCondition(new FilterCondition("activo", FilterOperator.EQ, true))
        .build()
        .and(scope.granjaSpec.via("id"));

Page<Producto> page = repository.findAll(spec, pageable);
```

## Errores

Las `FilterException` lanzadas al procesar filtros inválidos no cambian bajo esta capa: se propagan tal cual desde `JpaPredicateBuilder`. Usa el puente `roony-specification-error-spring` para devolverlas como respuesta `400` en formato `roony-error`.

## Dependencias

- `roony-specification-core` (filtros y sintaxis)
- `roony-specification-jpa` (generación del `Predicate` de Criteria API), que aporta transitivamente `jakarta.persistence-api`
- `spring-data-jpa` (scope `provided`; lo provee tu proyecto)

`roony-specification-query-params` NO es una dependencia de este módulo.

---

MIT License · [Roony11-1](https://github.com/roony11-1)