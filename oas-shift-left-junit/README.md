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

`@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, so test methods only need `@ValidateOas` (no separate `@Test` annotation required). Test methods may also declare `ValidationScore` and/or `OpenAPI` parameters to inspect the computed result directly:

- `value` — Optional OpenAPI specification location: classpath resource (`"/api.yaml"` or `"classpath:/api.yaml"`), file path (`"src/main/resources/api.yaml"`, `"file:..."`, or absolute path), or URL (`"https://..."`). When omitted, inherits `value` from the enclosing class's `@ValidateOas`; if still empty, auto-discovers **`openapi.yml`** (falling back to **`openapi.yaml`**) from the classpath or working directory.
- `resolveReferences = true` — Whether to resolve `$ref` references (inherited from enclosing class when overridden on a method).
- `convention = ApiConvention.INDITEX` — Default convention profile applied when no explicit category flags are set. Setting `ApiConvention.NONE` with no category flags fails fast with `IllegalStateException`.
- Category flags: `structural`, `operational`, `security`, `documentation`, `advanced`, or `all = true` (applies the full `ApiConvention.INDITEX` suite, plus `advanced` rules if `advanced = true` is also set).
- `mustOnly = false` — When `true`, fails only on `MUST` errors (allowing `SHOULD` warnings unless `minGrade` is not met).
- `minGrade = ValidationScore.Grade.D` — Minimum required Inditex grade (`D < C < B < A < A_PLUS`). When set above `D`, passes as long as the computed grade meets or exceeds `minGrade` (and zero `MUST` errors when `mustOnly = true`).
- `except = {"/health", "/v1/public/*"}` — Wildcard path/location exceptions (merged with enclosing class exceptions).
- `justification = "..."` — Documented rationale for exceptions (inherited from enclosing class if omitted on a method).

## Usage Examples

### 1. Zero-Argument Default Validation (`openapi.yml` → `openapi.yaml`, No `@Test` Needed)

```java
import inditex.oasleft.junit.ValidateOas;

class ApiContractTest {

    @ValidateOas
    void apiConformsToInditexConvention() {}
}
```

### 2. Grade Gates, `mustOnly`, and `ValidationScore` / `OpenAPI` Injection

```java
import static org.assertj.core.api.Assertions.assertThat;

import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.standards.ValidationScore.Grade;
import io.swagger.v3.oas.models.OpenAPI;

class ApiReleaseGateTest {

    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void releaseBarMet(ValidationScore score, OpenAPI spec) {
        assertThat(score.errors()).isZero();
        assertThat(score.grade()).isGreaterThanOrEqualTo(Grade.A);
        assertThat(spec.getInfo().getVersion()).isNotBlank();
    }
}
```

### 3. Shared Class-Level Spec + Selective Method Checks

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
