# OAS<< Core (`oas-shift-left-core`)

Core validation engine, Swagger Parser integration, and fluent DSL (`OasShiftLeft` / `StandardsBuilder`) implementing **81 OpenAPI 3.x validation rules**.

## Maven Dependency

Versions are managed by the parent POM (`inditex.oasleft:oas-shift-left-parent`):

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-core</artifactId>
</dependency>
```

## Entry Points (`OasShiftLeft`)

- `OasShiftLeft.fromDefault()` — Auto-discover `openapi.yml` (falling back to `openapi.yaml`) from the classpath or current directory.
- `OasShiftLeft.from(String specPath)` — Load YAML/JSON from the filesystem.
- `OasShiftLeft.fromResource(String resourcePath)` — Load from the classpath (e.g., `"/petstore-api.yaml"`), resolving relative external `$ref`s.
- `OasShiftLeft.fromUrl(String url)` — Load from an HTTP/HTTPS URL.
- `OasShiftLeft.from(OpenAPI spec)` — Validate an already-parsed Swagger `OpenAPI` instance.

## Usage Examples

### Fluent Validation with Justified Exceptions

All 80 single-spec rules return `StandardsBuilder` directly, so rules chain cleanly without repeating `.checkX()` grouping markers (optional `.checkX()` markers remain available for readability). Call `.except(...)` right after a rule for a rule-scoped waiver, or `.exceptAll(...)` for a global waiver:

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

### Non-Throwing Inspection & Local Scoring

```java
var builder = OasShiftLeft.from("src/main/resources/api.yaml")
    .withConvention(ApiConvention.INDITEX);

ValidationScore score = builder.score();
String jsonReport = ViolationFormatter.formatJson(score);
boolean valid = builder.isValid();
```

### Breaking-Change Detection Between Versions

```java
OasShiftLeft.from("v2/api.yaml")
    .detectBreakingChangesAgainst("v1/api.yaml")
    .validate();
```

*(Also supports `detectBreakingChangesAgainstResource("/v1/api.yaml")`, `detectBreakingChangesAgainst(OpenAPI)`, or `detectBreakingChanges().validate(previousSpec)`.)*

### Custom Rules

```java
OasShiftLeft.from("api.yaml")
    .checkCustom("acmeTitlePrefix", spec -> {
        var title = spec.getInfo().getTitle();
        if (!title.startsWith("Acme")) {
            return List.of(new Violation(
                "acmeTitlePrefix",
                "API title must start with 'Acme'",
                "info.title",
                title,
                "Acme " + title,
                "Prefix info.title with 'Acme'"
            ));
        }
        return List.of();
    })
    .validate();
```

## Related Documentation

- [Complete Rule Reference (81 Rules)](../docs/RULES.md)
- [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md)
- [JUnit Extension](../oas-shift-left-junit/README.md)
- [Examples](../oas-shift-left-examples/README.md)
