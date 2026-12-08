# OpenAPI Standards Manifesto

**Version**: 2.1.0
**Last Updated**: 2026-12-07
**Status**: Active (Single Source of Truth — Aligned with Inditex API Convention)

> **Implementation Mapping**: All **81 validation rules** defined in this Manifesto (`STR-*`, `OPS-*`, `SEC-*`, `DOC-*`, `ADV-*`) are implemented in `oas-shift-left-core` and cataloged in [`docs/RULES.md`](docs/RULES.md). The default convention profile (`ApiConvention.INDITEX` / `useInditexConvention()`) applies the full Inditex OpenAPI REST, OWASP input-bounding, OAuth2, and documentation ruleset automatically.

---

## Table of Contents

1. [Philosophy, Principles & Governance](#philosophy-principles--governance)
2. [Requirement Levels](#requirement-levels)
3. [Structural & OWASP Schema Standards (`STR-*`)](#structural--owasp-schema-standards-str-)
4. [Operational Standards (`OPS-*`)](#operational-standards-ops-)
5. [Security & Compliance (`SEC-*`)](#security--compliance-sec-)
6. [Documentation Standards (`DOC-*`)](#documentation-standards-doc-)
7. [Advanced REST Patterns (`ADV-*`)](#advanced-rest-patterns-adv-)
8. [Validation Framework, Conventions & Scoring](#validation-framework-conventions--scoring)
9. [Appendix: References](#appendix-references)

---

## Philosophy, Principles & Governance

### Core Values

This manifesto establishes OpenAPI 3.1 design standards that prioritize:

1. **Consistency**: APIs follow predictable patterns across all endpoints.
2. **Testability**: All standards are machine-validatable via automated JUnit tests and scored (`0–100`, `A+` to `D`).
3. **Developer Experience**: APIs are intuitive, well-documented, and easy to consume.
4. **Security-First**: OWASP input bounds and OAuth2 hardening are built into the specification.
5. **Evolvability**: APIs evolve gracefully without breaking existing consumers.

### Design-First Mandate

**OpenAPI specifications MUST be created and validated before implementation**. This enables:
- Stakeholder review and contract-driven development before code is written
- Automated validation and scoring against organizational standards in CI/CD
- Parallel development of API providers and consumers

### Governance & Exception Policy

- **Default Convention (`ApiConvention.INDITEX`)**: By default, `@ValidateOas` applies the full Inditex REST + OWASP Security convention profile.
- **MUST / MUST NOT**: Non-negotiable rules for security, breaking changes, and critical interoperability.
- **SHOULD / SHOULD NOT**: Strong defaults. Deviations require an explicit path exception (`.except("/v1/path")`) and a documented rationale (`.withJustification("...")`) reviewed in pull requests.
- **Deprecation Policy**: Major API versions and deprecated endpoints MUST provide at least a **6-month deprecation window** communicated via `Deprecation` and `Sunset` (RFC 8594) headers before removal.
- **Static vs. Heuristic Verification**: Rules are classified as either **Static** (100% deterministically verifiable from OpenAPI structure) or **Heuristic** (inferred from naming, paths, or descriptions). See [`docs/RULES.md`](docs/RULES.md).

---

## Requirement Levels

The keywords "MUST", "MUST NOT", "REQUIRED", "SHALL", "SHOULD", "SHOULD NOT", "RECOMMENDED", "MAY", and "OPTIONAL" are interpreted as described in [RFC 2119](https://www.ietf.org/rfc/rfc2119.txt).

---

## Structural & OWASP Schema Standards (`STR-*`)

### 1. Resource Design, Versioning & Query Parameters

#### 1.1 Resource Naming (`STR-001`)

**MUST** use plural nouns for collection resources:

```yaml
# ✅ COMPLIANT:
paths:
  /v1/users:
    get: ...
  /v1/users/{userId}:
    get: ...

# ❌ VIOLATION:
paths:
  /v1/user:
    get: ...
  /v1/getUser/{id}:  # Verb in path
    get: ...
```

**Validation**: `checkResourceNaming().collectionsMustUsePluralNouns()`

---

#### 1.2 URI Structure, Path Parameters & Nesting (`STR-002`..`STR-004`)

- **`STR-002` (MUST)**: Multi-word path segments MUST use `kebab-case` (no uppercase or underscores).
- **`STR-003` (SHOULD)**: Path parameters SHOULD use `camelCase` (`{userId}`, `{orderId}`, not `{user_id}`).
- **`STR-004` (SHOULD NOT)**: Resources SHOULD NOT be nested more than 3 levels deep.

```yaml
# ✅ COMPLIANT:
  /v1/user-profiles/{profileId}
  /v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}

# ❌ VIOLATION:
  /v1/userProfiles/{profile_id}  # camelCase segment + snake_case path parameter
```

**Validation**:
- `checkResourceNaming().pathSegmentsMustUseKebabCase()`
- `checkResourceNaming().pathParametersUseCamelCase()`
- `checkResourceNesting().maximumDepth(3)`

---

#### 1.3 Versioning & Compatibility (`STR-005`..`STR-007`)

- **`STR-005` (MUST)**: Include the major API version in the URI path (`/v1/users`, `/v2/users`).
- **`STR-006` (MUST)**: `info.version` MUST follow Semantic Versioning (`X.Y.Z`, e.g., `1.2.0`).
- **`STR-007` (MUST NOT)**: Do not introduce breaking removals (removing existing paths, HTTP operations, `components/schemas` definitions, or schema properties) without a major version bump. *(Note: `BreakingChangeRule` statically checks those four removal categories; newly required parameters or narrowed types are not currently checked automatically.)*

**Validation**:
- `pathsMustIncludeVersion()` (alias: `checkVersioning()`)
- `infoVersionUsesSemVer()`
- `detectBreakingChangesAgainst(...)` or `detectBreakingChanges()` (with `validate(oldSpec)`)

---

#### 1.4 Schema Modeling & OWASP Input Bounds (`STR-008`..`STR-018`)

To ensure clean domain modeling and mitigate **OWASP API4 (Unrestricted Resource Consumption)** and mass-assignment vulnerabilities:

- **`STR-008` (MUST)**: Define complex schemas globally in `components/schemas` via `$ref` (`noInlineSchemas()`).
- **`STR-009` (SHOULD)**: Component schemas MUST use meaningful, non-generic names (`allSchemasNamed()`).
- **`STR-010` (SHOULD)**: Schema property names SHOULD use `camelCase` (`schemaPropertiesUseCamelCase()`).
- **`STR-011` (SHOULD)**: Schema names SHOULD NOT end with `DTO`/`Dto` suffixes (`schemasAvoidDtoSuffix()`).
- **`STR-012` (SHOULD)**: String properties and parameters SHOULD define `maxLength` (or bounded format/pattern/enum) (`stringsHaveMaxLength()`).
- **`STR-013` (SHOULD)**: Numeric properties SHOULD define `minimum` and `maximum` bounds (`numbersHaveMinMax()`).
- **`STR-014` (SHOULD)**: Array schemas and properties SHOULD define `maxItems` (`arraysHaveMaxItems()`).
- **`STR-015` (MUST)**: Schemas and response headers MUST NOT use empty `{}` definitions (`noEmptySchemas()`).
- **`STR-016` (MUST)**: All parameters (path, query, header, cookie) MUST define a typed `schema` or `content` (`allParametersHaveSchema()`).
- **`STR-017` (MUST)**: All responses except `204` and `304` MUST define a response schema (`responsesHaveSchema()`).
- **`STR-018` (SHOULD)**: Object schemas SHOULD set `additionalProperties: false` (`objectsDefineAdditionalProperties()`).

```yaml
components:
  schemas:
    User:
      type: object
      description: Domain representation of a user account
      additionalProperties: false
      required: [id, email]
      properties:
        id:
          type: string
          format: uuid
          description: Unique user identifier
          example: 550e8400-e29b-41d4-a716-446655440000
        email:
          type: string
          format: email
          maxLength: 254
          description: User email address
          example: user@example.com
        age:
          type: integer
          minimum: 18
          maximum: 150
          description: User age in years
          example: 30
        roles:
          type: array
          maxItems: 20
          description: Assigned role identifiers
          items:
            type: string
            maxLength: 50
```

---

#### 1.5 Query Parameter Conventions (`STR-019`..`STR-023`)

- **`STR-019` (SHOULD)**: Query parameters MUST follow a consistent naming convention across the spec (`queryParametersFollowNamingConvention()`).
- **`STR-020` (SHOULD)**: Under the Inditex convention, query parameters MUST strictly use `camelCase` (`queryParametersUseCamelCase()`).
- **`STR-021` (MUST)**: Every query parameter MUST declare a `schema` with an explicit `type` (`queryParametersHaveSchema()`).
- **`STR-022` (SHOULD)**: Date/time (`string` + `date-time`) and boolean (`is*`/`has*`/`enable*`) filter parameters SHOULD use proper types (`filteringParametersAreTyped()`).
- **`STR-023` (SHOULD)**: Reserved pagination/sorting parameter names (`limit`, `pageSize`, `offset`, `page` → `integer`; `sort`, `sortBy` → `string`) SHOULD use standard types (`reservedParameterNamesFollowConvention()`).

---

## Operational Standards (`OPS-*`)

### 2. HTTP Method Semantics (`OPS-001`..`OPS-006`)

Per [RFC 9110 (HTTP Semantics)](https://www.rfc-editor.org/rfc/rfc9110):

- **GET (`OPS-001`, `OPS-002`)**: **MUST** be safe and idempotent (`getMustBeSafeAndIdempotent()`) and **MUST NOT** include a `requestBody` (`getCannotHaveRequestBody()`).
- **POST (`OPS-003`)**: Resource creation **SHOULD** return `201 Created` with a `Location` header (`postCreationReturns201WithLocation()`).
- **PUT vs. PATCH (`OPS-004`, `OPS-005`)**: **MUST** use `PUT` for full resource replacement (`putMustReplaceEntireResource()`) and `PATCH` ([RFC 6902](https://www.rfc-editor.org/rfc/rfc6902) / [RFC 7396](https://www.rfc-editor.org/rfc/rfc7396)) for partial updates (`patchMustBePartialUpdate()`).
- **DELETE (`OPS-006`)**: **MUST** be idempotent and document consistent `204`/`404` responses (`deleteMustBeIdempotent()`).

---

### 3. Status Code Usage (`OPS-007`..`OPS-011`)

- **`OPS-007` (MUST)**: Every operation MUST define at least one `2xx` success response (`successResponsesMustUse2xx()`).
- **`OPS-008` (MUST)**: Operations MUST use only standard IANA HTTP status codes (`onlyStandardHttpStatusCodes()`).
- **`OPS-009` (MUST)**: HTTP status codes MUST match HTTP verb semantics — e.g., `GET` cannot return `201`/`202`/`204`, and `PUT`/`PATCH`/`DELETE` cannot return `201` (`statusCodesMatchHttpMethod()`).
- **`OPS-010` (MUST)**: `429 Too Many Requests` responses MUST include a `Retry-After` header (`rateLimitMustIncludeRetryAfter()`).
- **`OPS-011` (SHOULD)**: `503 Service Unavailable` responses SHOULD include a `Retry-After` header (`serviceUnavailableMustIncludeRetryAfter()`).

---

### 4. Error Response Format (`OPS-012`, `OPS-013`)

Error responses (`4xx`, `5xx`) **SHOULD** use [RFC 9457 Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json` or `application/json`) referencing a shared `Error` / `ProblemDetails` component schema (`allErrorResponsesUseStandardSchema()`), and `400`/`422` validation errors **SHOULD** include field-level error details (`validationErrorsIncludeFieldDetails()`).

---

### 5. Content Negotiation (`OPS-014`)

**MUST** support `application/json` for all `2xx` responses that return a payload (`allEndpointsSupportJson()`). Text payloads MUST use UTF-8 encoding per [RFC 8259](https://www.rfc-editor.org/rfc/rfc8259).

---

### 6. Pagination & Sorting (`OPS-015`..`OPS-019`)

- **`OPS-015` (SHOULD)**: Collection `GET` endpoints SHOULD support pagination (`collectionsSupportPagination()`).
- **`OPS-016` (MUST)**: Pagination `limit`/`pageSize` parameters MUST define a `maximum` value (default `100`) (`limitHasMaximumValue(100)`).
- **`OPS-017` (SHOULD)**: Cursor-based pagination responses SHOULD include `nextCursor` (`type: [string, "null"]`) (`cursorPaginationIncludesNextCursor()`).
- **`OPS-018` (SHOULD)**: Offset-based pagination responses SHOULD include `total` count (`offsetPaginationIncludesTotal()`).
- **`OPS-019` (SHOULD)**: Collection sorting SHOULD use a `sort` query parameter (`usesSortParameter()`).

---

### 7. Caching & Concurrency (`OPS-020`..`OPS-023`)

- **`OPS-020` (SHOULD)**: `GET` responses SHOULD include `Cache-Control` headers (`getOperationsSpecifyCacheability()`).
- **`OPS-021` (MUST)**: Mutative operations (`POST`, `PUT`, `PATCH`, `DELETE`) MUST prevent caching (`Cache-Control: no-store` or `no-cache`) (`mutableOperationsPreventCaching()`).
- **`OPS-022` (SHOULD)**: Cacheable `GET` operations SHOULD support conditional requests via `ETag` / `Last-Modified` (`conditionalRequestSupport()`).
- **`OPS-023` (SHOULD)**: `PUT` and `PATCH` operations SHOULD support optimistic concurrency control via `If-Match` (`optimisticLockingSupport()`).

---

### 8. API Deprecation & Lifecycle (`OPS-024`..`OPS-026`)

When operations are marked `deprecated: true`:
- **`OPS-024` (MUST)**: Responses MUST include the HTTP `Sunset` header ([RFC 8594](https://www.rfc-editor.org/rfc/rfc8594)) (`deprecatedOperationsMustHaveSunsetHeader()`).
- **`OPS-025` (SHOULD)**: Responses SHOULD include the `Deprecation` header (`deprecationHeaderIncluded()`).
- **`OPS-026` (SHOULD)**: Deprecated operations SHOULD document migration alternatives (`deprecatedOperationsShouldProvideAlternative()`).

---

## Security & Compliance (`SEC-*`)

### 9. Authentication, OAuth2 Hardening, HTTPS & Sensitive Data (`SEC-001`..`SEC-009`)

- **`SEC-001` (MUST)**: All endpoints MUST require authentication by default (`allEndpointsRequireAuthByDefault()`).
- **`SEC-002` (MUST NOT)**: Global `security` MUST NOT contain empty `{}` security requirement objects (`noEmptyGlobalSecurity()`).
- **`SEC-003` (MUST)**: Production server URLs MUST use `https://` (`productionServersMustUseHttps()`).
- **`SEC-004` (MUST NOT)**: HTTP Basic authentication MUST NOT be used over unencrypted `http://` servers (`noBasicAuthOverHttp()`).
- **`SEC-005` (MUST NOT)**: Sensitive credentials or PII (`apiKey`, `token`, `password`, `secret`, `ssn`, etc.) MUST NOT appear in URLs (`noSensitiveDataInUrls()`).
- **`SEC-006` (MUST NOT)**: OAuth 2.0 security schemes MUST NOT use insecure `implicit` or `password` (ROPC) grant flows (`noInsecureOAuth2Flows()`).
- **`SEC-007` (MUST NOT)**: Security schemes MUST NOT use legacy `negotiate` or OAuth 1.0 authentication (`noLegacyAuthSchemes()`).
- **`SEC-008` (MUST)**: HTTP security schemes MUST use IANA-registered authentication schemes (`onlyIanaAuthSchemes()`).
- **`SEC-009` (MUST)**: All OAuth 2.0 scopes referenced in `security` requirements MUST be declared in `components.securitySchemes` (`oauth2ScopesAreDeclared()`).

---

### 10. Rate Limiting (`SEC-010`, `SEC-011`)

- **`SEC-010` (SHOULD)**: `2xx` responses SHOULD disclose rate-limit quota headers (`RateLimit*` or `X-RateLimit-*`) (`includesRateLimitHeaders()`).
- **`SEC-011` (MUST)**: Rate-limited operations MUST define a `429 Too Many Requests` response including a `Retry-After` header (`uses429OnExceeded()`).

---

### 11. CORS Configuration (`SEC-012`)

- **`SEC-012` (MUST NOT)**: Endpoints MUST NOT combine wildcard `Access-Control-Allow-Origin: *` with `Access-Control-Allow-Credentials: true` (`noWildcardOriginWithCredentials()`).

---

## Documentation Standards (`DOC-*`)

### 12. OpenAPI Completeness & Examples (`DOC-001`..`DOC-008`)

- **`DOC-001` (MUST)**: The `info` object MUST include `title`, `version`, `description`, `contact`, and `license` (`infoObjectComplete()`).
- **`DOC-002` (MUST)**: Every operation MUST include non-empty `summary` and `description` (`allOperationsHaveDescriptions()`).
- **`DOC-003` (SHOULD)**: Every operation SHOULD define a unique `operationId` (`allOperationsHaveOperationId()`).
- **`DOC-004` (SHOULD)**: Operations SHOULD include request and response `example` / `examples` (`allOperationsIncludeExamples()`).
- **`DOC-005` (MUST)**: Every property in `components/schemas` MUST include a `description` (`allSchemaPropertiesHaveDescriptions()`).
- **`DOC-006` (SHOULD)**: Every parameter in `paths` and `components/parameters` SHOULD include an example (`allParametersIncludeExamples()`).
- **`DOC-007` (SHOULD)**: Every primitive property in `components/schemas` SHOULD include an example (`allSchemaPropertiesIncludeExamples()`).
- **`DOC-008` (MUST)**: Every filter query parameter on collection endpoints MUST include a `description` (`allFilterParametersDocumented()`).

---

## Advanced REST Patterns (`ADV-*`)

### 13. Webhooks & Callbacks (`ADV-001`, `ADV-002`)

- **`ADV-001` (MUST)**: All OpenAPI `webhooks` operations MUST require authentication (`webhookSecurityValidation()`).
- **`ADV-002` (MUST)**: All `callbacks` request and response payloads MUST define explicit schemas (`callbackSchemaValidation()`).

---

### 14. HATEOAS & Hypermedia (`ADV-003`..`ADV-005`)

Per [RFC 8288 (Web Linking)](https://www.rfc-editor.org/rfc/rfc8288):
- **`ADV-003` (SHOULD)**: Resource responses SHOULD include `links` or `_links` hypermedia controls (`includesLinkRelations()`).
- **`ADV-004` (SHOULD)**: Link objects SHOULD follow RFC 8288 semantics (`rel` and `href` properties) (`linksFollowRFC8288()`).
- **`ADV-005` (SHOULD)**: Paginated collection responses SHOULD include navigation link relations (`self`, `first`, `last`, `next`, `prev`) (`paginationIncludesLinkRelations()`).

---

### 15. Idempotency (`ADV-006`..`ADV-008`)

- **`ADV-006` (SHOULD)**: Mutative operations (`POST`, `PUT`, `PATCH`, `DELETE`) SHOULD accept an `Idempotency-Key` (or `X-Idempotency-Key`) request header (`mutationOperationsIncludeIdempotencyKey()`).
- **`ADV-007` (SHOULD)**: Mutative operations SHOULD document idempotent replay and conflict behavior (`idempotentOperationsDocumented()`).
- **`ADV-008` (SHOULD)**: `POST` resource-creation operations SHOULD support `Idempotency-Key` and define a `409 Conflict` response (`postCreationSupportsIdempotency()`).

---

### 16. Bulk Operations (`ADV-009`..`ADV-012`)

- **`ADV-009` (SHOULD)**: Resource collections SHOULD support batch operations (`bulkOperationsSupported()`).
- **`ADV-010` (MUST)**: Bulk request schemas MUST enforce batch size limits (`maxItems`) and document `413 Payload Too Large` (`bulkRequestsHaveLimits()`).
- **`ADV-011` (SHOULD)**: Bulk responses SHOULD return per-item results (`bulkResponsesIncludeItemResults()`).
- **`ADV-012` (SHOULD)**: Bulk operations SHOULD support partial success via `207 Multi-Status` (`bulkOperationsSupportPartialSuccess()`).

---

## Validation Framework, Conventions & Scoring

### 17. Fluent API, Inditex Convention & JUnit Extension

#### 17.1 Local Scoring Formula (`ValidationScore`)

`StandardsBuilder.score()` computes an in-process, Inditex-aligned early-warning score (`0.00–100.00`) across all registered rules (`ValidationScore.java`):

```text
weightedBreaches = (mustErrors * 5.0) + shouldWarnings
deduction        = (weightedBreaches / totalRules) * 10.0
score            = round2(clamp(0.0, 100.0, 100.0 - deduction))
```

- **Grade thresholds** (`ValidationScore.Grade`, ordered `D < C < B < A < A_PLUS`): `100.0` = `A+`, `>= 90.0` = `A`, `>= 75.0` = `B`, `>= 50.0` = `C`, `< 50.0` = `D`.
- See [`docs/RULES.md`](docs/RULES.md) for the exact rule membership of `ApiConvention.INDITEX` (**51 rules**) and `ApiConvention.MANIFESTO` (**30 rules**).

#### 17.2 Applying the Inditex Convention & Scoring (`oas-shift-left-core`)

```java
import java.util.List;
import inditex.oasleft.rules.RequirementLevel;
import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.violations.Violation;
import inditex.oasleft.violations.ViolationFormatter;
import org.junit.jupiter.api.Test;

class ApiStandardsTest {

    private static final String OPENAPI_SPEC = "/openapi.yaml";

    @Test
    void shouldConformToInditexConvention() {
        OasShiftLeft.fromResource(OPENAPI_SPEC)
                .useInditexConvention()
                .except("/v1/health")
                .withJustification("Public health probe")
                .validate();
    }

    @Test
    void shouldComputeInditexGradeAndExportJson() {
        var builder =
                OasShiftLeft.fromResource(OPENAPI_SPEC)
                        .withConvention(ApiConvention.INDITEX);

        // Compute 0-100 score and letter grade (A+, A, B, C, D)
        ValidationScore score = builder.score();

        // Fail only on MUST violations (ignore SHOULD warnings)
        builder.validateMustOnly();

        // Inspect SHOULD warnings or export structured JSON (with score & grade) for CI/CD
        List<Violation> warnings = builder.getViolations(RequirementLevel.SHOULD);
        String jsonReport = ViolationFormatter.formatJson(score);
    }
}
```

#### 17.3 Declarative JUnit Extension (`oas-shift-left-junit`)

`@ValidateOas` is meta-annotated with `@Test`, auto-discovers `openapi.yml` (falling back to `openapi.yaml`) when `value` is omitted, uses `ApiConvention.INDITEX` by default, and supports `mustOnly`, `minGrade`, and `ValidationScore` / `OpenAPI` parameter injection:

```java
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import inditex.oasleft.standards.ValidationScore.Grade;

class DeclarativeApiStandardsTest {

    @ValidateOas
    void apiConformsToInditexConventionByDefault() {
        // Auto-discovers openapi.yml / openapi.yaml and validates against ApiConvention.INDITEX
    }

    @ValidateOas(mustOnly = true, minGrade = Grade.A)
    void releaseGateMeetsGradeA(ValidationScore score) {
        // Fails on MUST errors or grade below A; injects computed ValidationScore
    }
}
```

---

## Appendix: References

### IETF RFCs & Specifications

- [OpenAPI Specification 3.1.0](https://spec.openapis.org/oas/v3.1.0)
- [RFC 2119: Key words for use in RFCs to Indicate Requirement Levels](https://www.rfc-editor.org/rfc/rfc2119)
- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110) *(obsoletes RFC 7231)*
- [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457) *(obsoletes RFC 7807)*
- [RFC 8288: Web Linking (HATEOAS)](https://www.rfc-editor.org/rfc/rfc8288)
- [RFC 8594: The Sunset HTTP Header Field](https://www.rfc-editor.org/rfc/rfc8594)
- [RFC 6902: JavaScript Object Notation (JSON) Patch](https://www.rfc-editor.org/rfc/rfc6902)
- [RFC 7396: JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396)
- [RFC 8259: The JavaScript Object Notation (JSON) Data Interchange Format](https://www.rfc-editor.org/rfc/rfc8259)

### Industry Guidelines

- [Inditex API Scoring Suite & Rulesets](https://inditextech.github.io/api-scoring-doc/scoring-system/rulesets/)
- [Microsoft REST API Guidelines](https://github.com/microsoft/api-guidelines)
- [Google API Design Guide](https://cloud.google.com/apis/design)
- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/)
- [Stripe API Reference](https://docs.stripe.com/api)

---

**Document History**

| Version | Date | Changes |
|---------|------|---------|
| 2.1.0 | 2026-12-07 | Full 81-rule coverage aligned with Inditex API Convention (`ApiConvention.INDITEX` default) and `ValidationScore` (`A+`–`D`) |
| 2.0.0 | 2026-12-07 | Full 60-rule coverage (`STR-*`, `OPS-*`, `SEC-*`, `DOC-*`, `ADV-*`), OpenAPI 3.1 & RFC 9110/9457/8594/8288 alignment |
| 1.0.0 | 2025-01-22 | Initial manifesto with balanced governance approach |

---

**License**: This manifesto is released under the [Unlicense](UNLICENSE) (Public Domain).
