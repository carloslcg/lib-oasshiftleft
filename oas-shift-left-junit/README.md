# OAS<< JUnit Extension (`oas-shift-left-junit`)

Declarative, single-annotation JUnit extension (`@ValidateOas` + `OasShiftLeftExtension`) for validating and scoring OpenAPI 3.x specifications inside JUnit tests.

## Prerequisites & Maven Dependency

- **Java 25** · **JUnit Jupiter `6.1.3`+** · **Maven 3.9+**
- Current artifact version: `1.0-SNAPSHOT` (run `./mvnw install` from the repository root, or point to your internal Maven registry once published).

Add `oas-shift-left-junit` to your service's `pom.xml` (transitively brings in `oas-shift-left-core`):

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-junit</artifactId>
    <version>1.0-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```

## `@ValidateOas` Mode Decision Matrix

`@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, so test methods only need `@ValidateOas` (no separate `@Test` required).

| Annotation | What Runs | Fails On | Best For |
|---|---|---|---|
| `@ValidateOas` | `INDITEX` (**51 rules**) | **Any** violation (`MUST` or `SHOULD`) | Greenfield / strict `A+` (`100.0`) |
| `@ValidateOas(minGrade = Grade.C)` | `INDITEX` (**51 rules**) | Grade `< C` *(score ratchet — allows `MUST` errors while score ≥ cutoff)* | Brownfield debt floor |
| `@ValidateOas(mustOnly = true)` | `INDITEX` (**51 rules**) | Any `MUST` violation (`SHOULD` warnings allowed) | Blocking critical flaws |
| `@ValidateOas(mustOnly = true, minGrade = Grade.A)` | `INDITEX` (**51 rules**) | Any `MUST` violation **or** Grade `< A` | **Recommended release gate** |

> **Important (`minGrade` without `mustOnly`)**: Setting `minGrade` above `Grade.D` disables strict zero-violation mode without automatically enabling `mustOnly`. With 51 `INDITEX` rules, a spec with 1 `MUST` error still scores `99.02` (`Grade A`) and passes `@ValidateOas(minGrade = Grade.A)`. **Always pair `minGrade` with `mustOnly = true` when you want `MUST` violations to fail the build.**

## Attributes Reference

- `value` — Optional OpenAPI specification location:
  - Classpath resource (`"/api.yaml"` or `"classpath:/api.yaml"`)
  - Filesystem path (`"src/main/resources/api.yaml"`, `"file:..."`, or absolute path)
  - HTTP/HTTPS URL (`"https://..."`)
  - When omitted on a method, inherits `value` from the enclosing class's `@ValidateOas`; if still empty, auto-discovers `classpath:/openapi.yml` → `classpath:/openapi.yaml` → `./openapi.yml` → `./openapi.yaml`.
- `resolveReferences = true` — Whether to resolve `$ref` references. When both class and method annotations are present, `OasShiftLeftExtension` combines them with logical `AND` (`method && class`) — a method cannot re-enable `resolveReferences = true` if the enclosing class sets `resolveReferences = false`.
- `convention = ApiConvention.INDITEX` — Convention profile applied when no explicit category flags are set (`INDITEX` = 51 rules, `MANIFESTO` = 30 rules). Setting `ApiConvention.NONE` with no category flags fails fast with `IllegalStateException`.
- `mustOnly = false` — Fail only on `MUST` errors (unless `minGrade` is not met).
- `minGrade = ValidationScore.Grade.D` — Minimum required grade (`D < C < B < A < A_PLUS`). See the mode decision matrix above.
- `except = {"/v1/health", "/v1/public/*"}` — Wildcard path/location exceptions (merged with enclosing class exceptions).
- `justification = "..."` — Documented rationale for exceptions (inherited from enclosing class when omitted on a method).

### Category Flags vs. Convention Profiles

Explicit category flags run curated subsets rather than all 81 rules (see [`docs/RULES.md`](../docs/RULES.md) for the exact per-rule mapping):

| Flag | Rules Executed | Notes |
|---|---|---|
| `all = true` | **51 rules** | Applies full `ApiConvention.INDITEX` (plus `advanced` if `advanced = true` is also set). |
| `structural = true` | **7 / 23** `STR-*` | Plural nouns, kebab-case, max depth 3, versioning, no inline schemas, named schemas, query param schemas. |
| `operational = true` | **12 / 26** `OPS-*` | HTTP method semantics, 2xx success, 429/503 `Retry-After`, validation error details, pagination, JSON. |
| `security = true` | **5 / 12** `SEC-*` | HTTPS production servers, no Basic over HTTP, no sensitive URL data, auth by default, CORS wildcard. |
| `documentation = true` | **4 / 8** `DOC-*` | Complete `info`, operation descriptions, `operationId`, schema property descriptions. |
| `advanced = true` | **6 / 12** `ADV-*` | Webhook security, callback schemas, HATEOAS links + RFC 8288, `Idempotency-Key`, bulk limits. |

### Class-Level `@ValidateOas` Lifecycle

- When `@ValidateOas` is placed on a test class that has at least one **plain** `@Test`, `@ParameterizedTest`, `@RepeatedTest`, or `@TestFactory` method (without a method-level `@ValidateOas`), validation runs **once in `beforeAll`** and the resulting `ValidationScore` / `OpenAPI` can be injected into every test method.
- When every method in the class carries its own `@ValidateOas`, the class-level annotation acts purely as shared default configuration (`value`, `resolveReferences`, `except`, `justification`) and does not trigger a separate `beforeAll` run.

## Usage Examples

### 1. Zero-Argument Default Validation (`openapi.yml` → `openapi.yaml`)

```java
import inditex.oasleft.junit.ValidateOas;

class ApiContractTest {

    @ValidateOas
    void apiConformsToInditexConvention() {}
}
```

### 2. Recommended Release Gate (`mustOnly` + `minGrade` + Parameter Injection)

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
            except = {"/v1/health", "/v1/metrics"},
            justification = "Public observability endpoints")
    void securityStandards() {}
}
```

## Related Documentation

- [Adoption Guide & FAQ](../docs/ADOPTION-GUIDE.md)
- [OAS<< Core](../oas-shift-left-core/README.md)
- [Complete Rule Reference (81 Rules)](../docs/RULES.md)
- [Examples](../oas-shift-left-examples/README.md)
- [Architecture & Design](../docs/ARCHITECTURE.md)
