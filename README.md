# roony-specification-spring

[![Maven Central](https://img.shields.io/maven-central/v/io.github.roony11-1/roony-specification-spring)](https://central.sonatype.com/artifact/io.github.roony11-1/roony-specification-spring)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Adaptador de **[roony-specification-core](https://github.com/Roony11-1/roony-specification-core)** para **Spring Data JPA**.

Permite transformar las condiciones de filtrado definidas por `roony-specification-core` en objetos `Specification<T>` compatibles con `JpaSpecificationExecutor`, manteniendo separadas la definición de filtros, su interpretación y la integración con el framework de persistencia.

## ¿Qué problema resuelve?

Cuando una API necesita soportar filtros dinámicos, es habitual terminar mezclando:

* parsing de query parameters;
* validación y conversión de valores;
* operadores de filtrado;
* construcción de predicates JPA;
* integración con Spring Data.

`roony-specification-spring` se ocupa únicamente del último paso:

```text
FilterConditions
       │
       ▼
JpaPredicateBuilder
       │
       ▼
FilterSpecificationBuilder
       │
       ▼
Specification<T>
       │
       ▼
JpaSpecificationExecutor
```

Esto permite utilizar el mismo modelo de condiciones independientemente de la capa HTTP que origine los filtros.

## Características

* Integración con **Spring Data JPA Specifications**.
* Construcción de `Specification<T>` a partir de `FilterConditions`.
* Soporte para condiciones individuales o múltiples.
* Composición con otras `Specification`.
* Compatible con `JpaSpecificationExecutor`.
* Sin dependencia directa de la capa HTTP.
* Separación entre parsing, dominio de filtros y persistencia.

## Instalación

### Maven

```xml
<dependency>
    <groupId>io.github.roony11-1</groupId>
    <artifactId>roony-specification-spring</artifactId>
    <version>2.5.0</version>
</dependency>
```

`spring-data-jpa` se declara como dependencia `provided`, ya que normalmente forma parte de la aplicación que consume esta librería. En **Spring Boot 4** añade `spring-boot-starter-data-jpa` en la aplicación; `spring-boot-autoconfigure` se declara `provided`. Java **21**.

## Auto-configuración Spring Boot 4

Este módulo incluye auto-configuración (`RoonySpecificationAutoConfiguration`), registrada con
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (**no** `spring.factories`; mecanismo único, como `roony-error-spring-starter`):

* `@AutoConfiguration`.
* `@ConditionalOnClass(Specification.class)` (`org.springframework.data.jpa.domain.Specification`): solo si Spring Data JPA está en el classpath.
* `@ConditionalOnProperty(prefix="roony.specification", name="enabled", matchIfMissing=true)`: activa por defecto; `roony.specification.enabled=false` la apaga.
* `@ConditionalOnMissingBean` en **todos** los beans: declara tu propio bean para sobrescribir.

```properties
roony.specification.enabled=true
roony.specification.filter-policy=STRICT   # STRICT (default) u OPEN; override con builder.policy(...)
```

**No** se registra un `FilterSpecificationBuilder` singleton: es **mutable** y **no thread-safe**. Se expone un bean **`FilterSpecificationBuilderFactory`** (singleton sin estado, `@ConditionalOnMissingBean`) que entrega un **builder nuevo por llamada** (`create()`, `create(Class<T>)`, `create(FilterConditions[, Class<T>])`, `create(List<FilterCondition>[, Class<T>])`). La factoría recibe la propiedad global `roony.specification.filter-policy` (`FilterPolicy.STRICT` si falta), que se usa como default; la clase de entidad pasada directa al builder activa la allowlist:

```java
@Autowired
FilterSpecificationBuilderFactory specifications;

Specification<Usuario> spec = specifications
        .create(Usuario.class)
        .withConditions(conditions)
        .build();
```

Precedencia de la política: `builder.policy(FilterPolicy)` > `@FilterMode` en la entidad > `roony.specification.filter-policy` > `STRICT`.

## Uso

Supongamos un endpoint que recibe filtros dinámicos:

```text
GET /usuarios?sucursal=like:Central&precio=gte:100
```

Los parámetros pueden convertirse a `FilterConditions` utilizando `roony-specification-query-params`:

```java
FilterConditions conditions =
        QueryParamsFilterParser.parse(params, aliases);
```

Luego se construye la `Specification`:

```java
Specification<Usuario> specification =
        new FilterSpecificationBuilder<Usuario>()
                .withConditions(conditions)
                .build();

repository.findAll(specification);
```

Donde el repositorio puede utilizar directamente:

```java
public interface UsuarioRepository
        extends JpaRepository<Usuario, Long>,
                JpaSpecificationExecutor<Usuario>
{
}
```

## Construcción programática

También es posible construir las condiciones directamente:

```java
Specification<Producto> specification =
        new FilterSpecificationBuilder<Producto>()
                .withCondition(
                        new FilterCondition(
                                "activo",
                                FilterOperator.EQ,
                                true
                        )
                )
                .build();
```

Las specifications resultantes pueden componerse con otras restricciones:

```java
Specification<Producto> specification =
        new FilterSpecificationBuilder<Producto>()
                .withCondition(
                        new FilterCondition(
                                "activo",
                                FilterOperator.EQ,
                                true
                        )
                )
                .build()
                .and(otherSpecification);
```

### Builder fluido de alto nivel

`FilterSpecificationBuilder` hereda la capa fluida de `AbstractFilterBuilder` (core 2.4.0); no hace falta construir `FilterCondition` a mano:

```java
Specification<Producto> specification =
        new FilterSpecificationBuilder<Producto>(Producto.class)
                .policy(FilterPolicy.STRICT)      // opcional: override puntual (STRICT por defecto)
                .equalTo("estado", "PUBLICADO")
                .greaterThan("stock", 0)
                .iLike("nombre", "tec")
                .withWhen(precioMin, (b, value) -> b.greaterThanOrEqualTo("precio", value))
                .build();
```

Métodos disponibles: `equalTo`, `notEqualTo`, `greaterThan`, `greaterThanOrEqualTo`, `lessThan`, `lessThanOrEqualTo`, `between`, `in` (colección o varargs), `isNull`, `isNotNull`, `like`, `iLike`; `withWhen(valor, (b, valor) -> ...)` (compacto: omite `null` y `String` en blanco), `withWhen(valor, predicado, (b, valor) -> ...)` y `withWhen(boolean, b -> ...)`; allowlist `withFilterable(FilterableFields)` y `policy(FilterPolicy)`. La clase de entidad se pasa directa al constructor (o a `FilterSpecificationBuilder.builder(Producto.class)` / `factory.create(Producto.class)`); los overloads `withFilterable(Class<?>)` y `withFilterable(Class<?>, FilterableModel)` quedan deprecados (`@Deprecated(forRemoval = true)`) y siguen funcionando. `withCondition`/`withConditions` siguen disponibles.

## Operadores

La sintaxis de filtros pertenece a `roony-specification-core`.

| Operador      | Descripción                                    |
| ------------- | ---------------------------------------------- |
| `EQ`          | Igualdad                                       |
| `NE`          | Desigualdad                                    |
| `GT`          | Mayor que                                      |
| `GTE`         | Mayor o igual                                  |
| `LT`          | Menor que                                      |
| `LTE`         | Menor o igual                                  |
| `IN`          | Pertenencia a un conjunto                      |
| `BETWEEN`     | Rango                                          |
| `LIKE`        | Coincidencia parcial                           |
| `ILIKE`       | Coincidencia parcial sin distinguir mayúsculas |
| `IS_NULL`     | Valor nulo                                     |
| `IS_NOT_NULL` | Valor no nulo                                  |

## Arquitectura

El proyecto forma parte de un conjunto de módulos independientes:

```text
HTTP / Query Parameters
        │
        ▼
roony-specification-query-params
        │
        ▼
roony-specification-core
        │
        ▼
roony-specification-jpa
        │
        ▼
roony-specification-spring
        │
        ▼
Spring Data JPA
```

Cada módulo tiene una responsabilidad concreta:

| Módulo                             | Responsabilidad                             |
| ---------------------------------- | ------------------------------------------- |
| `roony-specification-core`         | Modelo y semántica de filtros               |
| `roony-specification-query-params` | Conversión de query parameters              |
| `roony-specification-jpa`          | Construcción de predicates JPA              |
| `roony-specification-spring`       | Integración con Spring Data `Specification` |

`roony-specification-spring` **no interpreta query parameters**. Recibe `FilterConditions` y las adapta al modelo `Specification<T>` de Spring Data.

## Dependencias

* `roony-specification-core` **2.4.0**
* `roony-specification-jpa` **2.5.0**
* `spring-data-jpa` (`provided`)
* `spring-boot-autoconfigure` (`provided`, Spring Boot 4.2.0)

## `FilterExpression`, allowlist, conversión, paths, factories

* **`FilterExpression`** (core 2.0.0, `core.filter`): **AND + OR + NOT** (`Condition`/`And`/`Or`/`Not`, `and/or/not`, `FilterConditions.toExpression()`). `withExpression(expr)`, `withExpression(...).build()`, `build(expr)` (one-shot, no muta), `new FilterSpecificationBuilder<>(expr)`. Condiciones acumuladas se combinan con la expresión mediante **AND**. `And[]`→`conjunction`, `Or[]`→`disjunction`. **No XOR**. `FilterConditions` sigue **AND plano**; vacío→`conjunction`. Semántica SQL **3VL** heredada de JPA/Criteria, alineada con `InMemoryFilter` de core (misma expresión ⇒ mismas filas).
* **Allowlist** (`FilterableFields`, core; política `STRICT` por defecto / `OPEN` opcional, `@FilterMode`, `@NotFilterable`): la clase de entidad se pasa directa al constructor/factoría (`new FilterSpecificationBuilder<>(Producto.class)`, `factory.create(Producto.class)`) y activa la validación automáticamente; `withFilterable(FilterableFields)` permite una allowlist explícita y `policy(FilterPolicy)` es el override puntual. `withFilterable(Class<?>)` / `withFilterable(Class<?>, FilterableModel)` quedan deprecados (`@Deprecated(forRemoval = true)`). Valida **todas las hojas** (condiciones + `FilterExpression`, dentro de `NOT`/`OR`): `INVALID_FIELD`/`INVALID_OPERATOR`; alias resuelto para validar **sin reescribir** `field`; campo emitido = nombre interno; `page/size/sort` fuera. `@NotFilterable` gana siempre, también sobre `@Filterable`. **No es control de acceso a la base de datos** ni sustituye autorización; no `Hibernate @Filter`; no SQL concatenado; no enumeración. `@Filterable` ≠ `@Filter`.
* **Conversión**: `withConverter(IValueConverter)` (null→`DefaultValueConverter`); constructores con `IValueConverter`/`PathResolver`. `MISSING_VALUE`/`INVALID_VALUE`/`UNSUPPORTED_TYPE`/`INVALID_ARITY`/`INVALID_COLLECTION` se propagan. `FilterException(FilterErrorCode,...)`.
* **Paths**: `withPathResolver(PathResolver)` (null→`PathResolver.defaultResolver()`); `DotPathResolver`; `a.b`; `INVALID_FIELD`.
* **Factories**: `FilterSpecificationBuilder.builder()`, `specification(FilterCondition|FilterConditions|List<FilterCondition>|FilterExpression)`, `FilterSpecificationBuilderFactory`. `build()` nunca `null`; `Specification.and/or/not`, `where`.
* **Copia defensiva**: constructores/`withConditions(FilterConditions)` copian; no se muta el argumento; `null` lista→no-op; `null` condición no permitida; `null FilterConditions`→vacío; `null` expresión→se ignora. `FilterSpecificationBuilder` no es thread-safe.

## Versionado

Las versiones siguen [Semantic Versioning](https://semver.org/).

### 2.5.0

* Sobre `roony-specification-core` **2.4.0** + `roony-specification-jpa` **2.5.0**.
* `FilterSpecificationBuilder`: constructores y factoría con la **clase de entidad directa** (`FilterSpecificationBuilder(Class<T>)`, `FilterSpecificationBuilder.builder(Class<T>)`, `factory.create(Class<T>)`, `create(conditions, Class<T>)`, etc.), que activa la allowlist automáticamente.
* `policy(FilterPolicy)` como override puntual; propiedad global `roony.specification.filter-policy` (`STRICT` por defecto) inyectada en `FilterSpecificationBuilderFactory`.
* Precedencia: `builder.policy(...)` > `@FilterMode` de la entidad > `roony.specification.filter-policy` > `STRICT`.
* `withFilterable(Class<?>)` / `withFilterable(Class<?>, FilterableModel)` deprecados (`@Deprecated(forRemoval = true)`) heredados de core; siguen funcionando igual durante la 2.x.

### 2.4.0

* Sobre `roony-specification-core` **2.3.0** + `roony-specification-jpa` **2.4.0**.
* Hereda de `AbstractFilterBuilder` la capa fluida de alto nivel (`equalTo`, `iLike`, `between`, `withWhen`, ...) y la allowlist unificada `withFilterable(Class<?>)` / `withFilterable(Class<?>, FilterableModel)`, eliminando los overrides duplicados de Spring.
* Overload compacto `withWhen(valor, (b, valor) -> ...)` (omite `null` y `String` en blanco; `false` y `0` cuentan como presentes).
* `withCondition`/`withConditions`/`withExpression` se mantienen sin cambios.

### 2.0.0

* **Migración core 1.x → 2.0.0**: `io.github.roony11_1.specification.core.FilterCondition/FilterConditions/FilterOperator` → `...core.filter.*`; `FilterException` → `io.github.roony11_1.specification.core.exceptions.FilterException` (+`FilterErrorCode`).
* Sobre `roony-specification-core` **2.0.0** + `roony-specification-jpa` **2.0.0**; **Jakarta Persistence 3.2.0**; **Spring Boot 4 / spring-data-jpa 4.x**; Java **21**; `maven.compiler.release=21`.
* **Aditivo sobre 1.1.0** sin romper firmas propias: `FilterExpression`, `withExpression`, `build(FilterExpression)`, `withConverter`, `withPathResolver`, `withFilterable`, factories estáticas, copia defensiva; `withConditions(FilterConditions)`/`withConditions(List)` null-safe.
* **Nuevo**: auto-configuración Spring Boot 4 `RoonySpecificationAutoConfiguration` + `FilterSpecificationBuilderFactory`. No se expone `FilterSpecificationBuilder` singleton.
* Corregido el código 1.x roto contra core 2.0.0 (imports `core.filter`); `build()`→`toPredicate` (no `specificationBuilder.build` sobre `JpaPredicateBuilder`); tabla con `BETWEEN`/`ILIKE`; corregido ejemplo `.and(...)`.
* Sin nueva dependencia fuera de `spring-boot-autoconfigure` (`provided`) / `spring-boot-test` (test). `mvn -q verify` (Windows PowerShell `mvn -q verify`); sin GPG obligatorio (`gpg.skip=true` por defecto; `-Dgpg.skip=false` para firmar).

### 1.1.0

* Eliminados `withAliases(...)` y `withConditions(Map<String, String>)`.
* La conversión desde query parameters pertenece ahora exclusivamente a `roony-specification-query-params`.
* `FilterSpecificationBuilder` trabaja directamente con `FilterConditions`.

## Proyecto relacionado

Esta librería forma parte del ecosistema **Roony Specification**:

* `roony-specification-core`
* `roony-specification-query-params`
* `roony-specification-jpa`
* `roony-specification-spring`

## Licencia

MIT
