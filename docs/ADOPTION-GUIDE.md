# `OAS<<` Adoption Guide, Cookbook & FAQ

Practical guide for Java teams adopting `OAS<<` (`oas-shift-left`) on greenfield or legacy OpenAPI 3.x services.

---

## 1. Your First Test in 5 Minutes

### Step 1 — Prerequisites & Local Install

`OAS<<` requires **Java 25**, **JUnit Jupiter `6.1.3`+**, and **Maven `3.9+`**.

Because the artifact is currently **`1.0-SNAPSHOT`**, install it to your local Maven cache (or configure your internal Maven registry if your organization publishes it):

```bash
./mvnw install -DskipTests
```

### Step 2 — Add the Test Dependency

Add `oas-shift-left-junit` to your service's `pom.xml` (transitively pulls in `oas-shift-left-core` — no Maven plugins, no Node.js):

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-junit</artifactId>
    <version>1.0-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```

### Step 3 — Place Your Spec & Write One Test

Place your spec at `src/test/resources/openapi.yml` (or `src/main/resources/openapi.yaml`, or pass an explicit path to `@ValidateOas`).

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.standards.ValidationScore.Grade;

class ApiContractTest {

    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void apiConformsToInditexStandards(ValidationScore score) {
        // Auto-discovers openapi.yml -> openapi.yaml
        // Runs 51 ApiConvention.INDITEX rules in-process
    }
}
```

### Step 4 — Run `./mvnw test`, Read the Output, Fix or Waive

When a violation occurs, `OAS<<` fails the JUnit test with an `OasValidationException` (`AssertionError`) sorted `MUST` first, then `SHOULD`, showing exact `Location`, `Actual`, `Expected`, and `Suggestion` lines. Either fix the spec or add a documented waiver (see [Handling Heuristic False Positives](#31-handling-heuristic-false-positives)).

---

## 2. The 4-Stage Brownfield Adoption Ladder

Rolling out 51 rules on a legacy API in one PR causes friction. Adopt incrementally in four stages:

### Stage 1 — Observe Without Blocking Builds (Day 1)

Run `score()` in a non-failing test to establish your baseline score (`0–100`, `A+`–`D`) and export a JSON breakdown for backlog triage:

```java
import static java.lang.System.Logger.Level;

import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.ViolationFormatter;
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
        // Optional: write ViolationFormatter.formatJson(score) to target/oas-report.json
    }
}
```

### Stage 2 — Stop Regressions & Breaking Removals (Week 1)

Lock in your current grade floor so technical debt cannot get worse, and block accidental breaking removals against your last released spec:

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.ValidationScore.Grade;
import org.junit.jupiter.api.Test;

class ApiRegressionGuardTest {

    // Score ratchet: fails only if grade drops below C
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

> **Important (`minGrade` without `mustOnly`)**: Using `minGrade` alone acts purely as a **score ratchet** — it disables strict zero-violation mode and tolerates existing `MUST` errors as long as the numeric score stays above the grade threshold (for example, 1 `MUST` error across 51 `INDITEX` rules deducts `0.98` points, leaving `99.02` / `Grade A`). Add `mustOnly = true` in Stage 3 as soon as you are ready to block all `MUST` errors.

### Stage 3 — Block All `MUST` Errors & Codify Waivers (Sprint 2)

Enable `mustOnly = true` to block every `MUST` error while keeping a grade floor for `SHOULD` warnings, and explicitly document any legacy paths that cannot be changed yet:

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

Once `MUST` debt is cleared and `SHOULD` warnings are under control:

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

## 3. Day-2 Cookbook

### 3.1 Handling Heuristic False Positives

Seven of the 51 rules in `ApiConvention.INDITEX` are **Heuristic** — they infer intent from path names or descriptions rather than pure schema syntax:

- **5 `MUST` / `MUST NOT` rules**: `STR-001` (`collectionsMustUsePluralNouns`), `OPS-001` (`getMustBeSafeAndIdempotent`), `OPS-004` (`putMustReplaceEntireResource`), `OPS-005` (`patchMustBePartialUpdate`), `SEC-005` (`noSensitiveDataInUrls`)
- **2 `SHOULD` rules**: `STR-009` (`allSchemasNamed`), `OPS-003` (`postCreationReturns201WithLocation`)

When a legitimate domain noun (e.g., `/v1/inventory`, `/v1/status`, `/v1/news`) triggers a heuristic rule, document a surgical waiver right in the test:

```java
OasShiftLeft.fromResource("/openapi.yaml")
        .collectionsMustUsePluralNouns()
            .except("/v1/inventory", "/v1/status")
            .withJustification("Uncountable domain nouns")
        .validate();
```

**Scoping & Wildcard Rules (`ValidationContext`)**:
- `.except(...)` right after a single rule scopes the waiver **only to that rule**.
- `.exceptAll(...)` (or `.except(...)` right after `withConvention(...)` / `useInditexConvention()` / `useManifestoConvention()`) applies **globally across all rules** regardless of registration order.
- `"/*"` matches every violation location.
- Patterns starting with `"/"` (e.g., `"/v1/legacy/*"`) match `paths.<pattern>` and nested sub-locations (`*` expands to `.*`, literal punctuation is quoted).
- Non-`/` patterns (e.g., `"components.schemas.Legacy*"`) are compiled as Java regexes with `*` replaced by `.*`.

### 3.2 Exporting Structured JSON Reports in CI

Use `ViolationFormatter.formatJson(score)` to generate a deterministic, severity-sorted JSON payload containing `score`, `grade`, `errors`, `warnings`, `violationCount`, and `violations`:

```java
import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.ViolationFormatter;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ApiScoreExportTest {

    @Test
    void exportJsonScorecard() throws Exception {
        var score =
                OasShiftLeft.fromResource("/openapi.yaml")
                        .withConvention(ApiConvention.INDITEX)
                        .score();

        var reportPath = Path.of("target/oas-scorecard.json");
        Files.createDirectories(reportPath.getParent());
        Files.writeString(reportPath, ViolationFormatter.formatJson(score));
    }
}
```

### 3.3 Multi-File `$ref` Specs & `OasParser` Strictness

- Classpath resources loaded via `OasShiftLeft.fromResource(...)` or `@ValidateOas("/api/openapi.yaml")` are resolved via `Thread.currentThread().getContextClassLoader()` and `URL.toExternalForm()`, so relative external `$ref`s (e.g., `$ref: './common.yaml#/components/schemas/Item'`) resolve cleanly when `resolveReferences = true` (default).
- **Parser strictness**: `OasParser` throws `OasParseException` whenever Swagger Parser emits *any* message in `SwaggerParseResult.getMessages()`, including structural warnings. Validate that your YAML/JSON has zero Swagger Parser warnings.
- **Disabling `$ref` resolution**: Pass `resolveReferences = false` to `OasShiftLeft.fromResource("/api.yaml", false)` or `@ValidateOas(value = "/api.yaml", resolveReferences = false)`. Note that class + method `@ValidateOas` combine `resolveReferences` with logical `AND` (`method && class`).

### 3.4 Validating Code-First / In-Memory `OpenAPI` Specs

If your service generates an OpenAPI document at runtime (for example, via `springdoc` or a build step) instead of checking in a static YAML file, parse or pass the `io.swagger.v3.oas.models.OpenAPI` instance directly:

```java
import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import io.swagger.v3.oas.models.OpenAPI;

void validateInMemorySpec(OpenAPI generatedSpec) {
    OasShiftLeft.from(generatedSpec)
            .withConvention(ApiConvention.INDITEX)
            .validateMustOnly();
}
```

### 3.5 Breaking-Change Diffing Scope

`detectBreakingChangesAgainst(...)` / `detectBreakingChangesAgainstResource(...)` checks **four breaking removal cases** (`VersioningRules.BreakingChangeRule`):
1. Removed paths (`paths./v1/orders`)
2. Removed HTTP operations on an existing path (`paths./v1/orders.delete`)
3. Removed schemas under `components/schemas`
4. Removed properties on an existing schema

It does **not** currently detect newly required request fields/parameters, narrowed value constraints/types, or tightened security schemes. Compatibility rules are also excluded from `ValidationScore`, so `OasValidationException.getScore()` is `null` when `validate()` runs with a baseline spec.

### 3.6 Writing Custom Organization Rules

Add team- or domain-specific checks without forking `OAS<<` using `.checkCustom(ruleName, spec -> ...)`:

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

*(Note: `checkCustom(...)` rules always execute at `RequirementLevel.MUST`.)*

---

## 4. Frequently Asked Questions (FAQ)

### Why does `OAS<<` require Java 25 and JUnit 6.1.3?
`pom.xml` targets `<maven.compiler.release>25</maven.compiler.release>` and JUnit Jupiter `6.1.3` (`swagger-parser-v3:2.1.49`, `jackson-bom:2.23.0`, `snakeyaml:2.7`). If your service runs on Java 21 LTS or JUnit 5 today, open an issue in this repository so Java 21 / JUnit 5 compatibility can be prioritized on the [Roadmap](ROADMAP.md).

### Does my local `ValidationScore` guarantee the exact same grade as the remote Inditex CI API Scoring service?
**No — treat it as a fast local early-warning scorecard, not a 1:1 certification guarantee.** `OAS<<` implements 51 Inditex-aligned rules in pure Java using a transparent linear deduction formula (`docs/RULES.md`), whereas the remote CI service runs Spectral rulesets and its own server-side scoring engine. Using `OAS<<` locally catches the vast majority of naming, OWASP input-bound, OAuth2, and documentation flaws before you push.

### Why did `@ValidateOas` fail on a `SHOULD` warning?
By default (`mustOnly = false`, `minGrade = Grade.D`), `@ValidateOas` runs in **strict zero-violation mode** (`100.0` / `Grade A+`). If you want `SHOULD` warnings to be non-blocking, use `@ValidateOas(mustOnly = true)` or `@ValidateOas(mustOnly = true, minGrade = Grade.A)`. See the [mode decision matrix](../oas-shift-left-junit/README.md#validateoas-mode-decision-matrix).

### Why did `@ValidateOas(minGrade = Grade.A)` pass even though my spec had a `MUST` error?
Setting `minGrade` above `Grade.D` without `mustOnly = true` switches to **grade-threshold mode** (useful as a brownfield score ratchet). Across 51 `INDITEX` rules, a single `MUST` error deducts `0.98` points (`99.02` = `Grade A`). Pair them as `@ValidateOas(mustOnly = true, minGrade = Grade.A)` whenever `MUST` violations should fail the build.

### Why didn't `@ValidateOas(structural = true)` run all 23 `STR-*` rules?
Explicit category flags (`structural`, `operational`, `security`, `documentation`, `advanced`) run curated subsets (`7 / 12 / 5 / 4 / 6` rules). Use default `@ValidateOas` (or `all = true`) for the full 51-rule `ApiConvention.INDITEX` suite, or call individual methods via `OasShiftLeft` for opt-in rules. See the `Profiles` column in [`docs/RULES.md`](RULES.md).

### Will `oas-shift-left` conflict with my Spring Boot Jackson or SnakeYAML versions?
`oas-shift-left-core` depends on `swagger-parser-v3:2.1.49` with Jackson `2.23.0` and SnakeYAML `2.7` declared in the parent POM. Keep `oas-shift-left-junit` / `oas-shift-left-core` in `<scope>test</scope>` so it never leaks onto your runtime classpath, and if your service manages Jackson/SnakeYAML via a platform BOM (e.g., Spring Boot), Maven's dependency mediation will prefer your project's managed versions.
