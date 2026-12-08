# `OAS<<` User Guide & API Reference

Complete onboarding, brownfield rollout, JUnit extension (`@ValidateOas`), and Core Fluent DSL (`OasShiftLeft` / `StandardsBuilder`) reference.

See [`README.md`](../README.md#2-minute-setup) for prerequisites (`Java 25`, `JUnit 6.1.3+`, `Maven 3.9+`) and the Maven `<dependency>` snippet. *(If you only need the fluent DSL without JUnit integration, depend on `inditex.oasleft:oas-shift-left-core` instead of `oas-shift-left-junit`.)*

---

## 1. The 4-Stage Brownfield Adoption Ladder

Rolling out all 51 `ApiConvention.INDITEX` rules on a legacy API in one PR causes friction. Adopt incrementally in four stages:

### Stage 1 — Observe Without Blocking Builds (Day 1)

Run `score()` in a non-failing test to establish your baseline score (`0–100`, `A+`–`D`) and optionally export JSON for backlog triage:

```java
import static java.lang.System.Logger.Level;

import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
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

### Stage 2 — Stop Regressions & Breaking Removals (Week 1)

Lock in your current grade floor so quality cannot regress, and block accidental breaking removals against your last released spec:

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.ValidationScore.Grade;
import org.junit.jupiter.api.Test;

class ApiRegressionGuardTest {

    // Score ratchet: fails only if grade drops below C (see mode matrix below)
    @ValidateOas(value = "/openapi.yaml", minGrade = Grade.C)
    void apiDoesNotRegressBelowGradeC() {}

    @Test
    void noBreakingRemovalsAgainstLastRelease() {
        OasShiftLeft.fromResource("/openapi.yaml")
                .detectBreakingChangesAgainstResource("/openapi-last-release.yaml")
                .validate();
    }
}
```

### Stage 3 — Block All `MUST` Errors & Codify Waivers (Sprint 2)

Enable `mustOnly = true` to block every `MUST` error while keeping a grade floor for `SHOULD` warnings, and document any legacy paths that cannot be changed yet:

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore.Grade;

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
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore.Grade;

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
| `@ValidateOas` | `INDITEX` (**51 rules**) | **Any** violation (`MUST` or `SHOULD`) | Greenfield / strict `A+` (`100.0`) |
| `@ValidateOas(minGrade = Grade.C)` | `INDITEX` (**51 rules**) | Grade `< C` *(score ratchet — tolerates `MUST` errors while score ≥ cutoff)* | Brownfield debt floor |
| `@ValidateOas(mustOnly = true)` | `INDITEX` (**51 rules**) | Any `MUST` violation (`SHOULD` warnings allowed) | Blocking critical flaws |
| `@ValidateOas(mustOnly = true, minGrade = Grade.A)` | `INDITEX` (**51 rules**) | Any `MUST` violation **or** Grade `< A` | **Recommended release gate** |

> **Important (`minGrade` without `mustOnly`)**: Setting `minGrade` above `Grade.D` disables strict zero-violation mode without enabling `mustOnly`. With 51 `INDITEX` rules, a spec with 1 `MUST` error still scores `99.02` (`Grade A`) and passes `@ValidateOas(minGrade = Grade.A)`. **Always pair `minGrade` with `mustOnly = true` whenever `MUST` violations should fail the build.**

### Attributes

- `value` — Optional OpenAPI spec location: classpath resource (`"/api.yaml"` or `"classpath:/api.yaml"`), filesystem path (`"src/main/resources/api.yaml"`, `"file:..."`, or absolute path), or HTTP/HTTPS URL. When omitted on a method, inherits `value` from the enclosing class's `@ValidateOas`; if still empty, auto-discovers `classpath:/openapi.yml` → `classpath:/openapi.yaml` → `./openapi.yml` → `./openapi.yaml`.
- `resolveReferences = true` — Whether to resolve `$ref` references. When present on both class and method, `OasShiftLeftExtension` combines them with logical `AND` (`method && class`) — a method cannot re-enable `true` if the enclosing class sets `false`.
- `convention = ApiConvention.INDITEX` — Applied when no explicit category flags are set (`INDITEX` = 51 rules, `MANIFESTO` = 30 rules). Setting `ApiConvention.NONE` with no category flags fails fast with `IllegalStateException`.
- `mustOnly = false` — Fail only on `MUST` errors (unless `minGrade` is not met).
- `minGrade = ValidationScore.Grade.D` — Minimum required grade (`D < C < B < A < A_PLUS`). See mode matrix above.
- `except = {"/v1/health", "/v1/public/*"}` — Wildcard path/location exceptions (merged with enclosing class exceptions).
- `justification = "..."` — Documented rationale for exceptions (inherited from enclosing class when omitted on a method).

### Category Flags vs. Convention Profiles

Explicit category flags run curated subsets rather than all 81 rules (exact per-rule membership is tagged in [`docs/RULES.md`](RULES.md)):

| Flag | Rules Executed | Scope |
|---|---|---|
| `all = true` | **51 rules** | Full `ApiConvention.INDITEX` (plus `advanced` if `advanced = true` is also set). |
| `structural = true` | **7 / 23** `STR-*` | Plural nouns, kebab-case, max depth 3, versioning, no inline schemas, named schemas, query param schemas. |
| `operational = true` | **12 / 26** `OPS-*` | HTTP method semantics, 2xx success, 429/503 `Retry-After`, validation error details, pagination, JSON. |
| `security = true` | **5 / 12** `SEC-*` | HTTPS production servers, no Basic over HTTP, no sensitive URL data, auth by default, CORS wildcard. |
| `documentation = true` | **4 / 8** `DOC-*` | Complete `info`, operation descriptions, `operationId`, schema property descriptions. |
| `advanced = true` | **6 / 12** `ADV-*` | Webhook security, callback schemas, HATEOAS links + RFC 8288, `Idempotency-Key`, bulk limits. |

### Class-Level Lifecycle & Method Overrides

- If a class annotated with `@ValidateOas` has at least one **plain** `@Test`, `@ParameterizedTest`, `@RepeatedTest`, or `@TestFactory` method (without method-level `@ValidateOas`), validation runs **once in `beforeAll`** and `ValidationScore` / `OpenAPI` can be injected into every test method.
- If every method carries its own `@ValidateOas`, the class annotation acts solely as shared defaults (`value`, `resolveReferences`, `except`, `justification`) with no `beforeAll` run:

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

---

## 3. Core Fluent DSL Reference (`OasShiftLeft` / `StandardsBuilder`)

### Entry Points & `$ref` / Parser Strictness

- `OasShiftLeft.fromDefault()` — Auto-discovers `classpath:/openapi.yml` → `classpath:/openapi.yaml` → `./openapi.yml` → `./openapi.yaml`.
- `OasShiftLeft.from(String specPath)` — Loads YAML/JSON from the filesystem.
- `OasShiftLeft.fromResource(String resourcePath)` — Loads from classpath via TCCL + `URL.toExternalForm()`, resolving relative external `$ref`s (e.g., `$ref: './common.yaml#/components/schemas/Item'`) when `resolveReferences = true` (default).
- `OasShiftLeft.fromUrl(String url)` — Loads from HTTP/HTTPS.
- `OasShiftLeft.from(OpenAPI spec)` — Validates an in-memory Swagger `OpenAPI` object (useful for code-first / `springdoc` specs).

> **Parser Strictness (`OasParser`)**: Any error or warning in `SwaggerParseResult.getMessages()` throws `OasParseException`, even if Swagger Parser partially constructed an `OpenAPI` model. Fix schema syntax warnings in the spec before validating. Pass `resolveReferences = false` (e.g., `OasShiftLeft.fromResource("/api.yaml", false)`) to disable `$ref` expansion.

### Waivers, Heuristic Rules & Wildcard Matching

All 80 single-spec rule methods return `StandardsBuilder` directly for flat chaining (optional `.checkX()` category markers remain supported). Seven of the 51 `INDITEX` rules are **Heuristic** (`STR-001`, `OPS-001`, `OPS-004`, `OPS-005`, `SEC-005` at `MUST`/`MUST NOT`; `STR-009`, `OPS-003` at `SHOULD`). When a legitimate domain pattern (e.g., `/v1/inventory` or `/v1/status`) triggers a heuristic rule, waive it surgically:

```java
OasShiftLeft.fromResource("/openapi.yaml")
        .collectionsMustUsePluralNouns()
            .except("/v1/inventory", "/v1/status")
            .withJustification("Uncountable domain nouns")
        .validate();
```

**Scoping & Pattern Matching (`ValidationContext`)**:
- `.except(...)` / `.withJustification(...)` right after a single rule scopes the waiver **only to that rule**.
- `.exceptAll(...)` applies **globally across all rules** regardless of registration order (`.except(...)` also applies globally if invoked immediately after `withConvention(...)`, `useInditexConvention()`, `useManifestoConvention()`, or `detectBreakingChanges()`, which reset the active rule pointer).
- `"/*"` matches every violation location.
- Patterns starting with `"/"` (e.g., `"/v1/legacy/*"`) match `paths.<pattern>` and nested sub-locations (`*` expands to `.*`, literal punctuation is quoted).
- Non-`/` patterns (e.g., `"components.schemas.Legacy*"`) compile as Java regexes with `*` replaced by `.*`.

### Single-Pass Scoring & CI JSON Export

`score()` evaluates all registered rules once and returns a `ValidationScore` (`0.00–100.00`, `Grade` ordered `D < C < B < A < A_PLUS`). Avoid calling both `score()` and `isValid()` on the same builder—check `score.violations().isEmpty()` instead to avoid running rules twice:

```java
import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.ViolationFormatter;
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

### Breaking-Removal Diffing (`STR-007`)

`detectBreakingChangesAgainst(String path)`, `detectBreakingChangesAgainstResource(String resource)`, `detectBreakingChangesAgainst(OpenAPI oldSpec)`, or `detectBreakingChanges().validate(oldSpec)` statically check **four breaking removal cases** (`VersioningRules.BreakingChangeRule`):
1. Removed paths (`paths./v1/orders`)
2. Removed HTTP operations on an existing path (`paths./v1/orders.delete`)
3. Removed schemas under `components/schemas`
4. Removed properties on an existing schema

It does **not** currently detect newly required request fields/parameters, narrowed constraints/types, or tightened security schemes. Compatibility rules are excluded from `ValidationScore`, so `OasValidationException.getScore()` returns `null` when `validate()` runs with a baseline spec.

### Custom Organization Rules

Add team- or domain-specific checks without forking `OAS<<`:

```java
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.Violation;
import java.util.List;

OasShiftLeft.fromResource("/openapi.yaml")
        .checkCustom(
                "mustDeclareContactEmail",
                spec -> {
                    var email =
                            spec.getInfo() != null && spec.getInfo().getContact() != null
                                    ? spec.getInfo().getContact().getEmail()
                                    : null;
                    if (email == null || !email.endsWith("@inditex.com")) {
                        return List.of(
                                new Violation(
                                        "mustDeclareContactEmail",
                                        "API contact email must belong to @inditex.com",
                                        "info.contact.email",
                                        String.valueOf(email),
                                        "team@inditex.com",
                                        "Set info.contact.email to your team mailing list"));
                    }
                    return List.of();
                })
        .validate();
```

*(Note: `checkCustom(...)` rules always execute at `RequirementLevel.MUST`; `RuleExecutor` tags emitted violations with the rule's level.)*

### Exception Contract (`OasValidationException`)

`OasValidationException` extends `AssertionError` so JUnit reports contract failures as assertion failures rather than runtime errors. It exposes `getViolations()`, `getViolationCount()`, and `getScore()` (`null` for compatibility-only or manual constructors). Calling `validate()` or `validateMustOnly()` with zero rules registered throws `IllegalStateException`.

---

## 4. FAQ

### Why does `OAS<<` require Java 25 and JUnit 6?
Root [`pom.xml`](../pom.xml) compiles with Java 25 and JUnit Jupiter 6. If your team runs on Java 21 LTS or JUnit 5 today, open a GitHub Issue so compatibility demand can be tracked.

### Does my local `ValidationScore` guarantee the exact same grade as remote Inditex CI API Scoring?
**No — treat it as a fast local early-warning scorecard, not a 1:1 certification guarantee.** `OAS<<` runs 51 Inditex-aligned Java rules with the transparent linear deduction formula in [`docs/RULES.md`](RULES.md), whereas remote CI runs Spectral rulesets and its own server-side engine.

### Why did `@ValidateOas` fail on a `SHOULD` warning?
With default attributes (`mustOnly = false`, `minGrade = Grade.D`), `@ValidateOas` runs in strict zero-violation mode (`100.0` / `Grade A+`). Use `@ValidateOas(mustOnly = true)` or `@ValidateOas(mustOnly = true, minGrade = Grade.A)` to allow `SHOULD` warnings (see the [Mode Decision Matrix](#mode-decision-matrix)).

### Why didn't `@ValidateOas(structural = true)` run all 23 `STR-*` rules?
Category flags execute curated subsets (see [Category Flags vs. Convention Profiles](#category-flags-vs-convention-profiles)). Use default `@ValidateOas` / `all = true` for the full 51-rule `INDITEX` suite, or call opt-in rule methods directly on `OasShiftLeft`.

### Will `oas-shift-left` conflict with my Spring Boot Jackson or SnakeYAML versions?
`oas-shift-left-core` pulls in Swagger Parser, Jackson, and SnakeYAML (exact versions are managed in root [`pom.xml`](../pom.xml)). Keep `oas-shift-left-junit` / `oas-shift-left-core` in `<scope>test</scope>` so it never leaks onto your runtime classpath; Maven dependency mediation will prefer versions managed by your service's platform BOM.
