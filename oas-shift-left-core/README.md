# OAS<< Core (`oas-shift-left-core`)

Core validation engine, Swagger Parser integration, local scoring (`ValidationScore`), and fluent DSL (`OasShiftLeft` / `StandardsBuilder`) implementing **81 OpenAPI 3.x validation rules**.

## Prerequisites & Maven Dependency

- **Java 25** · **Maven 3.9+**
- Current artifact version: `1.0-SNAPSHOT` (run `./mvnw install` from the repository root, or point to your internal Maven registry once published).
- If you want `@ValidateOas` in JUnit, depend on [`oas-shift-left-junit`](../oas-shift-left-junit/README.md) instead (it includes `oas-shift-left-core` transitively).

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-core</artifactId>
    <version>1.0-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```

## Entry Points (`OasShiftLeft`)

- `OasShiftLeft.fromDefault()` — Auto-discover `classpath:/openapi.yml` → `classpath:/openapi.yaml` → `./openapi.yml` → `./openapi.yaml`.
- `OasShiftLeft.from(String specPath)` — Load YAML/JSON from the filesystem.
- `OasShiftLeft.fromResource(String resourcePath)` — Load from the classpath via TCCL + `URL.toExternalForm()`, supporting relative external `$ref`s.
- `OasShiftLeft.fromUrl(String url)` — Load from an HTTP/HTTPS URL.
- `OasShiftLeft.from(OpenAPI spec)` — Validate an already-parsed Swagger `OpenAPI` object (useful for code-first or dynamically generated specs).

> **Parser Strictness (`OasParser`)**: Any Swagger Parser error or warning in `SwaggerParseResult.getMessages()` causes `OasParseException`, even if Swagger Parser partially constructed an `OpenAPI` model. Fix schema syntax warnings in the spec before validating.

## Usage Examples

### 1. Fluent Validation with Rule-Scoped & Global Waivers

All 80 single-spec rule methods return `StandardsBuilder` directly for flat chaining (optional `.checkX()` category markers remain supported).

- **Rule-scoped waiver**: Call `.except(...)` / `.withJustification(...)` immediately after a single rule method.
- **Global waiver**: Call `.exceptAll(...)` (order-independent across all rules), or call `.except(...)` right after `withConvention(...)` / `useInditexConvention()` / `useManifestoConvention()` / `detectBreakingChanges()` (which reset the active rule pointer).
- **Pattern matching (`ValidationContext`)**:
  - `"/*"` matches every violation location.
  - Patterns starting with `"/"` (e.g., `"/v1/legacy/*"`) match `paths.<pattern>` and any nested location under it, with `*` expanded to `.*` and literal characters quoted.
  - Other patterns (e.g., `"components.schemas.Legacy*"`) are compiled as Java regexes with `*` replaced by `.*`.

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.fromResource("/api.yaml")
        .collectionsMustUsePluralNouns()
        .pathSegmentsMustUseKebabCase()
        .pathsMustIncludeVersion()
        .maximumDepth(3)
            .except("/v1/legacy/*")
            .withJustification("Legacy route scheduled for removal in v2")
        .allEndpointsRequireAuthByDefault()
        .productionServersMustUseHttps()
        .validate();
```

### 2. Local Scoring & JSON Export (Single-Pass)

`score()` executes all registered rules once and returns a `ValidationScore` (`0.00–100.00`, `Grade` ordered `D < C < B < A < A_PLUS`). Avoid calling both `score()` and `isValid()` on the same builder—inspect `score.violations().isEmpty()` instead to avoid running rules twice:

```java
import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.violations.ViolationFormatter;

var builder =
        OasShiftLeft.from("src/main/resources/api.yaml")
                .withConvention(ApiConvention.INDITEX);

ValidationScore score = builder.score();
boolean valid = score.violations().isEmpty();
String jsonReport = ViolationFormatter.formatJson(score);
```

### 3. Breaking-Change Detection Between Versions

`BreakingChangeRule` (`STR-007`) statically detects **four breaking removal cases**: removed paths, removed HTTP operations on existing paths, removed `components/schemas` entries, and removed schema properties.

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.from("v2/api.yaml")
        .detectBreakingChangesAgainst("v1/api.yaml")
        .validate();
```

Also supports `detectBreakingChangesAgainstResource("/v1/api.yaml")`, `detectBreakingChangesAgainst(OpenAPI)`, or `detectBreakingChanges().validate(previousSpec)`.

> **Note**: Compatibility checks are not included in `score()`, and `OasValidationException.getScore()` returns `null` when `validate()` runs with a baseline spec (`validate(oldSpec)`).

### 4. Custom Organization Rules

```java
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.Violation;
import java.util.List;

OasShiftLeft.from("api.yaml")
        .checkCustom(
                "acmeTitlePrefix",
                spec -> {
                    var title = spec.getInfo() != null ? spec.getInfo().getTitle() : "";
                    if (!title.startsWith("Acme")) {
                        return List.of(
                                new Violation(
                                        "acmeTitlePrefix",
                                        "API title must start with 'Acme'",
                                        "info.title",
                                        title,
                                        "Acme " + title,
                                        "Prefix info.title with 'Acme'"));
                    }
                    return List.of();
                })
        .validate();
```

> **Note**: Rules registered via `checkCustom(...)` always execute at `RequirementLevel.MUST` (`RuleExecutor` tags all emitted violations with the rule's level).

### 5. Exception Contract (`OasValidationException`)

`OasValidationException` extends `AssertionError` so JUnit reports contract failures cleanly as assertion failures rather than runtime errors. Catching it exposes:
- `getViolations()` — immutable list of non-excepted `Violation`s
- `getViolationCount()` — count of violations
- `getScore()` — computed `ValidationScore` (or `null` for compatibility-only / manual constructors)

## Related Documentation

- [Adoption Guide & FAQ](../docs/ADOPTION-GUIDE.md)
- [Complete Rule Reference (81 Rules & Scoring Formula)](../docs/RULES.md)
- [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md)
- [JUnit Extension](../oas-shift-left-junit/README.md)
- [Examples](../oas-shift-left-examples/README.md)
