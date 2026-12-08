# OAS<< Architecture & As-Built Design

**Version**: 1.0-SNAPSHOT
**Java**: 25
**Build**: Maven (parent [`pom.xml`](../pom.xml) is the single source of truth for all dependency/plugin versions)

---

## 🎯 Core Philosophy

- **Design-First**: The OpenAPI specification is the contract, validated against the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md).
- **Test-Driven Governance**: API design standards are enforced automatically in JUnit test suites.
- **Modern Java 25**: Immutable `record` types (`Violation`), modern switch expressions, and `var` where types are obvious.
- **Bare Minimum Maven**: Zero dependency versions or duplicated plugin blocks in child POMs; Spotless (Google Java Format, AOSP) and JaCoCo (95% instruction / 80% branch) are enforced globally from the root POM.

---

## 📦 Module Architecture

```text
api-sdks/
├── oas-shift-left-core/      # Fluent DSL (OasShiftLeft), ApiConvention, ValidationScore, 81 rules
├── oas-shift-left-junit/    # @ValidateOas, OasShiftLeftExtension
└── oas-shift-left-examples/  # Reference compliant & non-compliant specs and JUnit suites
```

---

## 🏛️ As-Built Design

### 1. Core Validation Engine (`oas-shift-left-core`)
- **Parser (`inditex.oasleft.parser`)**: `OasParser` wraps Swagger Parser v3 (`swagger-parser-v3`) with full `$ref` resolution, exposed through `OasShiftLeft.fromDefault()` (`openapi.yml` → `openapi.yaml`), `from(...)`, `fromResource(...)`, `fromUrl(...)`, and `from(OpenAPI)`.
- **Fluent DSL (`inditex.oasleft.standards`)**: `StandardsBuilder` exposes **81 validation rules** (80 single-spec rules returning `ExceptionalRule` for `.except("/path/*").withJustification(...)`, plus `detectBreakingChanges()` for cross-version checks via `validate(oldSpec)`), built-in convention profiles (`ApiConvention.INDITEX` default, `MANIFESTO`, `NONE`), Inditex-style grading (`score()` → `ValidationScore` `A+`–`D`), and `checkCustom(...)`. See [`docs/RULES.md`](RULES.md).
- **Execution & Reporting (`inditex.oasleft.engine`, `inditex.oasleft.violations`)**: `RuleExecutor` evaluates registered rules against `ValidationContext`, filters justified path exceptions, and formats grouped reports via `ViolationFormatter` and `OasValidationException`.

### 2. JUnit Extension (`oas-shift-left-junit`)
- `@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, resolving classpath resources, file paths, or URLs and validating against `ApiConvention.INDITEX` by default (or selective categories `structural`, `operational`, `security`, `documentation`, `advanced`, `all`) with `except` wildcard patterns and `justification` metadata.

---

## 🛠️ Quality Gates & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage check (95% instruction / 80% branch)
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply
```
