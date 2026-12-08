# OAS<< Examples (`oas-shift-left-examples`)

Runnable examples demonstrating OpenAPI 3.x standards validation using both the fluent Java API (`oas-shift-left-core`) and JUnit annotations (`oas-shift-left-junit`).

## Sample Specifications (`src/test/resources/`)

| File | Purpose |
|------|---------|
| `ecommerce-api-complete.yaml` | Production-style e-commerce API conforming to manifesto standards (RESTful paths, OAuth2/API key auth, pagination, caching, rate limits, webhooks, callbacks). |
| `ecommerce-api-violations.yaml` | Anti-pattern spec intentionally violating naming, security, pagination, caching, webhook, and documentation rules. |
| `petstore-api.yaml` | Classic Petstore spec adapted to manifesto conventions. |

## Sample Test Suites (`src/test/java/examples/`)

- `EcommerceApiExampleTest` — Validates `ecommerce-api-complete.yaml` (passes) and inspects violations in `ecommerce-api-violations.yaml`.
- `PetstoreApiStandardsTest` — Fluent API validation against `petstore-api.yaml`.
- `JUnitExtensionExampleTest` — Declarative `@OasSpec` + `@ValidateStandards` usage.

## Running the Examples

```bash
# Run all example tests
./mvnw test -pl oas-shift-left-examples

# Run a specific suite
./mvnw test -pl oas-shift-left-examples -Dtest=EcommerceApiExampleTest
./mvnw test -pl oas-shift-left-examples -Dtest=PetstoreApiStandardsTest
./mvnw test -pl oas-shift-left-examples -Dtest=JUnitExtensionExampleTest
```

## Quick Example

```java
OasShiftLeft.fromResource("/ecommerce-api-complete.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
        .pathSegmentsMustUseKebabCase()
    .checkVersioning()
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
    .checkPagination()
        .collectionsSupportPagination()
    .checkWebhook()
        .webhookSecurityValidation()
    .validate();
```

## Related Documentation

- [Project Overview](../README.md)
- [Complete Rule Reference (59 Rules)](../docs/RULES.md)
- [OpenAPI Standards Core](../oas-shift-left-core/README.md)
- [JUnit Extension](../oas-shift-left-junit/README.md)
