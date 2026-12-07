# Architecture & As-Built Design

**Version**: 1.0-SNAPSHOT
**Java**: 25 (`--enable-preview`)
**Build**: Maven (parent [`pom.xml`](../pom.xml) is the single source of truth for all dependency/plugin versions)

---

## 🎯 Core Philosophy

- **Design-First**: The OpenAPI specification is the contract, validated against the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md).
- **Test-Driven Governance**: API design standards are enforced automatically in JUnit test suites.
- **Modern Java 25**: Immutable `record` types (`Violation`), modern switch expressions, and `var` where types are obvious.
- **Bare Minimum Maven**: Zero dependency versions or duplicated plugin blocks in child POMs; Spotless (Google Java Format, AOSP) and JaCoCo (80% instruction / 60% branch) are enforced globally from the root POM.

---

## 📦 Module Architecture

```text
api-sdks/
├── openapi-standards-core/      # Fluent DSL (OpenApiStandards), ApiConvention, ValidationScore, 81 rules
├── openapi-standards-junit5/    # @OpenApiSpec, @ValidateStandards, OpenApiStandardsExtension
└── openapi-standards-examples/  # Reference compliant & non-compliant specs and JUnit suites
```

---

## 🏛️ As-Built Design

### 1. Core Validation Engine (`openapi-standards-core`)
- **Parser (`org.acme.openapi.parser`)**: `OpenApiParser` wraps Swagger Parser v3 (`swagger-parser-v3`) with full `$ref` resolution, exposed through `OpenApiStandards.from(...)`, `fromResource(...)`, `fromUrl(...)`, and `from(OpenAPI)`.
- **Fluent DSL (`org.acme.openapi.standards`)**: `StandardsBuilder` exposes **81 validation rules** (80 single-spec rules returning `ExceptionalRule` for `.except("/path/*").withJustification(...)`, plus `detectBreakingChanges()` for cross-version checks via `validate(oldSpec)`), built-in convention profiles (`ApiConvention.INDITEX` default, `MANIFESTO`, `NONE`), Inditex-style grading (`score()` → `ValidationScore` `A+`–`D`), and `checkCustom(...)`. See [`docs/RULES.md`](RULES.md).
- **Execution & Reporting (`org.acme.openapi.engine`, `org.acme.openapi.violations`)**: `RuleExecutor` evaluates registered rules against `ValidationContext`, filters justified path exceptions, and formats grouped reports via `ViolationFormatter` and `OpenApiValidationException`.

### 2. JUnit Extension (`openapi-standards-junit5`)
- `@OpenApiSpec` registers `OpenApiStandardsExtension` and resolves classpath resources, file paths, or URLs.
- `@ValidateStandards` enables validation by category (`structural`, `operational`, `security`, `documentation`, or `all`) with `except` wildcard patterns and `justification` metadata.

---

## 🛠️ Quality Gates & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage check (80% instruction / 60% branch)
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply
```
