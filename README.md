# roony-specification-spring

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Java](https://img.shields.io/badge/Java-21%2B-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green)

Adaptador de **`roony-specification-core`** para Spring Data JPA. Expone `FilterSpecificationBuilder<T>`, que construye una `Specification` de Spring Data lista para usar con `JpaSpecificationExecutor` (`findAll(Specification)`), manteniendo la misma sintaxis de filtros de `roony-specification-core`.

## Instalación

```xml
<dependency>
    <groupId>io.github.roony11-1</groupId>
    <artifactId>roony-specification-spring</artifactId>
    <version>1.0.0</version>
</dependency>
```

O, si usas el BOM del ecosistema:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.github.roony11-1</groupId>
            <artifactId>roony-bom</artifactId>
            <version>1.1.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>io.github.roony11-1</groupId>
        <artifactId>roony-specification-spring</artifactId>
        <!-- sin versión: la hereda del BOM -->
    </dependency>
</dependencies>
```

> `spring-data-jpa` se declara con scope `provided`: tu proyecto ya lo trae.

## Uso rápido

En un repositorio Spring Data JPA:

```java
@Service
public class ProductoService {

    private final ProductoRepository repository;

    public Page<Producto> buscar(Pageable pageable, Map<String, String> filtros) {
        return repository.findAll(new FilterSpecificationBuilder<Producto>()
                .withConditions(filtros)          // mapea el query string a condiciones
                .withAliases(Map.of("cat", "categoria"))
                .build(), pageable);
    }
}
```

Así, una petición como `GET /productos?estado=ACTIVO&precio=gte|100&cat=ELECTRONICA&page=0&size=20` se traduce en una `Specification`. Los parámetros `page`, `size` y `sort` se ignoran automáticamente.

## Sintaxis de filtros

Es idéntica a la de `roony-specification-core` (consulta ese README para la tabla completa). Resumen:

| Query param | Predicado |
|---|---|
| `?nombre=Juan` | `nombre EQ Juan` |
| `?precio=gt\|1000` | `precio GT 1000` |
| `?estado=in:ACTIVO,INACTIVO` | `estado IN (ACTIVO, INACTIVO)` |
| `?precio=between:100,1000` | `precio BETWEEN 100 AND 1000` |
| `?estado=is_null` | `estado IS NULL` |
| `?nombre=ilike\|juan` | `nombre UPPER LIKE '%JUAN%'` (case-insensitive) |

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

Las `FilterException` lanzadas al procesar filtros inválidos no cambian bajo esta capa: usa el puente `roony-specification-error-spring` para devolverlas como respuesta `400` en formato `roony-error`.

## Dependencias

- `roony-specification-core` (filtros y sintaxis)

---

MIT License · [Roony11-1](https://github.com/roony11-1)