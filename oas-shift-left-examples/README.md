# OAS<< Examples (`oas-shift-left-examples`)

Runnable examples demonstrating OpenAPI 3.x standards validation using both the fluent Java API (`oas-shift-left-core`) and declarative JUnit annotations (`oas-shift-left-junit`).

## Sample Specifications (`src/test/resources/`)

| File | Purpose |
|------|---------|
| `openapi.yml` | Default auto-discovered Petstore spec used by zero-argument `@ValidateOas` in `JUnitExtensionExampleTest`. |
| `ecommerce-api-complete.yaml` | Production-style e-commerce API conforming to manifesto standards (RESTful paths, OAuth2/API key auth, pagination, caching, rate limits, webhooks, callbacks). |
| `ecommerce-api-violations.yaml` | Anti-pattern spec intentionally violating naming, security, pagination, caching, webhook, and documentation rules. |
| `petstore-api.yaml` | Classic Petstore spec adapted to `ApiConvention.INDITEX` (`100.0` / `Grade A+`). |

## Sample Test Suites (`src/test/java/examples/`)

- `JUnitExtensionExampleTest` — Declarative `@ValidateOas` usage: zero-argument auto-discovery, class-level shared specs, selective categories, waivers, `mustOnly`, `minGrade`, and `ValidationScore` / `OpenAPI` parameter injection.
- `PetstoreApiStandardsTest` — Flat fluent DSL validation, waivers, custom rules, and local Inditex scoring against `petstore-api.yaml`.
- `EcommerceApiExampleTest` — Validates `ecommerce-api-complete.yaml` and inspects violations, score, and JSON output on `ecommerce-api-violations.yaml`.

## Running the Examples

```bash
# Run all example tests
./mvnw test -pl oas-shift-left-examples

# Run a specific suite
./mvnw test -pl oas-shift-left-examples -Dtest=JUnitExtensionExampleTest
./mvnw test -pl oas-shift-left-examples -Dtest=PetstoreApiStandardsTest
./mvnw test -pl oas-shift-left-examples -Dtest=EcommerceApiExampleTest
```

## Quick Example

```java
import inditex.oasleft.standards.OasShiftLeft;
import org.junit.jupiter.api.Test;

class EcommerceStandardsExampleTest {

    @Test
    void apiConformsToSelectedStandards() {
        OasShiftLeft.fromResource("/ecommerce-api-complete.yaml")
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
                .pathsMustIncludeVersion()
                .allEndpointsRequireAuthByDefault()
                .collectionsSupportPagination()
                .webhookSecurityValidation()
                .validate();
    }
}
```

## Related Documentation

- [Project Overview](../README.md)
- [Adoption Guide & FAQ](../docs/ADOPTION-GUIDE.md)
- [Complete Rule Reference (81 Rules)](../docs/RULES.md)
- [OAS<< Core](../oas-shift-left-core/README.md)
- [OAS<< JUnit Extension](../oas-shift-left-junit/README.md)
