# OpenAPI Standards Manifesto

**Version**: 1.0.0
**Last Updated**: 2026-12-07
**Status**: Active (Single Source of Truth)

> **Implementation Mapping**: For the complete catalog of all 59 implemented validation rules (including extended Phase 5–6 rules for webhooks, callbacks, HATEOAS, idempotency, and bulk operations) mapped to `StandardsBuilder` methods, see [`docs/RULES.md`](docs/RULES.md).

---

## Table of Contents

1. [Philosophy & Principles](#philosophy--principles)
2. [Requirement Levels](#requirement-levels)
3. [Structural Standards](#structural-standards)
4. [Operational Standards](#operational-standards)
5. [Security & Compliance](#security--compliance)
6. [Documentation Standards](#documentation-standards)
7. [Validation Framework](#validation-framework)
8. [Appendix: References](#appendix-references)

---

## Philosophy & Principles

### Core Values

This manifesto establishes OpenAPI design standards that prioritize:

1. **Consistency**: APIs follow predictable patterns across all endpoints
2. **Testability**: All standards are machine-validatable via automated tests
3. **Developer Experience**: APIs are intuitive, well-documented, and easy to consume
4. **Security-First**: Security is built into design, not added as an afterthought
5. **Evolvability**: APIs evolve gracefully without breaking existing consumers

### Design-First Mandate

**OpenAPI specifications MUST be created before implementation**. This enables:

- Stakeholder review and feedback before code is written
- Contract-driven development with clear API boundaries
- Automated SDK generation for multiple languages
- Early validation against organizational standards
- Parallel development of API providers and consumers

### Balanced Governance Philosophy

This manifesto adopts **balanced governance**:

- **MUST/REQUIRED**: Non-negotiable rules for security, breaking changes, and critical consistency
- **SHOULD/RECOMMENDED**: Strong guidance with justifiable exceptions (document deviations)
- **MAY/OPTIONAL**: Flexibility for context-specific decisions

---

## Requirement Levels

The keywords "MUST", "MUST NOT", "REQUIRED", "SHALL", "SHOULD", "SHOULD NOT", "RECOMMENDED", "MAY", and "OPTIONAL" are interpreted as described in [RFC 2119](https://www.ietf.org/rfc/rfc2119.txt):

- **MUST/REQUIRED/SHALL**: Absolute requirement, no exceptions
- **MUST NOT/SHALL NOT**: Absolute prohibition, no exceptions
- **SHOULD/RECOMMENDED**: Strong guidance; exceptions require documented justification
- **SHOULD NOT**: Generally inadvisable; exceptions require documented justification
- **MAY/OPTIONAL**: Truly optional; implementers choose freely

---

## Structural Standards

### 1. Resource Design

#### 1.1 Resource Naming

**MUST** use plural nouns for collection resources:

```yaml
✅ COMPLIANT:
paths:
  /users:
    get: ...
  /users/{userId}:
    get: ...

❌ VIOLATION:
paths:
  /user:
    get: ...
  /getUser/{id}:  # Verb in path
    get: ...
```

**Rationale**: Industry consensus (Microsoft, Google, Stripe, Zalando) uses plural nouns for predictability and consistency with collection semantics.

**JUnit5 Validation**: `ResourceNamingRule.collectionsMustUsePluralNouns()`

---

#### 1.2 URI Structure

**MUST** use kebab-case for multi-word path segments:

```yaml
✅ COMPLIANT:
  /user-profiles/{profileId}
  /invoice-items/{itemId}

❌ VIOLATION:
  /userProfiles/{profileId}  # camelCase
  /user_profiles/{profileId}  # snake_case
```

**SHOULD NOT** nest resources more than 3 levels deep:

```yaml
✅ RECOMMENDED:
  /organizations/{orgId}/projects/{projectId}/tasks/{taskId}

⚠️ DISCOURAGED (exception requires justification):
  /orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}/comments/{commentId}
```

**Rationale**: Deep nesting creates tight coupling and complex authorization logic. Use query parameters or separate endpoints for deeply nested relationships.

**JUnit5 Validation**: `ResourceNamingRule.pathSegmentsMustUseKebabCase()`, `ResourceNestingRule.maximumDepth(3)`

---

#### 1.3 Versioning Strategy

**MUST** include API version in the URI path:

```yaml
✅ COMPLIANT:
  /v1/users
  /v2/users

❌ VIOLATION:
  /users  # No version
```

**SHOULD** support two consecutive major versions simultaneously during deprecation periods.

**MUST NOT** change versions for non-breaking changes:

**Breaking changes (require version bump)**:
- Removing or renaming fields, paths, or parameters
- Changing field types or constraints
- Removing HTTP method support
- Changing authentication requirements

**Non-breaking changes (no version bump)**:
- Adding new optional fields to responses
- Adding new endpoints or operations
- Adding new optional request parameters
- Expanding enum values (with graceful degradation)

**Rationale**: URI-based versioning provides explicit contract clarity. Header-based versioning hides critical information from API explorers and documentation.

**JUnit5 Validation**: `VersioningRule.pathsMustIncludeVersion()`, `VersioningRule.detectBreakingChanges()`

---

#### 1.4 Schema Modeling

**MUST** define all schemas globally in `components/schemas` with unique names:

```yaml
✅ COMPLIANT:
components:
  schemas:
    User:
      type: object
      properties:
        id:
          type: string
          format: uuid
        email:
          type: string
          format: email

paths:
  /users/{userId}:
    get:
      responses:
        '200':
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/User'

❌ VIOLATION (inline schema):
paths:
  /users/{userId}:
    get:
      responses:
        '200':
          content:
            application/json:
              schema:
                type: object  # Inline, not reusable
                properties:
                  id:
                    type: string
```

**SHOULD** use composition (allOf, oneOf, anyOf) for schema reuse:

```yaml
✅ RECOMMENDED:
components:
  schemas:
    Entity:
      type: object
      properties:
        id:
          type: string
          format: uuid
        createdAt:
          type: string
          format: date-time

    User:
      allOf:
        - $ref: '#/components/schemas/Entity'
        - type: object
          properties:
            email:
              type: string
              format: email
```

**Rationale**: Global schema definitions enable SDK generation with proper type names, improve maintainability, and ensure consistency.

**JUnit5 Validation**: `SchemaRule.noInlineSchemas()`, `SchemaRule.allSchemasNamed()`

---

### 2. HTTP Method Semantics

#### 2.1 GET Requests

**MUST** be safe (no side effects) and idempotent:

```yaml
✅ COMPLIANT:
  GET /users/{userId}  # Retrieves user, no mutations

❌ VIOLATION:
  GET /users/{userId}/activate  # Mutates state
```

**MUST NOT** include request bodies in GET operations.

**Rationale**: HTTP specification requires GET safety. Caching, prefetching, and link crawlers assume GET operations are safe.

**JUnit5 Validation**: `HttpMethodRule.getMustBeSafeAndIdempotent()`, `HttpMethodRule.getCannotHaveRequestBody()`

---

#### 2.2 POST Requests

**SHOULD** return `201 Created` with `Location` header when creating resources:

```yaml
✅ COMPLIANT:
responses:
  '201':
    description: User created successfully
    headers:
      Location:
        schema:
          type: string
        description: URI of created resource
        example: /v1/users/550e8400-e29b-41d4-a716-446655440000
    content:
      application/json:
        schema:
          $ref: '#/components/schemas/User'
```

**MAY** return `202 Accepted` for asynchronous processing with status tracking URI.

**Rationale**: `201` provides explicit creation semantics. `Location` header enables clients to retrieve the created resource without parsing response bodies.

**JUnit5 Validation**: `HttpMethodRule.postCreationReturns201WithLocation()`

---

#### 2.3 PUT vs PATCH

**MUST** use PUT for full resource replacement:

```yaml
✅ COMPLIANT (PUT):
PUT /users/{userId}
{
  "email": "new@example.com",
  "firstName": "Jane",
  "lastName": "Doe",
  "role": "admin"
}
# Replaces entire user resource
```

**MUST** use PATCH for partial updates:

```yaml
✅ COMPLIANT (PATCH):
PATCH /users/{userId}
{
  "email": "new@example.com"
}
# Updates only email field
```

**SHOULD** support [JSON Patch (RFC 6902)](https://tools.ietf.org/html/rfc6902) or [JSON Merge Patch (RFC 7396)](https://tools.ietf.org/html/rfc7396) for PATCH operations.

**Rationale**: Clear semantics prevent accidental data loss. PUT requires clients to send complete representations, PATCH allows surgical updates.

**JUnit5 Validation**: `HttpMethodRule.putMustReplaceEntireResource()`, `HttpMethodRule.patchMustBePartialUpdate()`

---

#### 2.4 DELETE Requests

**SHOULD** return `204 No Content` for successful deletion:

```yaml
✅ COMPLIANT:
responses:
  '204':
    description: User deleted successfully
```

**MAY** return `200 OK` with response body containing deletion metadata.

**MUST** be idempotent (deleting a non-existent resource returns `204` or `404` consistently).

**Rationale**: `204` indicates success without requiring response body parsing. Idempotency ensures safe retry behavior.

**JUnit5 Validation**: `HttpMethodRule.deleteMustBeIdempotent()`

---

### 3. Status Code Usage

#### 3.1 Success Codes

**MUST** use appropriate 2xx status codes:

| Code | Usage | Example |
|------|-------|---------|
| `200 OK` | Successful GET, PUT, PATCH, or POST (non-creation) | User profile retrieved |
| `201 Created` | Successful POST creating a resource | User account created |
| `202 Accepted` | Async operation initiated | Background job started |
| `204 No Content` | Successful DELETE or operation with no response body | User deleted |

**Rationale**: Precise status codes enable clients to handle responses correctly without inspecting bodies.

**JUnit5 Validation**: `StatusCodeRule.successResponsesMustUse2xx()`

---

#### 3.2 Client Error Codes

**MUST** use appropriate 4xx status codes:

| Code | Usage | Required Response Body |
|------|-------|------------------------|
| `400 Bad Request` | Malformed request syntax, invalid JSON | Error details with field-level validation |
| `401 Unauthorized` | Missing or invalid authentication | Error message |
| `403 Forbidden` | Valid auth but insufficient permissions | Error message |
| `404 Not Found` | Resource doesn't exist at URI | Error message |
| `409 Conflict` | Request conflicts with current state (duplicate, concurrent modification) | Error details with conflict explanation |
| `422 Unprocessable Entity` | Validation errors on semantically invalid data | Field-level validation errors |
| `429 Too Many Requests` | Rate limit exceeded | Retry-After header + error message |

**MUST** include `Retry-After` header with `429` responses:

```yaml
✅ COMPLIANT:
'429':
  description: Rate limit exceeded
  headers:
    Retry-After:
      schema:
        type: integer
      description: Seconds until retry allowed
      example: 60
```

**Rationale**: Specific 4xx codes enable programmatic error handling. `Retry-After` prevents thundering herd problems.

**JUnit5 Validation**: `StatusCodeRule.use429ForRateLimiting()`, `StatusCodeRule.rateLimitMustIncludeRetryAfter()`

---

#### 3.3 Server Error Codes

**MUST** use `500 Internal Server Error` only for unexpected server failures.

**SHOULD** use `503 Service Unavailable` with `Retry-After` header for planned maintenance or temporary unavailability.

**Rationale**: `500` indicates bugs; `503` indicates operational states. Clients can retry `503` intelligently with `Retry-After`.

**JUnit5 Validation**: `StatusCodeRule.serviceUnavailableMustIncludeRetryAfter()`

---

### 4. Error Response Format

#### 4.1 Standard Error Schema

**MUST** use consistent error response structure across all endpoints:

```yaml
components:
  schemas:
    Error:
      type: object
      required:
        - status
        - title
        - detail
      properties:
        status:
          type: integer
          description: HTTP status code
          example: 422
        title:
          type: string
          description: Short, human-readable error summary
          example: "Validation Failed"
        detail:
          type: string
          description: Detailed error explanation
          example: "Email address is already registered"
        instance:
          type: string
          format: uri
          description: URI reference identifying specific error occurrence
          example: "/errors/validation/email-duplicate-20250122-abc123"
        errors:
          type: array
          description: Field-level validation errors (for 400/422)
          items:
            type: object
            properties:
              field:
                type: string
                example: "email"
              message:
                type: string
                example: "Email address is already in use"
              code:
                type: string
                example: "EMAIL_DUPLICATE"

# Usage example
paths:
  /users:
    post:
      responses:
        '422':
          description: Validation failed
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Error'
              example:
                status: 422
                title: "Validation Failed"
                detail: "Request contains invalid user data"
                instance: "/errors/validation-20250122-xyz789"
                errors:
                  - field: "email"
                    message: "Email address is already in use"
                    code: "EMAIL_DUPLICATE"
                  - field: "age"
                    message: "Must be 18 or older"
                    code: "AGE_MINIMUM"
```

**Rationale**: Consistent error format enables generic client-side error handling. Field-level errors support form validation UIs.

**JUnit5 Validation**: `ErrorFormatRule.allErrorResponsesUseStandardSchema()`, `ErrorFormatRule.validationErrorsIncludeFieldDetails()`

---

### 5. Pagination

#### 5.1 Cursor-Based Pagination (RECOMMENDED)

**SHOULD** use cursor-based pagination for large collections:

```yaml
paths:
  /users:
    get:
      parameters:
        - name: cursor
          in: query
          schema:
            type: string
          description: Opaque cursor for next page
        - name: limit
          in: query
          schema:
            type: integer
            minimum: 1
            maximum: 100
            default: 20
          description: Maximum items per page
      responses:
        '200':
          content:
            application/json:
              schema:
                type: object
                properties:
                  data:
                    type: array
                    items:
                      $ref: '#/components/schemas/User'
                  pagination:
                    type: object
                    properties:
                      nextCursor:
                        type: string
                        nullable: true
                        description: Cursor for next page (null if last page)
                      hasMore:
                        type: boolean
```

**Rationale**: Cursor pagination handles real-time data changes gracefully, avoids duplicate/skipped items, and scales to large datasets.

**JUnit5 Validation**: `PaginationRule.cursorPaginationIncludesNextCursor()`

---

#### 5.2 Offset-Based Pagination (ACCEPTABLE)

**MAY** use offset-based pagination for smaller, stable datasets:

```yaml
parameters:
  - name: offset
    in: query
    schema:
      type: integer
      minimum: 0
      default: 0
  - name: limit
    in: query
    schema:
      type: integer
      minimum: 1
      maximum: 100
      default: 20

responses:
  '200':
    content:
      application/json:
        schema:
          type: object
          properties:
            data:
              type: array
              items:
                $ref: '#/components/schemas/User'
            pagination:
              type: object
              properties:
                offset:
                  type: integer
                limit:
                  type: integer
                total:
                  type: integer
                  description: Total items available
```

**Rationale**: Offset pagination is simpler but suffers from inconsistency when data changes during pagination.

**JUnit5 Validation**: `PaginationRule.offsetPaginationIncludesTotal()`

---

### 6. Filtering and Sorting

#### 6.1 Filtering

**SHOULD** use query parameters for filtering with consistent naming:

```yaml
paths:
  /users:
    get:
      parameters:
        - name: status
          in: query
          schema:
            type: string
            enum: [active, inactive, suspended]
          description: Filter by user status
        - name: role
          in: query
          schema:
            type: array
            items:
              type: string
              enum: [admin, user, guest]
          description: Filter by user roles (multiple allowed)
        - name: createdAfter
          in: query
          schema:
            type: string
            format: date-time
          description: Filter users created after this timestamp
```

**MUST** document all filterable fields in OpenAPI specification.

**Rationale**: Query parameter filtering leverages HTTP caching and URL shareability.

**JUnit5 Validation**: `FilteringRule.allFilterParametersDocumented()`

---

#### 6.2 Sorting

**SHOULD** use `sort` query parameter with field names:

```yaml
parameters:
  - name: sort
    in: query
    schema:
      type: array
      items:
        type: string
    description: "Sort fields (prefix with - for descending)"
    example: ["-createdAt", "email"]
```

**Example**: `GET /users?sort=-createdAt,email` (descending by creation date, then ascending by email)

**Rationale**: Consistent `sort` parameter with prefix notation is widely adopted (JSON:API, many REST frameworks).

**JUnit5 Validation**: `SortingRule.usesSortParameter()`

---

## Operational Standards

### 7. Content Negotiation

#### 7.1 Content Types

**MUST** support `application/json` for all endpoints:

```yaml
✅ COMPLIANT:
content:
  application/json:
    schema:
      $ref: '#/components/schemas/User'
```

**MAY** support additional formats (XML, Protocol Buffers, MessagePack) when justified.

**SHOULD** use `Accept` header for content negotiation rather than file extensions.

**Rationale**: JSON is the industry standard for REST APIs. Header-based negotiation is more RESTful than URI pollution with `.json` suffixes.

**JUnit5 Validation**: `ContentNegotiationRule.allEndpointsSupportJson()`

---

#### 7.2 Character Encoding

**MUST** use UTF-8 encoding for all text content:

```yaml
content:
  application/json:
    schema:
      ...
  # Implicitly UTF-8 per RFC 8259
```

**Rationale**: UTF-8 is the internet standard. Explicit `charset=utf-8` is redundant for JSON per RFC 8259.

---

### 8. Caching and Concurrency

#### 8.1 ETag Support

**SHOULD** include `ETag` headers for GET responses on cacheable resources:

```yaml
responses:
  '200':
    description: User profile
    headers:
      ETag:
        schema:
          type: string
        description: Entity tag for concurrency control
        example: '"33a64df551425fcc55e4d42a148795d9f25f89d4"'
    content:
      application/json:
        schema:
          $ref: '#/components/schemas/User'
```

**MUST** support `If-Match` and `If-None-Match` headers for conditional requests:

```yaml
parameters:
  - name: If-Match
    in: header
    schema:
      type: string
    description: Only modify if ETag matches (optimistic locking)

responses:
  '304':
    description: Not Modified (ETag matches If-None-Match)
  '412':
    description: Precondition Failed (ETag doesn't match If-Match)
```

**Rationale**: ETags enable HTTP caching and prevent lost updates via optimistic concurrency control.

**JUnit5 Validation**: `CachingRule.cacheableResourcesIncludeETag()`, `CachingRule.mutativeOperationsSupportIfMatch()`

---

#### 8.2 Cache-Control Headers

**SHOULD** include `Cache-Control` headers on GET responses:

```yaml
responses:
  '200':
    headers:
      Cache-Control:
        schema:
          type: string
        example: "max-age=3600, private"
```

**Guidance**:
- **Immutable resources**: `Cache-Control: max-age=31536000, immutable`
- **Private user data**: `Cache-Control: max-age=3600, private`
- **Public reference data**: `Cache-Control: max-age=86400, public`
- **No caching**: `Cache-Control: no-store`

**Rationale**: Explicit cache directives reduce server load and improve client performance.

**JUnit5 Validation**: `CachingRule.getResponsesIncludeCacheControl()`

---

## Security & Compliance

### 9. Authentication & Authorization

#### 9.1 Authentication Schemes

**MUST** require authentication for all endpoints by default:

```yaml
security:
  - bearerAuth: []  # Global security requirement

components:
  securitySchemes:
    bearerAuth:
      type: http
      scheme: bearer
      bearerFormat: JWT
```

**MAY** explicitly mark specific operations as publicly accessible:

```yaml
paths:
  /health:
    get:
      security: []  # Override: no authentication required
```

**SHOULD** use OAuth 2.0 or OpenID Connect for delegated authorization:

```yaml
components:
  securitySchemes:
    oauth2:
      type: oauth2
      flows:
        authorizationCode:
          authorizationUrl: https://auth.example.com/oauth/authorize
          tokenUrl: https://auth.example.com/oauth/token
          scopes:
            read:users: Read user information
            write:users: Modify user information
```

**MUST NOT** use HTTP Basic authentication over unencrypted connections.

**Rationale**: Default-secure prevents accidental exposure. OAuth 2.0 enables fine-grained scope-based authorization.

**JUnit5 Validation**: `SecurityRule.allEndpointsRequireAuthByDefault()`, `SecurityRule.noBasicAuthOverHttp()`

---

#### 9.2 HTTPS Enforcement

**MUST** serve all production APIs exclusively over HTTPS (TLS 1.2+):

```yaml
servers:
  - url: https://api.example.com/v1
    description: Production server

# ❌ VIOLATION:
servers:
  - url: http://api.example.com/v1  # Unencrypted
```

**Rationale**: HTTPS protects credentials, prevents man-in-the-middle attacks, and is required for HTTP/2 and modern browser features.

**JUnit5 Validation**: `SecurityRule.productionServersMustUseHttps()`

---

### 10. Rate Limiting

#### 10.1 Rate Limit Headers

**SHOULD** include rate limit information in response headers:

```yaml
responses:
  '200':
    headers:
      X-RateLimit-Limit:
        schema:
          type: integer
        description: Maximum requests per window
        example: 1000
      X-RateLimit-Remaining:
        schema:
          type: integer
        description: Requests remaining in current window
        example: 842
      X-RateLimit-Reset:
        schema:
          type: integer
        description: Unix timestamp when limit resets
        example: 1705939200
```

**MUST** return `429 Too Many Requests` when rate limit exceeded (see [3.2](#32-client-error-codes)).

**Rationale**: Proactive rate limit disclosure enables clients to implement backoff strategies before hitting limits.

**JUnit5 Validation**: `RateLimitRule.includesRateLimitHeaders()`, `RateLimitRule.uses429OnExceeded()`

---

### 11. CORS Configuration

**SHOULD** explicitly define CORS policy for browser-based clients:

```yaml
# Document expected CORS headers in API description
info:
  description: |
    ## CORS Policy
    This API supports CORS with the following configuration:
    - Allowed Origins: https://app.example.com
    - Allowed Methods: GET, POST, PUT, PATCH, DELETE
    - Allowed Headers: Authorization, Content-Type
    - Max Age: 86400 seconds
```

**MUST NOT** use wildcard (`*`) for `Access-Control-Allow-Origin` when credentials are supported.

**Rationale**: Explicit CORS configuration prevents unauthorized cross-origin access while enabling legitimate browser clients.

**JUnit5 Validation**: `CorsRule.noWildcardOriginWithCredentials()`

---

### 12. Sensitive Data Handling

**MUST NOT** include sensitive data in URLs (query parameters or path segments):

```yaml
❌ VIOLATION:
GET /users?apiKey=secret123  # API key in URL
GET /users?ssn=123-45-6789   # PII in URL

✅ COMPLIANT:
GET /users
Authorization: Bearer <token>  # Credentials in header
```

**SHOULD** mark sensitive response fields with OpenAPI vendor extensions:

```yaml
components:
  schemas:
    User:
      properties:
        email:
          type: string
          format: email
          x-sensitive: true  # Custom extension for tooling
```

**Rationale**: URLs are logged, cached, and visible in browser history. Headers provide secure credential transport.

**JUnit5 Validation**: `SecurityRule.noSensitiveDataInUrls()`

---

## Documentation Standards

### 13. OpenAPI Completeness

#### 13.1 Metadata Requirements

**MUST** include complete `info` object:

```yaml
openapi: 3.1.0
info:
  title: User Management API
  version: 1.2.0
  description: |
    Comprehensive API for managing user accounts, authentication, and profiles.

    ## Key Features
    - User CRUD operations
    - Role-based access control
    - OAuth 2.0 authentication

  contact:
    name: API Support Team
    email: api-support@example.com
    url: https://support.example.com/api

  license:
    name: Apache 2.0
    url: https://www.apache.org/licenses/LICENSE-2.0.html

  termsOfService: https://example.com/terms
```

**Rationale**: Complete metadata enables automated documentation generation and provides legal/support information.

**JUnit5 Validation**: `DocumentationRule.infoObjectComplete()`

---

#### 13.2 Operation Descriptions

**MUST** include `summary` and `description` for all operations:

```yaml
paths:
  /users/{userId}:
    get:
      summary: Retrieve user by ID
      description: |
        Fetches detailed user information including profile, roles, and metadata.

        ## Authorization
        Requires `read:users` scope or user must be accessing their own profile.

        ## Performance
        This endpoint is cached for 5 minutes with ETag support.
      operationId: getUserById
      tags:
        - Users
```

**SHOULD** include `operationId` for all operations (enables SDK method naming).

**Rationale**: Descriptions guide developers. `operationId` ensures generated SDK methods have meaningful names.

**JUnit5 Validation**: `DocumentationRule.allOperationsHaveDescriptions()`, `DocumentationRule.allOperationsHaveOperationId()`

---

#### 13.3 Examples

**SHOULD** include request/response examples for all operations:

```yaml
requestBody:
  content:
    application/json:
      schema:
        $ref: '#/components/schemas/UserCreateRequest'
      examples:
        admin:
          summary: Create admin user
          value:
            email: admin@example.com
            firstName: Jane
            lastName: Admin
            role: admin
        standard:
          summary: Create standard user
          value:
            email: user@example.com
            firstName: John
            lastName: Doe
            role: user

responses:
  '201':
    content:
      application/json:
        schema:
          $ref: '#/components/schemas/User'
        example:
          id: 550e8400-e29b-41d4-a716-446655440000
          email: admin@example.com
          firstName: Jane
          lastName: Admin
          role: admin
          createdAt: '2025-01-22T10:30:00Z'
```

**Rationale**: Examples accelerate integration by showing concrete usage patterns.

**JUnit5 Validation**: `DocumentationRule.allOperationsIncludeExamples()`

---

#### 13.4 Schema Descriptions

**MUST** include descriptions for all schema properties:

```yaml
components:
  schemas:
    User:
      type: object
      description: Represents a user account in the system
      required:
        - id
        - email
      properties:
        id:
          type: string
          format: uuid
          description: Unique user identifier (UUID v4)
          example: 550e8400-e29b-41d4-a716-446655440000
        email:
          type: string
          format: email
          description: User's email address (unique, used for login)
          example: user@example.com
        firstName:
          type: string
          minLength: 1
          maxLength: 50
          description: User's given name
          example: Jane
```

**Rationale**: Property-level descriptions generate inline documentation in SDKs and API explorers.

**JUnit5 Validation**: `DocumentationRule.allSchemaPropertiesHaveDescriptions()`

---

## Validation Framework

### 14. JUnit5 Extension Architecture

#### 14.1 Test Structure

The validation framework provides a fluent API for testing OpenAPI documents:

```java
import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

class ApiStandardsTest {

    private static final String OPENAPI_SPEC = "src/main/resources/openapi.yaml";

    @Test
    void shouldConformToStructuralStandards() {
        OpenApiStandards.from(OPENAPI_SPEC)
            .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
            .checkResourceNesting()
                .maximumDepth(3)
            .checkVersioning()
                .pathsMustIncludeVersion()
            .checkSchemas()
                .noInlineSchemas()
                .allSchemasNamed()
            .validate();
    }

    @Test
    void shouldConformToOperationalStandards() {
        OpenApiStandards.from(OPENAPI_SPEC)
            .checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .postCreationReturns201WithLocation()
                .putMustReplaceEntireResource()
                .deleteMustBeIdempotent()
            .checkStatusCodes()
                .successResponsesMustUse2xx()
                .use429ForRateLimiting()
            .checkErrorFormat()
                .allErrorResponsesUseStandardSchema()
            .checkPagination()
                .cursorPaginationIncludesNextCursor()
            .validate();
    }

    @Test
    void shouldConformToSecurityStandards() {
        OpenApiStandards.from(OPENAPI_SPEC)
            .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .productionServersMustUseHttps()
                .noBasicAuthOverHttp()
                .noSensitiveDataInUrls()
            .checkRateLimiting()
                .includesRateLimitHeaders()
                .uses429OnExceeded()
            .checkCors()
                .noWildcardOriginWithCredentials()
            .validate();
    }

    @Test
    void shouldConformToDocumentationStandards() {
        OpenApiStandards.from(OPENAPI_SPEC)
            .checkDocumentation()
                .infoObjectComplete()
                .allOperationsHaveDescriptions()
                .allOperationsHaveOperationId()
                .allOperationsIncludeExamples()
                .allSchemaPropertiesHaveDescriptions()
            .validate();
    }
}
```

---

#### 14.2 Violation Reporting

Test failures provide detailed violation reports:

```
❌ Structural Standards Violations

Rule: collectionsMustUsePluralNouns()
├─ /user (line 45)
│  └─ Collection resource uses singular noun 'user', should be 'users'
└─ /invoice (line 78)
   └─ Collection resource uses singular noun 'invoice', should be 'invoices'

Rule: pathSegmentsMustUseKebabCase()
├─ /userProfiles/{id} (line 52)
│  └─ Path segment 'userProfiles' uses camelCase, should be 'user-profiles'
└─ /invoice_items/{id} (line 89)
   └─ Path segment 'invoice_items' uses snake_case, should be 'invoice-items'

Rule: maximumDepth(3)
└─ /orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}/comments/{cId} (line 112)
   └─ Nesting depth of 5 exceeds maximum of 3

Found 5 violations across 3 rules.
```

---

#### 14.3 Customization and Overrides

**Exception Justification**: Document deviations from SHOULD rules:

```java
@Test
void customStandardsWithJustifiedExceptions() {
    OpenApiStandards.from(OPENAPI_SPEC)
        .checkResourceNesting()
            .maximumDepth(3)
            .exceptPath("/legacy/deep/nested/path")  // Documented exception
            .withJustification("Legacy endpoint, deprecated in v2")
        .validate();
}
```

**Custom Rules**: Extend the framework with organization-specific rules:

```java
OpenApiStandards.from(OPENAPI_SPEC)
    .checkCustom(spec -> {
        // Custom validation logic
        if (!spec.getInfo().getTitle().startsWith("Acme")) {
            throw new ValidationException("API title must start with 'Acme'");
        }
    })
    .validate();
```

---

### 15. Validation Levels

The framework supports graduated validation levels:

**Level 1: Document Structure**
- Valid OpenAPI 3.x syntax
- Required fields present
- Schema references resolve

**Level 2: Naming Conventions**
- Resource naming (plural nouns, kebab-case)
- Schema naming (global definitions)
- Operation IDs present

**Level 3: HTTP Semantics**
- Method safety and idempotency
- Status code appropriateness
- Header usage correctness

**Level 4: Documentation Quality**
- Descriptions present
- Examples provided
- Contact information complete

**Level 5: Security Compliance**
- Authentication required by default
- HTTPS enforcement
- No sensitive data in URLs

**Level 6: Cross-Endpoint Consistency**
- Uniform error formats
- Consistent pagination
- Standardized filtering/sorting

---

## Appendix: References

### Standards and Specifications

- [RFC 2119: Key words for use in RFCs to Indicate Requirement Levels](https://www.ietf.org/rfc/rfc2119.txt)
- [RFC 7231: HTTP/1.1 Semantics and Content](https://tools.ietf.org/html/rfc7231)
- [RFC 6902: JSON Patch](https://tools.ietf.org/html/rfc6902)
- [RFC 7396: JSON Merge Patch](https://tools.ietf.org/html/rfc7396)
- [RFC 8259: JSON Data Interchange Format](https://tools.ietf.org/html/rfc8259)
- [OpenAPI Specification 3.1.0](https://spec.openapis.org/oas/v3.1.0)

### Industry Guidelines

- [Atlassian REST API Design Guidelines](https://developer.atlassian.com/server/framework/atlassian-sdk/atlassian-rest-api-design-guidelines-version-1/)
- [Microsoft REST API Guidelines](https://github.com/microsoft/api-guidelines/blob/vNext/Guidelines.md)
- [Google API Design Guide](https://cloud.google.com/apis/design)
- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/)
- [Stripe API Design](https://stripe.com/docs/api)

### Best Practices Resources

- [OpenAPI Best Practices](https://learn.openapis.org/best-practices.html)
- [14 Best Practices to Write OpenAPI for Better API Consumption](https://www.apimatic.io/blog/2022/11/14-best-practices-to-write-openapi-for-better-api-consumption)
- [REST API Design Rulebook](https://www.oreilly.com/library/view/rest-api-design/9781449317904/) by Mark Masse

---

**Document History**

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2025-01-22 | Initial manifesto draft with balanced governance approach |

---

**License**: This manifesto is released under the [Unlicense](https://unlicense.org/) (Public Domain).
