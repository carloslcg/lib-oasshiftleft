# `OAS<<` — Shift-Left OpenAPI Governance & Scoring for Java

[![Java Version](https://img.shields.io/badge/Java-25-blue.svg)](https://openjdk.java.net/)
[![Convention](https://img.shields.io/badge/Convention-Inditex%20%7C%20Manifesto-0A66C2.svg)](OPENAPI-STANDARDS-MANIFESTO.md)
[![Rules](https://img.shields.io/badge/Rules-81%20Built--In-success.svg)](docs/RULES.md)
[![Coverage](https://img.shields.io/badge/Coverage-%3E95%25%20Instruction%20%7C%20%3E80%25%20Branch-brightgreen.svg)](pom.xml)
[![License: Unlicense](https://img.shields.io/badge/License-Unlicense-blue.svg)](UNLICENSE)

> **Stop discovering API design violations after you open a Pull Request.**
> Catch naming, OWASP security, pagination, and breaking-change flaws in **milliseconds inside JUnit**—before `git push`.

---

## ⚡ Why `OAS<<`? (The Cost of Waiting for CI)

Picture the typical API workflow:
1. You design or update `openapi.yaml`.
2. You implement the endpoints, write tests, commit, push, and open a Pull Request.
3. **Ten minutes later**, the central **API Scoring / CI pipeline fails your PR**—flagging a `C` grade for missing `maxLength` bounds, a non-kebab-case path segment, or an undocumented `429 Retry-After` header.
4. Now you have to context-switch back, rename paths or DTO properties, refactor code that already works, and re-push.

### Shift Governance Left (`<<`) into Your Build

Fixing an OpenAPI contract flaw **during `./mvnw test` takes 10 seconds**. Fixing it **after implementation and PR review takes hours**.

| Stage | Traditional CI / External Linter | **`OAS<<` (`oas-shift-left`)** |
|---|---|---|
| **When you find out** | ❌ After `git push` / PR creation | ✅ Locally in your IDE & `./mvnw test` |
| **Feedback loop** | 🐢 Minutes (CI queue + remote scoring service) | ⚡ **In-process** inside JUnit |
| **Toolchain required** | 📦 Node.js, Spectral CLI, or remote scoring API | ☕ **Pure Java** (zero Maven plugins, zero Node.js) |
| **API Scoring (`A+` to `D`)** | 🔒 Locked in CI / certification server | 🏆 Local early-warning score via `.score()` |
| **Exceptions & Waivers** | 📄 Scattered YAML ignore files | 🔍 Type-safe `.except(...).withJustification(...)` in code |

---

## 🏆 Built-In Inditex API Scoring & Manifesto Conventions

`OAS<<` brings the rules and grading model of the **[Inditex API Scoring Suite](https://inditextech.github.io/api-scoring-doc/)** and the **[OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md)** directly into your Java test suite:

- **81 Battle-Tested Rules** across **Structural**, **Operational**, **OWASP API Security**, **Documentation**, and **Advanced REST** (HATEOAS, Idempotency, Webhooks, Callbacks, Bulk Operations, and Cross-Version Breaking Removals).
- **Default `ApiConvention.INDITEX` Profile (51 core rules)**: Activates Inditex REST naming (`kebab-case` paths, `camelCase` parameters/properties, no `DTO` suffixes, SemVer), OWASP input bounding (`maxLength`, `minimum`/`maximum`, `maxItems`, `additionalProperties: false`, no empty schemas), OAuth2/IANA auth hardening, and parameter/property examples. Specialized rules (HATEOAS, Webhooks, Caching, Deprecation, Breaking Changes) are opt-in.
- **In-Process `0–100` Early-Warning Score & `A+`–`D` Grade (`ValidationScore`)**: Catch contract, naming, and OWASP issues locally before your PR hits CI API Scoring.

---

## 🚀 Quick Start (3 Ways to Shift Left)

### 1. Zero-Config JUnit Check (`oas-shift-left-junit`)

`@ValidateOas` is meta-annotated with `@Test`, auto-discovers **`openapi.yml`** (falling back to **`openapi.yaml`**) from your classpath or project root, and enforces **`ApiConvention.INDITEX` by default**:

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.standards.ValidationScore.Grade;

class ApiContractTest {

    @ValidateOas
    void contractMeetsInditexStandardsBeforeCommit() {
        // Zero arguments. Zero @Test boilerplate. Fails fast in IDE & ./mvnw test.
    }

    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void releaseGateMeetsGradeA(ValidationScore score) {
        // Enforces zero MUST errors, Grade >= A, and injects ValidationScore / OpenAPI
    }
}
```

Need a custom path? Pass it directly: `@ValidateOas("/petstore-api.yaml")`, `@ValidateOas("classpath:/api.yaml")`, or `@ValidateOas("file:specs/api.yaml")`.

### 2. Local API Scoring & Severity Gates (`A+` to `D`)

Assert your API's exact certification grade or fail only on `MUST` (error) violations while tracking `SHOULD` warnings:

```java
import static org.assertj.core.api.Assertions.assertThat;

import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.ValidationScore.Grade;
import org.junit.jupiter.api.Test;

class ApiScorecardTest {

    @Test
    void apiMaintainsGradeA() {
        var validator = OasShiftLeft.fromResource("/petstore-api.yaml")
                .withConvention(ApiConvention.INDITEX);

        // 1. Fail build on any MUST violation
        validator.validateMustOnly();

        // 2. Assert Inditex 0–100 score and letter grade locally (D < C < B < A < A_PLUS)
        var score = validator.score();
        assertThat(score.grade()).isGreaterThanOrEqualTo(Grade.A);
        assertThat(score.score()).isGreaterThanOrEqualTo(95.0);
    }
}
```

### 3. Fine-Grained Fluent DSL, Auditable Waivers & Breaking-Change Detection

Need surgical control for a legacy endpoint or want to block accidental breaking changes between versions? Chain rules directly without repetitive `.checkX()` boilerplate:

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.fromResource("/openapi-v2.yaml")
    .collectionsMustUsePluralNouns()
    .pathSegmentsMustUseKebabCase()
    .pathsMustIncludeVersion()
    .allEndpointsRequireAuthByDefault()
        .except("/v1/health", "/v1/metrics")
        .withJustification("Public observability endpoints")
    .detectBreakingChangesAgainstResource("/openapi-v1.yaml")
    .validate();
```

When a rule fails, `OAS<<` throws `OasValidationException` (an `AssertionError` exposing `getScore()` and `getViolations()`) with a deterministic, severity-sorted diagnostic report right in your terminal:

```text
❌ OAS<< Validation Violations — classpath:/openapi-v2.yaml
Score: 95.00 / 100 (Grade A) | 0 MUST errors, 1 SHOULD warnings

Rule: [SHOULD] stringsHaveMaxLength
Description: String properties and parameters SHOULD define maxLength

└─ Location: components.schemas.Customer.properties.email
   Actual: String property missing maxLength
   Expected: maxLength defined on string property
   Suggestion: Add maxLength to string property 'email' to mitigate resource exhaustion
```

---

## 📦 Modules

| Module | Description | Documentation |
|---|---|---|
| `oas-shift-left-core` | Fluent validation DSL (`OasShiftLeft` / `StandardsBuilder`), `ApiConvention`, `ValidationScore`, and 81 rules. | [README](oas-shift-left-core/README.md) |
| `oas-shift-left-junit` | Declarative JUnit extension (`@ValidateOas` meta-annotated with `@Test`, using `ApiConvention.INDITEX` default). | [README](oas-shift-left-junit/README.md) |
| `oas-shift-left-examples` | Reference compliant (`A+`) and violating (`D`) OpenAPI 3.0/3.1 specs with runnable JUnit suites. | [README](oas-shift-left-examples/README.md) |

---

## ⚙️ Requirements

- **Java 25**
- **Maven 3.9+** (or the included `./mvnw` wrapper)

All dependency and plugin versions are managed centrally in the root [`pom.xml`](pom.xml).

---

## 📖 Documentation

- **[Architecture & Design](docs/ARCHITECTURE.md)** — Philosophy, module map, validation engine design, and quality gates.
- **[OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md)** — Authoritative specification of all 81 API design rules and scoring formula.
- **[Complete Rule Reference](docs/RULES.md)** — Quick-reference catalog mapping every rule ID to `StandardsBuilder` methods.
- **[Project Roadmap](docs/ROADMAP.md)** — Completed milestones and active priorities.
- **[AI Assistant Guide](AGENTS.md)** — Operational workflow and coding conventions.

---

## 🛠️ Development & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage gates (>95% instruction / >80% branch)
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply
```

---

## 📄 License

This project is released into the public domain under the [Unlicense](UNLICENSE).
