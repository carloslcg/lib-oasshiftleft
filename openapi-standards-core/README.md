# OpenAPI Standards Core

Core validation engine, Swagger Parser integration, and fluent DSL (`OpenApiStandards` / `StandardsBuilder`) implementing **59 OpenAPI 3.x validation rules**.

## Maven Dependency

Versions are managed by the parent POM (`org.acme:openapi-standards-parent`):

```xml
<dependency>
    <groupId>org.acme</groupId>
    <artifactId>openapi-standards-core</artifactId>
</dependency>
```

## Entry Points (`OpenApiStandards`)

- `OpenApiStandards.from(String specPath)` — Load YAML/JSON from the filesystem.
- `OpenApiStandards.fromResource(String resourcePath)` — Load from the classpath (e.g., `"/petstore-api.yaml"`).
- `OpenApiStandards.fromUrl(String url)` — Load from an HTTP/HTTPS URL.
- `OpenApiStandards.from(OpenAPI spec)` — Validate an already-parsed Swagger `OpenAPI` instance.

## Usage Examples

### Fluent Validation with Justified Exceptions

```java
import org.acme.openapi.standards.OpenApiStandards;

OpenApiStandards.fromResource("/api.yaml")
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
var builder = OpenApiStandards.from("src/main/resources/api.yaml")
    .checkHttpMethods()
        .getMustBeSafeAndIdempotent()
        .postCreationReturns201WithLocation();

boolean valid = builder.isValid();
List<Violation> violations = builder.getViolations();
```

### Breaking-Change Detection Between Versions

```java
OpenAPI previousSpec = OpenApiParser.parse("v1/api.yaml");

OpenApiStandards.from("v2/api.yaml")
    .detectBreakingChanges()
    .validate(previousSpec);
```

### Custom Rules

```java
OpenApiStandards.from("api.yaml")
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
- [JUnit Extension](../openapi-standards-junit5/README.md)
- [Examples](../openapi-standards-examples/README.md)
