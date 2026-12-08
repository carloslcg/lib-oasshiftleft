<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/oas-wordmark-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/oas-wordmark-light.svg">
  <img alt="OAS<< — Shift-Left OpenAPI Governance &amp; Scoring for Java" src="docs/assets/oas-wordmark-light.svg" width="208" height="56">
</picture>

**Shift-Left OpenAPI Governance & Scoring for Java**

Stop waiting for CI to tell you your OpenAPI spec failed design review. Catch REST naming, OWASP input-bound, OAuth2 security, and breaking-removal issues **in-process inside JUnit**—before `git push`. Built as a developer safety net, not compliance police: zero Maven plugins, zero Node.js, zero CI YAML, and full team control over strictness (`score()`, `minGrade`, `mustOnly`, code-reviewed waivers, and custom rules).

[Java 25](https://openjdk.java.net/) · [JUnit 6.1.3+](pom.xml) · Maven 3.9+ · [81 Built-In Rules (51 Inditex Default)](docs/RULES.md) · [>95% Coverage](pom.xml) · `1.0-SNAPSHOT` · [Unlicense](UNLICENSE)

---

## 2-Minute Setup

Add `oas-shift-left-junit` to your service's `pom.xml` (transitively brings in `oas-shift-left-core`):

```xml
<!-- If not yet published to your internal Maven registry, run `./mvnw install -DskipTests` from this repo -->
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-junit</artifactId>
    <version>1.0-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```

Drop a test in `src/test/java` — `@ValidateOas` is meta-annotated with `@Test`, auto-discovers **`openapi.yml`** (falling back to **`openapi.yaml`**) from the classpath or project root, and runs the **51-rule `ApiConvention.INDITEX` default profile**:

```java
import static org.assertj.core.api.Assertions.assertThat;

import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.standards.ValidationScore.Grade;

class ApiContractTest {

    // Recommended release gate: zero MUST errors, at least Grade A, injects ValidationScore
    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void releaseGateMeetsGradeA(ValidationScore score) {
        assertThat(score.errors()).isZero();
    }

    // Greenfield strict mode: zero MUST and zero SHOULD violations (100.0 / Grade A+)
    @ValidateOas
    void greenfieldContractMeetsAPlus() {}
}
```

Need a custom location? Pass it directly: `@ValidateOas("/petstore-api.yaml")`, `@ValidateOas("classpath:/api.yaml")`, or `@ValidateOas("file:specs/api.yaml")`.

---

## Adopting on an Existing (Brownfield) API

Don't block your sprint with 50 legacy violations on Day 1. Ratchet quality incrementally at your team's pace (full walkthrough, caveats, and snippets in the **[User Guide](docs/GUIDE.md)**):

| Stage | Goal | Snippet | Behavior |
|---|---|---|---|
| **1. Observe** | Measure baseline without breaking builds | `OasShiftLeft.fromDefault().withConvention(INDITEX).score()` | Computes local `0–100` score & `A+`–`D` grade (or JSON via `ViolationFormatter.formatJson(score)`) without throwing. |
| **2. Ratchet & Diff** | Stop regressions & breaking removals | `@ValidateOas(minGrade = Grade.C)` + `.detectBreakingChangesAgainstResource(...)` | Locks your current grade floor and blocks removed paths, operations, schemas, or properties. |
| **3. Block `MUST` + Waive** | Eliminate critical flaws, codify legacy debt | `@ValidateOas(mustOnly = true, minGrade = Grade.B, except = ..., justification = ...)` | Zero `MUST` errors allowed; documented waivers reviewed in PRs. |
| **4. Release / Greenfield** | Enforce release bar | `@ValidateOas(mustOnly = true, minGrade = Grade.A)` or `@ValidateOas` | Grade `A` release gate (zero `MUST` errors) or strict `100.0` (`A+`). |

---

## Pragmatic by Design: Flat DSL, Auditable Waivers & Breaking Diffs

When a rule flags a legitimate domain exception—like `/v1/inventory` or `/v1/health`—document a surgical, PR-reviewed waiver right next to your test instead of disabling the linter:

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.fromResource("/openapi-v2.yaml")
        .collectionsMustUsePluralNouns()
            .except("/v1/inventory")
            .withJustification("Uncountable domain noun")
        .pathSegmentsMustUseKebabCase()
        .pathsMustIncludeVersion()
        .allEndpointsRequireAuthByDefault()
            .except("/v1/health", "/v1/metrics")
            .withJustification("Public observability endpoints")
        .detectBreakingChangesAgainstResource("/openapi-v1.yaml")
        .validate();
```

When validation fails, `OAS<<` throws `OasValidationException` (an `AssertionError` exposing `getScore()` and `getViolations()`) with deterministic, severity-sorted output (`MUST` before `SHOULD`):

```text
OAS<< Validation Violations — classpath:/openapi-v2.yaml
Score: 95.00 / 100 (Grade A) | 0 MUST errors, 1 SHOULD warnings

Rule: [SHOULD] stringsHaveMaxLength
Description: String properties and parameters SHOULD define maxLength

└─ Location: components.schemas.Customer.properties.email
   Actual: String property missing maxLength
   Expected: maxLength defined on string property
   Suggestion: Add maxLength to string property 'email' to mitigate resource exhaustion
```

---

## Why `OAS<<`? (Local Companion to CI API Scoring)

`OAS<<` complements your central CI **[Inditex API Scoring](https://inditextech.github.io/api-scoring-doc/)** pipeline—bringing an in-process, Inditex-aligned early-warning scorecard into `./mvnw test`:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/shift-left-loop-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/shift-left-loop-light.svg">
  <img alt="Comparison between central CI-only OpenAPI validation loop and OAS<< local JUnit inner loop" src="docs/assets/shift-left-loop-light.svg" width="920">
</picture>

| Dimension | Central CI / Spectral Linter | **`OAS<<` (`oas-shift-left`)** |
|---|---|---|
| **When you find out** | After `git push` / PR creation | Locally in your IDE & `./mvnw test` |
| **Feedback loop** | CI queue + remote scoring service | **In-process** inside JUnit |
| **Toolchain required** | Node.js, Spectral CLI, or CI YAML | **Pure Java** (`<scope>test</scope>` dependency only) |
| **Scoring (`A+` to `D`)** | Remote certification server | Local early-warning score via `.score()` *(proxy, not a 1:1 guarantee of remote CI)* |
| **Waivers & custom rules** | Scattered YAML ignore files | Type-safe `.except(...).withJustification(...)` & `.checkCustom(...)` in Java |

---

## Modules

| Module | Description |
|---|---|
| `oas-shift-left-junit` | Declarative JUnit 6 extension (`@ValidateOas`, `mustOnly`, `minGrade`, `ValidationScore` / `OpenAPI` injection). |
| `oas-shift-left-core` | Fluent DSL (`OasShiftLeft` / `StandardsBuilder`), `ApiConvention`, `ValidationScore`, JSON export, and 81 rules. |
| `oas-shift-left-examples` | Runnable `A+` (`petstore-api.yaml`, `openapi.yml`, `ecommerce-api-complete.yaml`) and `D` (`ecommerce-api-violations.yaml`) specs — run via `./mvnw test -pl oas-shift-left-examples`. |

---

## Documentation

- **[User Guide & API Reference](docs/GUIDE.md)** — 4-stage brownfield adoption ladder, `@ValidateOas` mode matrix & attributes, Core Fluent DSL reference (waivers, breaking diffs, custom rules, JSON export, `$ref` handling), and FAQ.
- **[OpenAPI Standards Manifesto & Rule Reference](docs/RULES.md)** — Authoritative catalog of all 81 rules (`INDITEX` / `MANIFESTO` / category flag profiles, Static vs. Heuristic), governance policy, and exact `ValidationScore` formula.
- **[Contributing Guide](CONTRIBUTING.md)** — Reporting false positives, 5-step TDD rule workflow, codebase/engine map, build standards, and high-impact ways to help.

---

## License

Released into the public domain under the [Unlicense](UNLICENSE).
