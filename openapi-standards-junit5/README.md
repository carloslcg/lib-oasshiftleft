# OpenAPI Standards JUnit Extension

Declarative, annotation-driven JUnit extension (`OpenApiStandardsExtension`) for validating OpenAPI specifications automatically in test suites.

## Maven Dependency

```xml
<dependency>
    <groupId>org.acme</groupId>
    <artifactId>openapi-standards-junit5</artifactId>
    <scope>test</scope>
</dependency>
```

## Annotations

- `@OpenApiSpec(value, resolveReferences = true)` — Registers `OpenApiStandardsExtension` and points to a classpath resource (`"/api.yaml"`), file path (`"src/main/resources/api.yaml"`), or URL (`"https://..."`). Usable at class or method level.
- `@ValidateStandards(...)` — Selects which manifesto categories to enforce:
  - `structural = true`
  - `operational = true`
  - `security = true`
  - `documentation = true`
  - `all = true` (enables all four categories)
  - `except = {"/health", "/v1/public/*"}` (wildcard path exceptions)
  - `justification = "..."` (documented rationale for exceptions)

## Usage Examples

### Validate All Categories

```java
import org.acme.openapi.junit5.OpenApiSpec;
import org.acme.openapi.junit5.ValidateStandards;
import org.junit.jupiter.api.Test;

@OpenApiSpec("/ecommerce-api-complete.yaml")
@ValidateStandards(all = true)
class EcommerceApiStandardsTest {

    @Test
    void apiShouldConformToAllStandards() {
        // Executed automatically by OpenApiStandardsExtension
    }
}
```

### Selective Validation with Path Exceptions

```java
@OpenApiSpec("/api.yaml")
@ValidateStandards(
    security = true,
    documentation = true,
    except = {"/health", "/metrics"},
    justification = "Public observability endpoints"
)
class SecurityAndDocsTest {

    @Test
    void securityAndDocumentationAreValid() {
        // Executed automatically
    }
}
```

## Related Documentation

- [OpenAPI Standards Core](../openapi-standards-core/README.md)
- [Complete Rule Reference](../docs/RULES.md)
- [Examples](../openapi-standards-examples/README.md)
- [Design Reference](../docs/design/junit5-extension.md)
