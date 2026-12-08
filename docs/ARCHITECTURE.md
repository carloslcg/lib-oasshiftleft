# OAS<< Architecture & As-Built Design

**Version**: 1.0-SNAPSHOT
**Java**: 25 · **JUnit**: 6.1.3
**Build**: Maven 3.9+ (parent [`pom.xml`](../pom.xml) is the single source of truth for all dependency/plugin versions)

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
- **Parser (`inditex.oasleft.parser`)**: `OasParser` wraps Swagger Parser v3 (`swagger-parser-v3`) with full `$ref` resolution via TCCL and `URL.toExternalForm()` (supporting relative external `$ref`s), exposed through `OasShiftLeft.fromDefault()` (`openapi.yml` → `openapi.yaml`), `from(...)`, `fromResource(...)`, `fromUrl(...)`, and `from(OpenAPI)`.
- **Fluent DSL (`inditex.oasleft.standards`)**: `StandardsBuilder` exposes **81 validation rules** with direct flat chaining (80 single-spec rules returning `StandardsBuilder`, rule-scoped `.except("/path/*").withJustification(...)`, order-independent global `.exceptAll(...)`, `pathsMustIncludeVersion()` alias for `checkVersioning()`, plus `detectBreakingChangesAgainst(...)` / `detectBreakingChanges()` for cross-version checks), built-in convention profiles (`ApiConvention.INDITEX` default, `MANIFESTO`, `NONE`), single-pass Inditex-style grading (`score()` → `ValidationScore` ordered `D < C < B < A < A_PLUS`), `getSpec()`, fail-fast zero-rule guards, and `checkCustom(...)`. See [`docs/RULES.md`](RULES.md).
- **Execution & Reporting (`inditex.oasleft.engine`, `inditex.oasleft.violations`)**: `RuleExecutor` evaluates registered rules against `ValidationContext`, tags each `Violation` with its `RequirementLevel`, filters justified path exceptions, and formats deterministic, severity-sorted reports (with spec source, `ValidationScore`, and full JSON escaping) via `ViolationFormatter` and `OasValidationException` (extends `AssertionError` and exposes `getScore()`).

### 2. JUnit Extension (`oas-shift-left-junit`)
- `@ValidateOas` is meta-annotated with `@Test` and `@ExtendWith(OasShiftLeftExtension.class)`, supporting classpath resources (`/` or `classpath:`), filesystem paths (`file:`, relative, or absolute), and URLs. It validates against `ApiConvention.INDITEX` by default (or selective categories `structural`, `operational`, `security`, `documentation`, `advanced`, `all = true` -> full Inditex suite), merges class-level defaults (`value`, `resolveReferences`, `except`, `justification`) into method overrides, enforces `mustOnly` / `minGrade` gates, and implements `ParameterResolver` to inject `ValidationScore` and `OpenAPI` into test methods.

---

## 🛠️ Quality Gates & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage check (95% instruction / 80% branch)
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply
```

For onboarding walkthroughs and FAQ, see [`docs/ADOPTION-GUIDE.md`](ADOPTION-GUIDE.md). For contribution and rule-authoring guidelines, see [`CONTRIBUTING.md`](../CONTRIBUTING.md).
