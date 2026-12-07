# Architecture & As-Built Design

**Version**: 1.0-SNAPSHOT
**Java**: 25 (`--enable-preview`)
**Build**: Maven (parent [`pom.xml`](../pom.xml) is the single source of truth for all dependency/plugin versions)

---

## 🎯 Core Philosophy

- **Design-First**: The OpenAPI specification is the contract, validated against the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md).
- **Railway-Oriented Programming (ROP)**: Generated SDKs represent domain and HTTP failures as values via the sealed `Result<T>` type rather than throwing exceptions.
- **Modern Java 25**: Immutable `record` DTOs, sealed interfaces, exhaustive `switch` pattern matching, and `var` where types are obvious.
- **Bare Minimum Maven**: Zero dependency versions or duplicated plugin blocks in child POMs; Spotless (Google Java Format, AOSP) and JaCoCo (80% instruction / 60% branch) are enforced globally from the root POM.

---

## 📦 Module Architecture

```text
api-sdks/
├── openapi-standards-core/      # Fluent DSL (OpenApiStandards), RuleExecutor, 59 rules
├── openapi-standards-junit5/    # @OpenApiSpec, @ValidateStandards, OpenApiStandardsExtension
├── openapi-standards-cli/       # Standalone Picocli CLI (Text/JSON/HTML + YAML config)
├── openapi-standards-examples/  # Reference compliant & non-compliant specs and JUnit suites
├── openapi-sdk-generator-core/  # ManifestoJavaGenerator ("manifesto-java") + 9 analyzers + Mustache templates
└── openapi-sdk-runtime-java/    # Result<T> sealed hierarchy, ResultParser, ApiClient, HTTP providers
```

---

## 🏛️ Completed Design Decisions (As-Built)

### 1. Sealed `Result<T>` Runtime (`openapi-sdk-runtime-java`)
Replaces exception-driven control flow with a compile-time-checked sealed interface permitting **8 variants**:

- `Success<T>(T value)` — `2xx` responses
- `ErrorResult` (sealed sub-hierarchy, all exposing `statusCode()`, `title()`, `detail()`, `instance()`, and `toException()` for legacy interop):
  - `ValidationError` (`400`, `422` — includes `List<FieldError>`)
  - `AuthenticationError` (`401`)
  - `AuthorizationError` (`403`)
  - `NotFound` (`404`)
  - `RateLimitExceeded` (`429` — includes `RateLimitInfo`, `retryAfter()`, `calculateWaitTime()`)
  - `ServerError` (`5xx` — optional `retryAfter()` for `503`)
  - `ClientError` (other `4xx`)

**Capabilities**:
- Functional combinators: `map`, `flatMap`, `mapError`, `filter`, `fold`, `recover`, `recoverWith`, `onSuccess`, `onError`, `orElse`, `orElseGet`, `orElseThrow`, `toOptional`, `stream`.
- `ResultParser`: Parses HTTP responses and RFC 7807 / Manifesto §4.1 error bodies directly into `Result<T>`.
- HTTP stack: `ApiClient` backed by `JavaHttpClient` (default), with optional `OkHttpClientProvider` and `ApacheHttpClientProvider`, plus `RetryableHttpClient`, `RetryPolicy`, `RateLimitInterceptor`, `ETagResponse`, and `CreatedResponse`.

### 2. Standards Validation Engine & JUnit Extension (`openapi-standards-core`, `openapi-standards-junit5`)
- **Parser**: `OpenApiParser` wraps Swagger Parser v3 (`2.1.36`) with `$ref` resolution (`from`, `fromResource`, `fromUrl`, `from(OpenAPI)`).
- **Fluent DSL**: `StandardsBuilder` exposes 59 rules (58 single-spec rules returning `ExceptionalRule` for `.except("/path/*").withJustification(...)`, plus `detectBreakingChanges()` for cross-version checks via `validate(oldSpec)`) and `checkCustom(...)`. See [`docs/RULES.md`](RULES.md).
- **Execution & Reporting**: `RuleExecutor` evaluates registered rules against `ValidationContext`, filters justified exceptions, and formats grouped reports via `ViolationFormatter` / `OpenApiValidationException`.
- **JUnit Integration**: `@OpenApiSpec` registers `OpenApiStandardsExtension`; `@ValidateStandards` toggles `structural`, `operational`, `security`, `documentation`, or `all`, with `except` and `justification`.

### 3. Manifesto-Aware SDK Generator (`openapi-sdk-generator-core`)
- **Extension Strategy**: `ManifestoJavaGenerator` extends OpenAPI Generator's `AbstractJavaCodegen` (SPI-registered as `manifesto-java`), so users invoke it through standard `openapi-generator-maven-plugin` rather than maintaining a separate Maven plugin module.
- **Pattern Detection (`ManifestoAnalyzer`)**: Runs 9 detectors (`ErrorSchemaDetector`, `PaginationDetector`, `AuthenticationDetector`, `VersioningDetector`, `UriConventionDetector`, `ResourceNamingDetector`, `RateLimitDetector`, `ETagDetector`, `DocumentationAnalyzer`) and injects detected flags into the Mustache template context.
- **Templates**: Generates Java 25 `record` models (`model.mustache`, `errorRecord.mustache`), `Result<T>` API clients (`api.mustache`), test stubs, and docs.
- **Verification**: Validated via `StructuralComplianceTest`, `OperationalComplianceTest`, `SecurityComplianceTest`, `DocumentationComplianceTest`, `ResultTypeIntegrationTest`, and programmatic compilation checks (`CompilationTestUtil`).

---

## 🛠️ Quality Gates & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage check (80% instruction / 60% branch)
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply

# Run SDK manifesto compliance suites only
./mvnw test -Dtest="*ComplianceTest" -pl openapi-sdk-generator-core
```
