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

- `OasShiftLeft.from(String specPath)` — Load YAML/JSON from the filesystem.
- `OasShiftLeft.fromResource(String resourcePath)` — Load from the classpath (e.g., `"/petstore-api.yaml"`).
- `OasShiftLeft.fromUrl(String url)` — Load from an HTTP/HTTPS URL.
- `OasShiftLeft.from(OpenAPI spec)` — Validate an already-parsed Swagger `OpenAPI` instance.

## Usage Examples

### Fluent Validation with Justified Exceptions

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.fromResource("/api.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
        .pathSegmentsMustUseKebabCase()
    .checkResourceNesting()
        .maximumDepth(3)
        .except("/v1/legacy/*")
        .withJustification("Legacy route scheduled for removal in v2")
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
        .productionServersMustUseHttps()
    .validate();
```

### Non-Throwing Inspection

```java
var builder = OasShiftLeft.from("src/main/resources/api.yaml")
    .checkHttpMethods()
        .getMustBeSafeAndIdempotent()
        .postCreationReturns201WithLocation();

boolean valid = builder.isValid();
List<Violation> violations = builder.getViolations();
```

### Breaking-Change Detection Between Versions

```java
OpenAPI previousSpec = OasParser.parse("v1/api.yaml");

OasShiftLeft.from("v2/api.yaml")
    .detectBreakingChanges()
    .validate(previousSpec);
```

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

- [Complete Rule Reference (59 Rules)](../docs/RULES.md)
- [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md)
- [JUnit Extension](../oas-shift-left-junit/README.md)
- [Examples](../oas-shift-left-examples/README.md)
