# `OAS<<` User Guide & API Reference

Complete onboarding, brownfield rollout, JUnit extension (`@ValidateOas`), and Core Fluent DSL (`OasShiftLeft` / `StandardsBuilder`) reference.

See [`README.md`](../README.md#2-minute-setup) for prerequisites (`Java 17+`, `JUnit 5.14+ / 6.x`, `Maven 3.9+`) and the Maven BOM / `<dependency>` snippet. *(If you only need the fluent DSL without JUnit integration, depend on `com.inditex.oas.shift.left:oas-shift-left-core` instead of `oas-shift-left-junit`.)*

---

## 1. The 4-Stage Brownfield Adoption Ladder

Rolling out all 60 `ApiConvention.INDITEX` rules on a legacy API in one PR causes friction. Adopt incrementally in four stages:

### Stage 1 — Observe Without Blocking Builds (Day 1)

Run `score()` in a non-failing test to establish your baseline score (`0–100`, `A+`–`D`) and optionally export JSON for backlog triage:

```java
import static java.lang.System.Logger.Level;

import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import org.junit.jupiter.api.Test;

class ApiBaselineObservationTest {

    private static final System.Logger LOGGER =
            System.getLogger(ApiBaselineObservationTest.class.getName());

    @Test
    void reportCurrentApiScore() {
        var score =
                OasShiftLeft.fromResource("/openapi.yaml")
                        .withConvention(ApiConvention.INDITEX)
                        .score();

        LOGGER.log(
                Level.INFO,
                "Current API score: {0}/100 (Grade {1}) — {2} MUST, {3} SHOULD",
                score.score(),
                score.grade().label(),
                score.errors(),
                score.warnings());
    }
}
```

### Stage 2 — Stop Regressions & Breaking Changes (Week 1)

Lock in your current grade floor so quality cannot regress, and block accidental breaking changes against your last released spec:

```java
import com.inditex.oas.shift.left.junit.ValidateOas;
import com.inditex.oas.shift.left.standards.ValidationScore.Grade;

class ApiRegressionGuardTest {

    // Score ratchet + baseline compatibility guard
    @ValidateOas(
            value = "/openapi.yaml",
            baseline = "/openapi-last-release.yaml",
            minGrade = Grade.C)
    void apiDoesNotRegressOrIntroduceBreakingChanges() {}
}
```

### Stage 3 — Block All `MUST` Errors & Codify Waivers (Sprint 2)

Enable `mustOnly = true` to block every `MUST` error while keeping a grade floor for `SHOULD` warnings, and document any legacy paths that cannot be changed yet:

```java
import com.inditex.oas.shift.left.junit.ValidateOas;
import com.inditex.oas.shift.left.standards.ValidationScore.Grade;

class ApiMustGateTest {

    @ValidateOas(
            value = "/openapi.yaml",
            mustOnly = true,
            minGrade = Grade.B,
            except = {"/v1/legacy/*", "/v1/health"},
            justification = "Legacy routes scheduled for v2 retirement; health probe is public")
    void zeroMustErrorsAndMinimumGradeB() {}
}
```

### Stage 4 — Release Gate / Greenfield Bar

```java
import com.inditex.oas.shift.left.junit.ValidateOas;
import com.inditex.oas.shift.left.standards.ValidationScore.Grade;

class ApiReleaseGateTest {

    // Recommended release gate: zero MUST errors AND Grade >= A (90.0+)
    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void meetsReleaseBar() {}

    // Strict greenfield mode: zero MUST and zero SHOULD violations (100.0 / Grade A+)
    @ValidateOas
    void meetsStrictAPlus() {}
}
```

---

## 2. JUnit Extension Reference (`@ValidateOas`)

`@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, so test methods need no separate `@Test`. Methods may also declare `ValidationScore` and/or `io.swagger.v3.oas.models.OpenAPI` parameters to inspect results directly.

### Mode Decision Matrix

| Annotation | What Runs | Fails On | Best For |
|---|---|---|---|
| `@ValidateOas` | `INDITEX` (**60 rules**) | **Any** violation (`MUST` or `SHOULD`) | Greenfield / strict `A+` (`100.0`) |
| `@ValidateOas(minGrade = Grade.C)` | `INDITEX` (**60 rules**) | Grade `< C` *(score ratchet — tolerates `MUST` errors while score ≥ cutoff)* | Brownfield debt floor |
| `@ValidateOas(mustOnly = true)` | `INDITEX` (**60 rules**) | Any `MUST` violation (`SHOULD` warnings allowed) | Blocking critical flaws |
| `@ValidateOas(mustOnly = true, minGrade = Grade.A)` | `INDITEX` (**60 rules**) | Any `MUST` violation **or** Grade `< A` | **Recommended release gate** |

> **Important (`minGrade` without `mustOnly`)**: Setting `minGrade` above `Grade.D` disables strict zero-violation mode without enabling `mustOnly`. **Always pair `minGrade` with `mustOnly = true` whenever `MUST` violations should fail the build.**

### Attributes

- `value` — Optional OpenAPI spec location: classpath resource (`"/api.yaml"` or `"classpath:/api.yaml"`), filesystem path (`"src/main/resources/api.yaml"`, `"file:..."`, or absolute path), or HTTP/HTTPS URL. When omitted on a method, inherits `value` from the enclosing class's `@ValidateOas`; if still empty, auto-discovers `openapi.yml`, `openapi.yaml`, `openapi-rest.yml`, `openapi-rest.yaml`, or `apis/**/openapi-rest.yml`.
- `baseline` — Optional baseline OpenAPI spec location to check for breaking changes (`detectBreakingChangesAgainst(...)`).
- `resolveReferences = true` — Whether to resolve `$ref` references. When present on both class and method, `OasShiftLeftExtension` combines them with logical `AND` (`method && class`).
- `convention = ApiConvention.INDITEX` — Applied when no explicit category flags are set (`INDITEX` = 60 rules, `MANIFESTO` = 30 rules). Setting `ApiConvention.NONE` with no category flags or baseline fails fast with `IllegalStateException`.
- `mustOnly = false` — Fail only on `MUST` errors (unless `minGrade` is not met).
- `minGrade = ValidationScore.Grade.D` — Minimum required grade (`D < C < B < A < A_PLUS`).
- `except = {"/v1/health", "/v1/public/*"}` — Wildcard path/location exceptions (merged with enclosing class exceptions).
- `justification = "..."` — Documented rationale for exceptions (inherited from enclosing class when omitted on a method).

### Category Flags vs. Convention Profiles

Explicit category flags run curated subsets rather than all 90 rules (exact per-rule membership is tagged in [`docs/RULES.md`](RULES.md)):

| Flag | Rules Executed | Scope |
|---|---|---|
| `all = true` | **60 rules** | Full `ApiConvention.INDITEX` (plus `advanced` if `advanced = true` is also set). |
| `structural = true` | **7 / 29** `STR-*` | Plural nouns, kebab-case, max depth 3, versioning, no inline schemas, named schemas, query param schemas. |
| `operational = true` | **12 / 27** `OPS-*` | HTTP method semantics, 2xx success, 429/503 `Retry-After`, validation error details, pagination, JSON. |
| `security = true` | **5 / 12** `SEC-*` | HTTPS production servers, no Basic over HTTP, no sensitive URL data, auth by default, CORS wildcard. |
| `documentation = true` | **4 / 10** `DOC-*` | Complete `info`, operation descriptions, `operationId`, schema property descriptions. |
| `advanced = true` | **6 / 12** `ADV-*` | Webhook security, callback schemas, HATEOAS links + RFC 8288, `Idempotency-Key`, bulk limits. |

### Class-Level Lifecycle & Method Overrides

- If a class annotated with `@ValidateOas` has at least one **plain** `@Test`, `@ParameterizedTest`, `@RepeatedTest`, or `@TestFactory` method (without method-level `@ValidateOas`), validation runs **once in `beforeAll`** and `ValidationScore` / `OpenAPI` can be injected into every test method.
- If every method carries its own `@ValidateOas`, the class annotation acts solely as shared defaults (`value`, `baseline`, `resolveReferences`, `except`, `justification`) with no `beforeAll` run:

```java
import com.inditex.oas.shift.left.junit.ValidateOas;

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

---

## 3. Core Fluent DSL Reference (`OasShiftLeft` / `StandardsBuilder`)

### Entry Points & `$ref` / Parser Strictness

- `OasShiftLeft.fromDefault()` — Auto-discovers `openapi.yml`, `openapi.yaml`, `openapi-rest.yml`, `openapi-rest.yaml`, or `apis/**/openapi-rest.yml` from the classpath or working directory.
- `OasShiftLeft.from(String specPath)` — Loads YAML/JSON from the filesystem.
- `OasShiftLeft.fromResource(String resourcePath)` — Loads from classpath via TCCL + `URL.toExternalForm()`, resolving relative external `$ref`s and mapping standard Inditex JFrog error schemas (`inditex.jfrog.io/.../errors.yml`) offline.
- `OasShiftLeft.fromUrl(String url)` — Loads from HTTP/HTTPS.
- `OasShiftLeft.from(OpenAPI spec)` — Validates an in-memory Swagger `OpenAPI` object.

### Waivers, Rule Deduplication & Wildcard Matching

All single-spec rule methods return `StandardsBuilder` directly for flat chaining, and `ValidationContext` deduplicates registered rules by name. You can apply a full convention profile and then re-invoke any individual rule to attach a rule-scoped waiver:

```java
OasShiftLeft.fromResource("/openapi.yaml")
        .withConvention(ApiConvention.INDITEX)
        .collectionsMustUsePluralNouns()
            .except("/v1/inventory", "/v1/status")
            .withJustification("Uncountable domain nouns")
        .validate();
```

### Single-Pass Scoring & CI JSON Export

`score()` evaluates all registered rules once and returns a `ValidationScore` (`0.00–100.00`, `Grade` ordered `D < C < B < A < A_PLUS`). Avoid calling both `score()` and `isValid()` on the same builder—check `score.violations().isEmpty()` instead to avoid running rules twice:

```java
import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.ViolationFormatter;
import java.nio.file.Files;
import java.nio.file.Path;

var score =
        OasShiftLeft.fromResource("/openapi.yaml")
                .withConvention(ApiConvention.INDITEX)
                .score();

boolean valid = score.violations().isEmpty();
var reportPath = Path.of("target/oas-scorecard.json");
Files.createDirectories(reportPath.getParent());
Files.writeString(reportPath, ViolationFormatter.formatJson(score));
```

### Breaking-Change Diffing (`STR-007`)

`detectBreakingChangesAgainst(String path)`, `detectBreakingChangesAgainstResource(String resource)`, `detectBreakingChangesAgainst(OpenAPI oldSpec)`, or `@ValidateOas(baseline = "...")` statically check:
1. Removed paths (`paths./v1/orders`)
2. Removed HTTP operations on an existing path (`paths./v1/orders.delete`)
3. Removed schemas under `components/schemas` and removed schema properties
4. Newly added `required` request body properties or newly `required: true` parameters
5. Changed property or parameter primary types (e.g., `string` → `integer`)

### Custom Organization Rules

Add team- or domain-specific checks at any `RequirementLevel` (`MUST`, `SHOULD`, or `MAY`) without forking `OAS<<`:

```java
import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.Violation;
import java.util.List;

OasShiftLeft.fromResource("/openapi.yaml")
        .checkCustom(
                "mustDeclareContactEmail",
                RequirementLevel.SHOULD,
                spec -> {
                    var email =
                            spec.getInfo() != null && spec.getInfo().getContact() != null
                                    ? spec.getInfo().getContact().getEmail()
                                    : null;
                    if (email == null || !email.endsWith("@inditex.com")) {
                        return List.of(
                                new Violation(
                                        "mustDeclareContactEmail",
                                        "API contact email should belong to @inditex.com",
                                        "info.contact.email",
                                        String.valueOf(email),
                                        "team@inditex.com",
                                        "Set info.contact.email to your team mailing list"));
                    }
                    return List.of();
                })
        .validateMustOnly();
```

### Exception Contract (`OasValidationException`)

`OasValidationException` extends `AssertionError` so JUnit reports contract failures as assertion failures rather than runtime errors. It exposes `getViolations()`, `getViolationCount()`, and `getScore()`. Calling `validate()` or `validateMustOnly()` with zero rules registered throws `IllegalStateException`.
