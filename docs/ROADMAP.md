# Project Roadmap

Consolidated view of completed foundations and active priorities for the OpenAPI Standards Validation Framework.

---

## ✅ Completed Milestones

| Milestone | Scope | Summary |
|-----------|-------|---------|
| **Validation Core** | `oas-shift-left-core` | 81 validation rules across structural, OWASP schema bounds, operational, security/OAuth2, documentation, and advanced REST patterns, plus `ApiConvention.INDITEX` default profile and `ValidationScore` (`A+`–`D`). |
| **JUnit Extension** | `oas-shift-left-junit` | Single-annotation `@ValidateOas` (meta-annotated with `@Test`) with `ApiConvention.INDITEX` default, category selection, and wildcard path exceptions. |
| **Reference Examples** | `oas-shift-left-examples` | Compliant and anti-pattern E-Commerce & Petstore specs with runnable test suites. |
| **Bare Minimum Maven POMs** | All 3 modules + root `pom.xml` | Centralized all dependency/plugin versions and executions in root `pom.xml`; zero child POM boilerplate. |
| **JaCoCo Coverage Gates** | Root `pom.xml` | Global `prepare-agent`, `report`, and `check` enforcing **95% instruction** and **80% branch** coverage on `./mvnw verify`. |
| **`var` Adoption (Main)** | Core & JUnit | Adopted local variable type inference across main production sources where types are obvious from context. |
| **DX Architecture Upgrades (Phases 1–3)** | Core, JUnit, Examples & Docs | Eliminated silent green tests, fixed TCCL/relative `$ref` parsing & `Grade` ordering, added `@ValidateOas` `mustOnly`/`minGrade` gates and `ParameterResolver` (`ValidationScore`, `OpenAPI`), deterministic severity-sorted `ViolationFormatter`, flat `StandardsBuilder` chaining (removing `ExceptionalRule`), `pathsMustIncludeVersion()`, and `OasValidationException.getScore()`. |
| **InnerSource Documentation & Adoption** | Root, Modules & `docs/` | Fixed factual accuracy across all docs, added canonical `ValidationScore` formula and `Profiles` matrix (`INDITEX` 51 / `MANIFESTO` 30 / category flags) in `docs/RULES.md`, created `docs/ADOPTION-GUIDE.md` (5-min start, 4-stage Brownfield Adoption Ladder, recipes, FAQ) and root `CONTRIBUTING.md`. |

---

## 🚧 Active Priorities

### 1. InnerSource Launch Readiness
- **BOM & Stable `1.0.0` Release**: Publish an `oas-shift-left-bom` and configure `<distributionManagement>` for internal Maven registry publishing so teams don't need `./mvnw install` or `1.0-SNAPSHOT`.
- **Profile-Count Drift Guard**: Extend `ManifestoDocumentComplianceTest` to assert that `docs/RULES.md` profile counts stay in sync with `useInditexConvention()` (51) and `useManifestoConvention()` (30).
- **Platform Compatibility Evaluation**: Evaluate whether `Java 21 LTS` / `JUnit 5` support is needed alongside `Java 25` / `JUnit 6.1.3` for broader internal adoption.

### 2. Codebase Polish
- **Clean Code Pass**: Continue auditing validation rules to remove "what" comments in favor of descriptive helper methods and constants; keep only "why" rationale.
- **`var` Adoption (Tests — Optional)**: Extend `var` cleanup to `*Test.java` suites where it reduces boilerplate without hurting readability.

### 3. Validation Framework Enhancements
- **OpenAPI 3.1 Deepening**: Expand coverage for OpenAPI 3.1 JSON Schema features (e.g., `jsonSchemaDialect`, nullable type arrays).
- **Custom Rule Ergonomics**: Add reusable helper utilities for writing organization-specific `ValidationRule` implementations.
- **Reporting Enhancements**: Explore structured violation export formats (e.g., SARIF for GitHub Code Scanning).
