# OAS<< JUnit Extension (`oas-shift-left-junit`)

Declarative, annotation-driven JUnit extension (`OasShiftLeftExtension`) for validating OpenAPI specifications automatically in test suites.

## Maven Dependency

```xml
<dependency>
    <groupId>inditex.oasleft</groupId>
    <artifactId>oas-shift-left-junit</artifactId>
    <scope>test</scope>
</dependency>
```

## Annotations

- `@OasSpec(value, resolveReferences = true)` — Registers `OasShiftLeftExtension` and points to a classpath resource (`"/api.yaml"`), file path (`"src/main/resources/api.yaml"`), or URL (`"https://..."`). Usable at class or method level.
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
import inditex.oasleft.junit.OasSpec;
import inditex.oasleft.junit.ValidateStandards;
import org.junit.jupiter.api.Test;

@OasSpec("/ecommerce-api-complete.yaml")
@ValidateStandards(all = true)
class EcommerceApiStandardsTest {

    @Test
    void apiShouldConformToAllStandards() {
        // Executed automatically by OasShiftLeftExtension
    }
}
```

### Selective Validation with Path Exceptions

```java
@OasSpec("/api.yaml")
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

- [OpenAPI Standards Core](../oas-shift-left-core/README.md)
- [Complete Rule Reference](../docs/RULES.md)
- [Examples](../oas-shift-left-examples/README.md)
- [Architecture & Design](../docs/ARCHITECTURE.md)
