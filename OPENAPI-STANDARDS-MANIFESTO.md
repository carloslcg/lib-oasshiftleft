# OpenAPI Standards Manifesto

**Version**: 2.0.0
**Last Updated**: 2026-12-07
**Status**: Active (Single Source of Truth)

> **Implementation Mapping**: All **60 validation rules** defined in this Manifesto (`STR-*`, `OPS-*`, `SEC-*`, `DOC-*`, `ADV-*`) are implemented in `openapi-standards-core` and cataloged in [`docs/RULES.md`](docs/RULES.md).

---

## Table of Contents

1. [Philosophy, Principles & Governance](#philosophy-principles--governance)
2. [Requirement Levels](#requirement-levels)
3. [Structural Standards (`STR-*`)](#structural-standards-str-)
4. [Operational Standards (`OPS-*`)](#operational-standards-ops-)
5. [Security & Compliance (`SEC-*`)](#security--compliance-sec-)
6. [Documentation Standards (`DOC-*`)](#documentation-standards-doc-)
7. [Advanced REST Patterns (`ADV-*`)](#advanced-rest-patterns-adv-)
8. [Validation Framework](#validation-framework)
9. [Appendix: References](#appendix-references)

---

## Philosophy, Principles & Governance

### Core Values

This manifesto establishes OpenAPI 3.1 design standards that prioritize:

1. **Consistency**: APIs follow predictable patterns across all endpoints.
2. **Testability**: All standards are machine-validatable via automated JUnit tests.
3. **Developer Experience**: APIs are intuitive, well-documented, and easy to consume.
4. **Security-First**: Security is built into design, not added as an afterthought.
5. **Evolvability**: APIs evolve gracefully without breaking existing consumers.

### Design-First Mandate

**OpenAPI specifications MUST be created and validated before implementation**. This enables:
- Stakeholder review and contract-driven development before code is written
- Automated validation against organizational standards in CI/CD
- Parallel development of API providers and consumers

### Governance & Exception Policy

- **MUST / MUST NOT**: Non-negotiable rules for security, breaking changes, and critical interoperability.
- **SHOULD / SHOULD NOT**: Strong defaults. Deviations require an explicit path exception (`.except("/v1/path")`) and a documented rationale (`.withJustification("...")`) reviewed in pull requests.
- **Deprecation Policy**: Major API versions and deprecated endpoints MUST provide at least a **6-month deprecation window** communicated via `Deprecation` and `Sunset` (RFC 8594) headers before removal.
- **Static vs. Heuristic Verification**: Rules are classified as either **Static** (100% deterministically verifiable from OpenAPI structure) or **Heuristic** (inferred from naming, paths, or descriptions). See [`docs/RULES.md`](docs/RULES.md).

---

## Requirement Levels

The keywords "MUST", "MUST NOT", "REQUIRED", "SHALL", "SHOULD", "SHOULD NOT", "RECOMMENDED", "MAY", and "OPTIONAL" are interpreted as described in [RFC 2119](https://www.ietf.org/rfc/rfc2119.txt).

---

## Structural Standards (`STR-*`)

### 1. Resource Design & Query Parameters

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

#### 1.2 URI Structure & Nesting (`STR-002`, `STR-003`)

**MUST** use `kebab-case` for multi-word path segments (`STR-002`):

```yaml
# ✅ COMPLIANT:
  /v1/user-profiles/{profileId}
  /v1/invoice-items/{itemId}

# ❌ VIOLATION:
  /v1/userProfiles/{profileId}   # camelCase
  /v1/user_profiles/{profileId}  # snake_case
```

**SHOULD NOT** nest resources more than 3 levels deep (`STR-003`):

```yaml
# ✅ RECOMMENDED (depth 3):
  /v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}

# ⚠️ DISCOURAGED (depth 5 — requires justification):
  /v1/orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}/comments/{commentId}
```

**Validation**: `checkResourceNaming().pathSegmentsMustUseKebabCase()`, `checkResourceNesting().maximumDepth(3)`

---

#### 1.3 Versioning & Compatibility (`STR-004`, `STR-005`)

**MUST** include the major API version in the URI path (`STR-004`):

```yaml
# ✅ COMPLIANT:
  /v1/users
  /v2/users

# ❌ VIOLATION:
  /users  # Missing version prefix
```

**MUST NOT** introduce breaking changes without a major version bump (`STR-005`):
- **Breaking changes**: removing/renaming paths, operations, parameters, or required fields; narrowing types.
- **Non-breaking changes**: adding optional fields, new endpoints, or optional query parameters.

**Validation**: `checkVersioning()`, `detectBreakingChanges()` (with `validate(oldSpec)`)

---

#### 1.4 Schema Modeling (`STR-006`, `STR-007`)

**MUST** define complex schemas globally in `components/schemas` (`STR-006`) with meaningful, non-generic names (`STR-007`):

```yaml
# ✅ COMPLIANT:
components:
  schemas:
    User:
      type: object
      properties:
        id:
          type: string
          format: uuid
          description: Unique user identifier

paths:
  /v1/users/{userId}:
    get:
      responses:
        '200':
          description: User found
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/User'
```

**Validation**: `checkSchema().noInlineSchemas()`, `checkSchema().allSchemasNamed()`

---

#### 1.5 Query Parameter Conventions (`STR-008`..`STR-011`)

- **`STR-008` (SHOULD)**: Query parameters MUST follow a consistent naming convention across the specification (`camelCase` recommended, or consistent `snake_case`).
- **`STR-009` (MUST)**: Every query parameter MUST declare a `schema` with an explicit `type` (or OpenAPI 3.1 `types`).
- **`STR-010` (SHOULD)**: Common filter parameters SHOULD use appropriate types:
  - Date/time filters (`*At`, `*Date`, `*Time`, `*Before`, `*After`): `type: string`, `format: date-time`
  - Boolean flags (`is*`, `has*`, `enable*`): `type: boolean`
- **`STR-011` (SHOULD)**: Reserved pagination and sorting parameter names SHOULD use standard types (`limit`, `pageSize`, `offset`, `page` → `integer`; `sort`, `sortBy` → `string`).

**Validation**:
- `checkQueryParameter().queryParametersFollowNamingConvention()`
- `checkQueryParameter().queryParametersHaveSchema()`
- `checkQueryParameter().filteringParametersAreTyped()`
- `checkQueryParameter().reservedParameterNamesFollowConvention()`

---

## Operational Standards (`OPS-*`)

### 2. HTTP Method Semantics (`OPS-001`..`OPS-006`)

Per [RFC 9110 (HTTP Semantics)](https://www.rfc-editor.org/rfc/rfc9110):

- **GET (`OPS-001`, `OPS-002`)**: **MUST** be safe and idempotent (no mutative path segments such as `/activate`) and **MUST NOT** include a `requestBody`.
- **POST (`OPS-003`)**: Resource creation **SHOULD** return `201 Created` with a `Location` header (or `202 Accepted` for async jobs).
- **PUT vs. PATCH (`OPS-004`, `OPS-005`)**: **MUST** use `PUT` for full resource replacement and `PATCH` ([RFC 6902](https://www.rfc-editor.org/rfc/rfc6902) / [RFC 7396](https://www.rfc-editor.org/rfc/rfc7396)) for partial updates.
- **DELETE (`OPS-006`)**: **MUST** be idempotent and document consistent `204`/`404` responses.

**Validation**:
- `checkHttpMethods().getMustBeSafeAndIdempotent()`
- `checkHttpMethods().getCannotHaveRequestBody()`
- `checkHttpMethods().postCreationReturns201WithLocation()`
- `checkHttpMethods().putMustReplaceEntireResource()`
- `checkHttpMethods().patchMustBePartialUpdate()`
- `checkHttpMethods().deleteMustBeIdempotent()`

---

### 3. Status Code Usage (`OPS-007`..`OPS-009`)

- **`OPS-007` (MUST)**: Every operation MUST define at least one `2xx` success response (`200`, `201`, `202`, `204`).
- **`OPS-008` (MUST)**: `429 Too Many Requests` responses MUST include a `Retry-After` header.
- **`OPS-009` (SHOULD)**: `503 Service Unavailable` responses SHOULD include a `Retry-After` header.

```yaml
responses:
  '429':
    description: Rate limit exceeded
    headers:
      Retry-After:
        description: Seconds until retry is allowed
        schema:
          type: integer
        example: 60
```

**Validation**:
- `checkStatusCodes().successResponsesMustUse2xx()`
- `checkStatusCodes().rateLimitMustIncludeRetryAfter()`
- `checkStatusCodes().serviceUnavailableMustIncludeRetryAfter()`

---

### 4. Error Response Format (`OPS-010`, `OPS-011`)

Error responses (`4xx`, `5xx`) **SHOULD** use [RFC 9457 Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json` or `application/json`) referencing a shared `Error` / `ProblemDetails` component schema (`OPS-010`), and `400`/`422` validation errors **SHOULD** include field-level error details (`OPS-011`):

```yaml
components:
  schemas:
    FieldError:
      type: object
      description: Field-level validation error
      required: [field, message]
      properties:
        field:
          type: string
          description: Field path that failed validation
          example: email
        message:
          type: string
          description: Human-readable validation message
          example: Email address is already in use
        code:
          type: string
          description: Machine-readable validation code
          example: EMAIL_DUPLICATE

    Error:
      type: object
      description: RFC 9457 Problem Details error representation
      required: [status, title, detail]
      properties:
        type:
          type: string
          format: uri
          description: URI reference identifying the problem type
          example: https://api.example.com/problems/validation-error
        status:
          type: integer
          description: HTTP status code
          example: 422
        title:
          type: string
          description: Short, human-readable summary of the problem type
          example: Validation Failed
        detail:
          type: string
          description: Human-readable explanation specific to this occurrence
          example: Request contains invalid user data
        instance:
          type: string
          format: uri
          description: URI reference identifying the specific occurrence
          example: /errors/validation-20261207-xyz789
        errors:
          type: array
          description: Field-level validation errors (for 400/422)
          items:
            $ref: '#/components/schemas/FieldError'
```

**Validation**:
- `checkErrorFormat().allErrorResponsesUseStandardSchema()`
- `checkErrorFormat().validationErrorsIncludeFieldDetails()`

---

### 5. Content Negotiation (`OPS-012`)

**MUST** support `application/json` for all `2xx` responses that return a payload. Text payloads MUST use UTF-8 encoding per [RFC 8259](https://www.rfc-editor.org/rfc/rfc8259).

**Validation**: `checkContentNegotiation().allEndpointsSupportJson()`

---

### 6. Pagination & Sorting (`OPS-013`..`OPS-017`)

Collection `GET` endpoints **SHOULD** support pagination (`OPS-013`), and any `limit`/`pageSize` parameter **MUST** define a `maximum` constraint (default cap: `100`) to prevent resource exhaustion (`OPS-014`).

#### 6.1 Cursor-Based Pagination (`OPS-015` — Recommended)

```yaml
components:
  schemas:
    CursorPagination:
      type: object
      description: Cursor pagination metadata
      properties:
        nextCursor:
          type: [string, "null"]
          description: Opaque cursor for the next page (null on final page)
        hasMore:
          type: boolean
          description: True if additional pages exist

    UserCursorPage:
      type: object
      description: Paginated list of users (cursor-based)
      properties:
        data:
          type: array
          description: Page items
          items:
            $ref: '#/components/schemas/User'
        pagination:
          $ref: '#/components/schemas/CursorPagination'
```

#### 6.2 Offset-Based Pagination (`OPS-016` — Acceptable)

Offset-based pagination responses **SHOULD** include the `total` item count alongside `offset` and `limit`.

#### 6.3 Sorting (`OPS-017`)

Collection endpoints supporting sorting **SHOULD** use a `sort` query parameter (`type: array`, `items: { type: string }`) documenting `-` prefix notation for descending order (e.g., `?sort=-createdAt,email`).

**Validation**:
- `checkPagination().collectionsSupportPagination()`
- `checkPagination().limitHasMaximumValue(100)`
- `checkPagination().cursorPaginationIncludesNextCursor()`
- `checkPagination().offsetPaginationIncludesTotal()`
- `checkSorting().usesSortParameter()`

---

### 7. Caching & Concurrency (`OPS-018`..`OPS-021`)

- **`OPS-018` (SHOULD)**: `GET` responses SHOULD include `Cache-Control` headers declaring cacheability.
- **`OPS-019` (MUST)**: Mutative operations (`POST`, `PUT`, `PATCH`, `DELETE`) MUST prevent caching (`Cache-Control: no-store` or `no-cache`).
- **`OPS-020` (SHOULD)**: Cacheable `GET` operations SHOULD support conditional requests via `ETag` / `Last-Modified` headers and `304 Not Modified`.
- **`OPS-021` (SHOULD)**: `PUT` and `PATCH` operations SHOULD support optimistic concurrency control via `If-Match` headers and `412 Precondition Failed`.

**Validation**:
- `checkCaching().getOperationsSpecifyCacheability()`
- `checkCaching().mutableOperationsPreventCaching()`
- `checkCaching().conditionalRequestSupport()`
- `checkCaching().optimisticLockingSupport()`

---

### 8. API Deprecation & Lifecycle (`OPS-022`..`OPS-024`)

When operations are marked `deprecated: true`:
- **`OPS-022` (MUST)**: Responses MUST include the HTTP `Sunset` header ([RFC 8594](https://www.rfc-editor.org/rfc/rfc8594)) with an HTTP-date or ISO timestamp indicating when the endpoint will be decommissioned.
- **`OPS-023` (SHOULD)**: Responses SHOULD include the `Deprecation` header.
- **`OPS-024` (SHOULD)**: The operation `description`, `x-migration-guide` extension, or `Link` header SHOULD point consumers to the replacement endpoint.

```yaml
paths:
  /v1/legacy-users:
    get:
      deprecated: true
      summary: List users (Deprecated)
      description: Deprecated in favor of `/v2/users`. Will be removed on 2027-06-01.
      responses:
        '200':
          description: Legacy user list
          headers:
            Deprecation:
              description: Indicates endpoint deprecation
              schema:
                type: string
              example: "true"
            Sunset:
              description: RFC 8594 timestamp when endpoint becomes unresponsive
              schema:
                type: string
              example: "Tue, 01 Jun 2027 00:00:00 GMT"
```

**Validation**:
- `checkDeprecation().deprecatedOperationsMustHaveSunsetHeader()`
- `checkDeprecation().deprecationHeaderIncluded()`
- `checkDeprecation().deprecatedOperationsShouldProvideAlternative()`

---

## Security & Compliance (`SEC-*`)

### 9. Authentication, HTTPS & Sensitive Data (`SEC-001`..`SEC-004`)

- **`SEC-001` (MUST)**: All endpoints MUST require authentication by default (global `security` or operation-level `security`; public endpoints such as `/v1/health` must explicitly declare `security: []` and be excepted via `.except("/v1/health")`).
- **`SEC-002` (MUST)**: Production server URLs MUST use `https://`.
- **`SEC-003` (MUST NOT)**: HTTP Basic authentication MUST NOT be used over unencrypted `http://` servers.
- **`SEC-004` (MUST NOT)**: Sensitive credentials or PII (`apiKey`, `token`, `password`, `secret`, `ssn`, etc.) MUST NOT appear in URL paths or query parameters.

**Validation**:
- `checkSecurity().allEndpointsRequireAuthByDefault()`
- `checkSecurity().productionServersMustUseHttps()`
- `checkSecurity().noBasicAuthOverHttp()`
- `checkSecurity().noSensitiveDataInUrls()`

---

### 10. Rate Limiting (`SEC-005`, `SEC-006`)

- **`SEC-005` (SHOULD)**: `2xx` responses SHOULD disclose rate-limit quota headers using either IETF standard headers (`RateLimit-Limit`, `RateLimit-Remaining`, `RateLimit-Reset` / `RateLimit`, `RateLimit-Policy`) or `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `X-RateLimit-Reset`.
- **`SEC-006` (MUST)**: Rate-limited operations MUST define a `429 Too Many Requests` response including a `Retry-After` header.

**Validation**:
- `checkRateLimiting().includesRateLimitHeaders()`
- `checkRateLimiting().uses429OnExceeded()`

---

### 11. CORS Configuration (`SEC-007`)

- **`SEC-007` (MUST NOT)**: Endpoints MUST NOT combine wildcard `Access-Control-Allow-Origin: *` with `Access-Control-Allow-Credentials: true`.

**Validation**: `checkCors().noWildcardOriginWithCredentials()`

---

## Documentation Standards (`DOC-*`)

### 12. OpenAPI Completeness (`DOC-001`..`DOC-006`)

- **`DOC-001` (MUST)**: The `info` object MUST include `title`, `version`, `description`, `contact`, and `license`.
- **`DOC-002` (MUST)**: Every operation MUST include non-empty `summary` and `description`.
- **`DOC-003` (SHOULD)**: Every operation SHOULD define a unique `operationId`.
- **`DOC-004` (SHOULD)**: Operations SHOULD include request and response `example` / `examples`.
- **`DOC-005` (MUST)**: Every property in `components/schemas` MUST include a `description`.
- **`DOC-006` (MUST)**: Every filter query parameter on collection endpoints MUST include a `description`.

**Validation**:
- `checkDocumentation().infoObjectComplete()`
- `checkDocumentation().allOperationsHaveDescriptions()`
- `checkDocumentation().allOperationsHaveOperationId()`
- `checkDocumentation().allOperationsIncludeExamples()`
- `checkDocumentation().allSchemaPropertiesHaveDescriptions()`
- `checkFiltering().allFilterParametersDocumented()`

---

## Advanced REST Patterns (`ADV-*`)

### 13. Webhooks & Callbacks (`ADV-001`, `ADV-002`)

- **`ADV-001` (MUST)**: All OpenAPI `webhooks` operations MUST require authentication (`security` defined globally or on the webhook operation).
- **`ADV-002` (MUST)**: All `callbacks` request and response payloads MUST define explicit schemas.

**Validation**:
- `checkWebhook().webhookSecurityValidation()`
- `checkCallback().callbackSchemaValidation()`

---

### 14. HATEOAS & Hypermedia (`ADV-003`..`ADV-005`)

Per [RFC 8288 (Web Linking)](https://www.rfc-editor.org/rfc/rfc8288):
- **`ADV-003` (SHOULD)**: Resource responses SHOULD include `links` or `_links` hypermedia controls.
- **`ADV-004` (SHOULD)**: Link objects SHOULD follow RFC 8288 semantics (`rel` and `href` properties).
- **`ADV-005` (SHOULD)**: Paginated collection responses SHOULD include navigation link relations (`self`, `first`, `last`, `next`, `prev`).

**Validation**:
- `checkHateoas().includesLinkRelations()`
- `checkHateoas().linksFollowRFC8288()`
- `checkHateoas().paginationIncludesLinkRelations()`

---

### 15. Idempotency (`ADV-006`..`ADV-008`)

- **`ADV-006` (SHOULD)**: Mutative operations (`POST`, `PUT`, `PATCH`, `DELETE`) SHOULD accept an `Idempotency-Key` (or `X-Idempotency-Key`) request header.
- **`ADV-007` (SHOULD)**: Mutative operations SHOULD document idempotent replay and conflict behavior in their description.
- **`ADV-008` (SHOULD)**: `POST` resource-creation operations SHOULD support `Idempotency-Key` and define a `409 Conflict` response for concurrent/mismatched duplicate keys.

**Validation**:
- `checkIdempotency().mutationOperationsIncludeIdempotencyKey()`
- `checkIdempotency().idempotentOperationsDocumented()`
- `checkIdempotency().postCreationSupportsIdempotency()`

---

### 16. Bulk Operations (`ADV-009`..`ADV-012`)

- **`ADV-009` (SHOULD)**: Resource collections SHOULD support batch operations (`POST` with array body for bulk create, or `PATCH` for bulk update).
- **`ADV-010` (MUST)**: Bulk request schemas MUST enforce batch size limits (`maxItems`) and document `413 Payload Too Large`.
- **`ADV-011` (SHOULD)**: Bulk responses SHOULD return per-item results (`results` / `items` array with per-item status).
- **`ADV-012` (SHOULD)**: Bulk operations SHOULD support partial success via `207 Multi-Status`.

**Validation**:
- `checkBulkOperations().bulkOperationsSupported()`
- `checkBulkOperations().bulkRequestsHaveLimits()`
- `checkBulkOperations().bulkResponsesIncludeItemResults()`
- `checkBulkOperations().bulkOperationsSupportPartialSuccess()`

---

## Validation Framework

### 17. Fluent API & JUnit 5 Extension

#### 17.1 Fluent Java DSL (`openapi-standards-core`)

```java
import java.util.List;
import org.acme.openapi.rules.RequirementLevel;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.Violation;
import org.acme.openapi.violations.ViolationFormatter;
import org.junit.jupiter.api.Test;

class ApiStandardsTest {

    private static final String OPENAPI_SPEC = "/openapi.yaml";

    @Test
    void shouldConformToManifestoStandards() {
        OpenApiStandards.fromResource(OPENAPI_SPEC)
                .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .checkResourceNaming()
                .pathSegmentsMustUseKebabCase()
                .checkResourceNesting()
                .maximumDepth(3)
                .except("/v1/orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}")
                .withJustification("Legacy v1 hierarchy, flattened in v2")
                .checkVersioning()
                .checkSchema()
                .noInlineSchemas()
                .checkSchema()
                .allSchemasNamed()
                .checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .checkHttpMethods()
                .postCreationReturns201WithLocation()
                .checkStatusCodes()
                .successResponsesMustUse2xx()
                .checkStatusCodes()
                .rateLimitMustIncludeRetryAfter()
                .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .except("/v1/health")
                .withJustification("Public health probe")
                .checkDocumentation()
                .infoObjectComplete()
                .validate();
    }

    @Test
    void shouldSupportMustOnlyAndStructuredJsonOutput() {
        var builder =
                OpenApiStandards.fromResource(OPENAPI_SPEC)
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkDocumentation()
                        .allOperationsIncludeExamples();

        // Fail only on MUST violations (ignore SHOULD warnings)
        builder.validateMustOnly();

        // Inspect SHOULD warnings or export JSON for CI/CD
        List<Violation> warnings = builder.getViolations(RequirementLevel.SHOULD);
        String jsonReport = ViolationFormatter.formatJson(warnings);
    }

    @Test
    void shouldSupportCustomRules() {
        OpenApiStandards.fromResource(OPENAPI_SPEC)
                .checkCustom(
                        "acmeTitlePrefix",
                        spec -> {
                            var title = spec.getInfo().getTitle();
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
    }
}
```

#### 17.2 Declarative JUnit Extension (`openapi-standards-junit5`)

`@OpenApiSpec` and `@ValidateStandards` can be placed at the class level, method level, or composed (class-level `@OpenApiSpec` + method-level `@ValidateStandards`):

```java
import org.acme.openapi.junit5.OpenApiSpec;
import org.acme.openapi.junit5.ValidateStandards;
import org.junit.jupiter.api.Test;

@OpenApiSpec(value = "/openapi.yaml", resolveReferences = true)
class DeclarativeApiStandardsTest {

    @Test
    @ValidateStandards(
            structural = true,
            operational = true,
            security = true,
            documentation = true,
            advanced = true,
            except = {"/v1/health", "/v1/metrics"},
            justification = "Public observability endpoints")
    void apiConformsToAllStandards() {
        // Executed automatically by OpenApiStandardsExtension
    }
}
```

#### 17.3 Violation Reporting

When violations occur, `OpenApiValidationException` formats violations grouped by rule along with any documented exception justifications:

```text
❌ OpenAPI Standards Violations

Rule: collectionsMustUsePluralNouns()
Description: Collection resources MUST use plural nouns (e.g., /users not /user)

└─ Location: paths./v1/user
   Actual: /v1/user
   Expected: /v1/users
   Suggestion: Rename path to use plural noun: /v1/users

Found 1 violations across 1 rules.

Documented Exceptions:
- allEndpointsRequireAuthByDefault: Public observability endpoints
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

- [Microsoft REST API Guidelines](https://github.com/microsoft/api-guidelines)
- [Google API Design Guide](https://cloud.google.com/apis/design)
- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/)
- [Stripe API Reference](https://docs.stripe.com/api)

---

**Document History**

| Version | Date | Changes |
|---------|------|---------|
| 2.0.0 | 2026-12-07 | Full 60-rule coverage (`STR-*`, `OPS-*`, `SEC-*`, `DOC-*`, `ADV-*`), OpenAPI 3.1 & RFC 9110/9457/8594/8288 alignment, updated JUnit/DSL reference |
| 1.0.0 | 2025-01-22 | Initial manifesto with balanced governance approach |

---

**License**: This manifesto is released under the [Unlicense](UNLICENSE) (Public Domain).
