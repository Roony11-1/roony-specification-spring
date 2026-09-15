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
    <version>1.1.0</version>
</dependency>
```

`spring-data-jpa` se declara como dependencia `provided`, ya que normalmente forma parte de la aplicación que consume esta librería.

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
                .and(scope.granjaSpec.via("id"));
```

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

* `roony-specification-core`
* `roony-specification-jpa`
* `spring-data-jpa` (`provided`)

## Versionado

Las versiones siguen [Semantic Versioning](https://semver.org/).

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
