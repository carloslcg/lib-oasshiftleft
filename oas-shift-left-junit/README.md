# OAS<< JUnit Extension (`oas-shift-left-junit`)

Declarative, single-annotation JUnit extension (`@ValidateOas` + `OasShiftLeftExtension`) for validating OpenAPI specifications automatically in test suites.

## Maven Dependency

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-junit</artifactId>
    <scope>test</scope>
</dependency>
```

## `@ValidateOas` Annotation

`@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, so test methods only need `@ValidateOas` (no separate `@Test` annotation required):

- `value` — Classpath resource (`"/api.yaml"`), file path (`"src/main/resources/api.yaml"`), or URL (`"https://..."`). When omitted on a method, inherits `value` from the enclosing class's `@ValidateOas`.
- `resolveReferences = true` — Whether to resolve `$ref` references.
- `convention = ApiConvention.INDITEX` — Default convention profile applied when no explicit category flags are set.
- Category flags: `structural`, `operational`, `security`, `documentation`, `advanced`, or `all = true`.
- `except = {"/health", "/v1/public/*"}` — Wildcard path/location exceptions.
- `justification = "..."` — Documented rationale for exceptions.

## Usage Examples

### 1. Default Inditex Convention (One Annotation, No `@Test` Needed)

```java
import inditex.oasleft.junit.ValidateOas;

class PetstoreApiContractTest {

    @ValidateOas("/petstore-api.yaml")
    void apiConformsToInditexConvention() {}
}
```

### 2. Shared Class-Level Spec + Selective Method Checks

```java
import inditex.oasleft.junit.ValidateOas;

@ValidateOas("/petstore-api.yaml")
class SelectiveApiContractTest {

    @ValidateOas(structural = true)
    void structuralStandards() {}

    @ValidateOas(
        security = true,
        except = {"/health", "/metrics"},
        justification = "Public observability endpoints"
    )
    void securityStandards() {}
}
```

## Related Documentation

- [OAS<< Core](../oas-shift-left-core/README.md)
- [Complete Rule Reference](../docs/RULES.md)
- [Examples](../oas-shift-left-examples/README.md)
- [Architecture & Design](../docs/ARCHITECTURE.md)
