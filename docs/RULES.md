# OpenAPI Standards Manifesto & Rule Reference

This document is the single source of truth for **all 90 validation rules** (`STR-*`, `OPS-*`, `SEC-*`, `DOC-*`, `ADV-*`) implemented in `oas-shift-left-core` (`StandardsBuilder`), aligned with OpenAPI 3.0.3 / 3.1, modern IETF RFCs (`RFC 9110`, `RFC 9457`, `RFC 8594`, `RFC 8288`), and the **Inditex API Convention (`ApiConvention.INDITEX`)**.

---

## Governance & Requirement Levels

Requirement keywords (`MUST`, `MUST NOT`, `SHOULD`, `SHOULD NOT`, `MAY`) follow [RFC 2119](https://www.rfc-editor.org/rfc/rfc2119):

- **`MUST` / `MUST NOT`**: Non-negotiable contract, security, and interoperability requirements.
- **`SHOULD` / `SHOULD NOT`**: Strong defaults. Deviations require an explicit waiver (`.except("/v1/path").withJustification("...")` or `@ValidateOas(except = ..., justification = ...)`) reviewed in pull requests.
- **Deprecation Policy**: Major API versions and deprecated endpoints MUST provide at least a **6-month deprecation window** communicated via `Deprecation` and `Sunset` (RFC 8594) headers before removal.
- **Verification Mode**:
  - **Static**: 100% deterministically verifiable from the OpenAPI structure alone.
  - **Heuristic**: Infers semantic intent from paths, descriptions, or naming patterns (see [Waivers & Heuristic Rules](GUIDE.md#waivers-heuristic-rules--wildcard-matching)).

### Profile Membership Summary

- **`INDITEX`** (`ApiConvention.INDITEX` / `useInditexConvention()` / `@ValidateOas` default / `all = true`): **60 rules** — Inditex REST API White Paper & Certification ruleset, OWASP input bounds, OAuth2 hardening, and documentation.
- **`MANIFESTO`** (`ApiConvention.MANIFESTO` / `useManifestoConvention()`): **30 rules** — vendor-neutral baseline profile from this Manifesto (29 shared with `INDITEX`, plus flexible `STR-019` query naming instead of strict Inditex `STR-020`).
- **`@ValidateOas` category flags**: `structural` (**7/29**), `operational` (**12/27**), `security` (**5/12**), `documentation` (**4/10**), `advanced` (**6/12**).
- **`Opt-in`**: Enabled explicitly via `StandardsBuilder` fluent methods.

---

## Local Scoring Formula & Grade Scale (`ValidationScore`)

`StandardsBuilder.score()` computes an in-process, Inditex-aligned early-warning score (`0.00–100.00`) across all registered rules in a single pass (`ValidationScore.java`):

```text
weightedBreaches = (mustErrors * 5.0) + shouldWarnings
deduction        = (weightedBreaches / totalRules) * 10.0
score            = round2(clamp(0.0, 100.0, 100.0 - deduction))
```

*(If `totalRules <= 0` or `mustErrors == 0 && shouldWarnings == 0`, the score is `100.0` / `Grade.A_PLUS`.)*

| Grade (`ValidationScore.Grade`) | Score Range | Meaning | Enum Ordering |
|---|---|---|---|
| `A+` (`Grade.A_PLUS`) | `100.0` | Excellent (zero errors and zero warnings) | Highest (`4`) |
| `A` (`Grade.A`) | `90.0 – 99.99` | Very Good | `3` |
| `B` (`Grade.B`) | `75.0 – 89.99` | Good | `2` |
| `C` (`Grade.C`) | `50.0 – 74.99` | Needs Improvement | `1` |
| `D` (`Grade.D`) | `< 50.0` | Poor | Lowest (`0`) |

`Grade` constants are ordered lowest-to-highest (`D < C < B < A < A_PLUS`), so `score.grade().isAtLeast(Grade.A)` and AssertJ `isGreaterThanOrEqualTo(Grade.A)` work intuitively. Compatibility rules (`STR-007`) are evaluated separately from `score()`.

---

## 1. Structural & OWASP Schema Standards (29 Rules — `STR-*`)

### Resource Naming, Nesting & Versioning
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `STR-001` | `checkResourceNaming()` | `collectionsMustUsePluralNouns()` | MUST | Heuristic | `INDITEX`, `MANIFESTO`, `structural` | Collection endpoints use plural nouns (e.g., `/v1/users`, not `/v1/user`). |
| `STR-002` | `checkResourceNaming()` | `pathSegmentsMustUseKebabCase()` | MUST | Static | `INDITEX`, `MANIFESTO`, `structural` | Multi-word path segments use `kebab-case` (not `camelCase` or `snake_case`). |
| `STR-003` | `checkResourceNaming()` | `pathParametersUseCamelCase()` | SHOULD | Static | `INDITEX` | Path parameters use `camelCase` (e.g., `{userId}`, not `{user_id}`). |
| `STR-004` | `checkResourceNesting()` | `maximumDepth(int maxDepth)` | SHOULD NOT | Static | `INDITEX`, `MANIFESTO`, `structural` | Limit resource nesting depth (recommended max: `3`). |
| `STR-005` | `checkVersioning()` | `pathsMustIncludeVersion()` *(alias: `checkVersioning()`)* | MUST | Static | `INDITEX`, `MANIFESTO`, `structural` | API paths (or `servers[].url` when `x-itx-generator` / `allowServerVersion` is active) include a version segment (e.g., `/v1/...`). |
| `STR-006` | `checkVersioning()` | `infoVersionUsesSemVer()` | MUST | Static | `INDITEX` | `info.version` follows Semantic Versioning (`X.Y.Z`). |
| `STR-007` | *(compatibility)* | `detectBreakingChangesAgainst(...)` / `detectBreakingChanges()` | MUST NOT | Static | Opt-in | Detects removed paths, operations, schemas, properties, newly required inputs, and changed types between spec versions. |

### Schema Modeling & OWASP Input Bounds
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `STR-008` | `checkSchema()` | `noInlineSchemas()` | MUST | Static | `INDITEX`, `MANIFESTO`, `structural` | All complex schemas defined globally in `components/schemas` via `$ref`. |
| `STR-009` | `checkSchema()` | `allSchemasNamed()` | SHOULD | Heuristic | `INDITEX`, `MANIFESTO`, `structural` | Component schemas use meaningful, non-generic names. |
| `STR-010` | `checkSchema()` | `schemaPropertiesUseCamelCase()` | SHOULD | Static | `INDITEX` | Schema property names use `camelCase`. |
| `STR-011` | `checkSchema()` | `schemasAvoidDtoSuffix()` | SHOULD | Static | `INDITEX` | Schema names do not end with `DTO`/`Dto` suffixes. |
| `STR-012` | `checkSchema()` | `stringsHaveMaxLength()` | SHOULD | Static | `INDITEX` | String properties and parameters define `maxLength` (mitigates OWASP API4 resource exhaustion). |
| `STR-013` | `checkSchema()` | `numbersHaveMinMax()` | SHOULD | Static | `INDITEX` | Numeric properties define `minimum` and `maximum` bounds. |
| `STR-014` | `checkSchema()` | `arraysHaveMaxItems()` | SHOULD | Static | `INDITEX` | Array schemas and properties define `maxItems`. |
| `STR-015` | `checkSchema()` | `noEmptySchemas()` | MUST | Static | `INDITEX` | Component schemas and response headers do not use empty `{}` schemas. |
| `STR-016` | `checkSchema()` | `allParametersHaveSchema()` | MUST | Static | `INDITEX` | All parameters (path, query, header, cookie) define a typed schema or content. |
| `STR-017` | `checkSchema()` | `responsesHaveSchema()` | MUST | Static | `INDITEX` | All responses (except `204` and `304`) define a response schema. |
| `STR-018` | `checkSchema()` | `objectsDefineAdditionalProperties()` | SHOULD | Static | `INDITEX` | Object schemas explicitly set `additionalProperties: false`. |
| `STR-024` | `checkPagination()` | `collectionResponsesWrapDataArray()` | SHOULD | Static | `INDITEX` | Collection `GET` 200 responses wrap items in an object under a `data` array property rather than returning a root-level array. |
| `STR-025` | `checkSchema()` | `booleanPropertiesUseIsPrefix()` | SHOULD | Static | `INDITEX` | Boolean schema properties use an `is` (or `has`/`can`/`should`) prefix (e.g., `isEnabled`). |
| `STR-026` | `checkSchema()` | `datePropertiesUseDateSuffix()` | SHOULD | Static | `INDITEX` | `date` and `date-time` string properties end with `Date` or `DateTime`/`At` suffixes. |
| `STR-027` | `checkSchema()` | `enumValuesUseUpperCase()` | SHOULD | Static | `INDITEX` | String `enum` values use `UPPER_SNAKE_CASE`. |
| `STR-028` | `checkSchema()` | `discriminatorsDefineMapping()` | MUST | Static | `INDITEX` | Polymorphic base schemas with `discriminator` define `mapping` and avoid `oneOf`/`anyOf` on the base schema. |

Reference OWASP-bounded schema (satisfies `STR-008`–`STR-018`, `STR-025`–`STR-027`, `DOC-005`, `DOC-007`):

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

### Query Parameter Conventions
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `STR-019` | `checkQueryParameter()` | `queryParametersFollowNamingConvention()` | SHOULD | Static | `MANIFESTO` | Query parameters consistently use `camelCase` or `snake_case`. |
| `STR-020` | `checkQueryParameter()` | `queryParametersUseCamelCase()` | SHOULD | Static | `INDITEX` | Query parameters strictly use `camelCase` (Inditex convention). |
| `STR-021` | `checkQueryParameter()` | `queryParametersHaveSchema()` | MUST | Static | `INDITEX`, `MANIFESTO`, `structural` | Every query parameter defines a schema with an explicit type. |
| `STR-022` | `checkQueryParameter()` | `filteringParametersAreTyped()` | SHOULD | Heuristic | Opt-in | Date/time and boolean filter parameters use proper types/formats. |
| `STR-023` | `checkQueryParameter()` | `reservedParameterNamesFollowConvention()` | SHOULD | Static | Opt-in | Standard pagination/sorting params (`limit`, `offset`, `sort`, etc.) use expected types. |
| `STR-029` | `checkQueryParameter()` | `queryParametersAreOptionalWithDefaults()` | SHOULD | Static | `INDITEX` | Query parameters are optional (`required: false`) and scalar query parameters define a `default`. |

---

## 2. Operational Standards (27 Rules — `OPS-*`)

### HTTP Methods & Status Codes
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `OPS-001` | `checkHttpMethods()` | `getMustBeSafeAndIdempotent()` | MUST | Heuristic | `INDITEX`, `MANIFESTO`, `operational` | GET operations have no mutative path segments or side effects. |
| `OPS-002` | `checkHttpMethods()` | `getCannotHaveRequestBody()` | MUST NOT | Static | `INDITEX`, `MANIFESTO`, `operational` | GET operations do not declare a `requestBody`. |
| `OPS-003` | `checkHttpMethods()` | `postCreationReturns201WithLocation()` | SHOULD | Heuristic | `INDITEX`, `MANIFESTO`, `operational` | POST creation endpoints return `201 Created` with a `Location` header. |
| `OPS-004` | `checkHttpMethods()` | `putMustReplaceEntireResource()` | MUST | Heuristic | `INDITEX`, `MANIFESTO`, `operational` | PUT operations represent full resource replacement. |
| `OPS-005` | `checkHttpMethods()` | `patchMustBePartialUpdate()` | MUST | Heuristic | `INDITEX`, `MANIFESTO`, `operational` | PATCH operations represent partial resource updates. |
| `OPS-006` | `checkHttpMethods()` | `deleteMustBeIdempotent()` | MUST | Static | `INDITEX`, `MANIFESTO`, `operational` | DELETE operations document consistent idempotent responses (`204`/`404`). |
| `OPS-007` | `checkStatusCodes()` | `successResponsesMustUse2xx()` | MUST | Static | `INDITEX`, `MANIFESTO`, `operational` | Operations define at least one 2xx success status code. |
| `OPS-008` | `checkStatusCodes()` | `onlyStandardHttpStatusCodes()` | MUST | Static | `INDITEX` | Operations use only standard IANA HTTP status codes. |
| `OPS-009` | `checkStatusCodes()` | `statusCodesMatchHttpMethod()` | MUST | Static | `INDITEX` | Response status codes match HTTP method semantics (e.g., no `201`/`204` on `GET`). |
| `OPS-010` | `checkStatusCodes()` | `rateLimitMustIncludeRetryAfter()` | MUST | Static | `INDITEX`, `MANIFESTO`, `operational` | `429 Too Many Requests` responses include a `Retry-After` header. |
| `OPS-011` | `checkStatusCodes()` | `serviceUnavailableMustIncludeRetryAfter()` | SHOULD | Static | `INDITEX`, `MANIFESTO`, `operational` | `503 Service Unavailable` responses include a `Retry-After` header. |
| `OPS-027` | `checkStatusCodes()` | `operationsDefineMandatoryErrorResponses()` | SHOULD | Static | `INDITEX` | Operations define mandatory error responses (`400` when params/body exist, `401`+`403` when secured, `404` when path params exist). |

### Error Format & Content Negotiation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `OPS-012` | `checkErrorFormat()` | `allErrorResponsesUseStandardSchema()` | SHOULD | Static | `INDITEX`, `MANIFESTO` | `4xx`/`5xx` responses (`application/problem+json` per RFC 9457 or `application/json`) reference a standard Error/Problem schema. |
| `OPS-013` | `checkErrorFormat()` | `validationErrorsIncludeFieldDetails()` | SHOULD | Static | `INDITEX`, `MANIFESTO`, `operational` | `400`/`422` validation errors include field-level error details. |
| `OPS-014` | `checkContentNegotiation()` | `allEndpointsSupportJson()` | MUST | Static | `INDITEX`, `MANIFESTO`, `operational` | `2xx` responses with content support `application/json`. |

### Pagination, Sorting, Caching & Deprecation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `OPS-015` | `checkPagination()` | `collectionsSupportPagination()` | SHOULD | Static | `INDITEX`, `MANIFESTO`, `operational` | Collection GET endpoints define pagination query parameters. |
| `OPS-016` | `checkPagination()` | `limitHasMaximumValue([int maxAllowed])` | MUST | Static | `INDITEX` | Pagination `limit`/`pageSize` parameters enforce a maximum value (default `100`). |
| `OPS-017` | `checkPagination()` | `cursorPaginationIncludesNextCursor()` | SHOULD | Static | Opt-in | Cursor-based pagination responses include `nextCursor`. |
| `OPS-018` | `checkPagination()` | `offsetPaginationIncludesTotal()` | SHOULD | Static | Opt-in | Offset-based pagination responses include a total count. |
| `OPS-019` | `checkSorting()` | `usesSortParameter()` | SHOULD | Static | Opt-in | Collection sorting uses a `sort` query parameter. |
| `OPS-020` | `checkCaching()` | `getOperationsSpecifyCacheability()` | SHOULD | Static | Opt-in | GET responses include `Cache-Control` headers. |
| `OPS-021` | `checkCaching()` | `mutableOperationsPreventCaching()` | MUST | Static | Opt-in | POST/PUT/PATCH/DELETE responses prevent caching (`no-cache`/`no-store`). |
| `OPS-022` | `checkCaching()` | `conditionalRequestSupport()` | SHOULD | Static | Opt-in | GET responses support `ETag` or `Last-Modified` headers. |
| `OPS-023` | `checkCaching()` | `optimisticLockingSupport()` | SHOULD | Static | Opt-in | PUT/PATCH operations support `If-Match` headers. |
| `OPS-024` | `checkDeprecation()` | `deprecatedOperationsMustHaveSunsetHeader()` | MUST | Static | Opt-in | Deprecated operations include a `Sunset` header (RFC 8594). |
| `OPS-025` | `checkDeprecation()` | `deprecationHeaderIncluded()` | SHOULD | Static | Opt-in | Deprecated operations include a `Deprecation` header. |
| `OPS-026` | `checkDeprecation()` | `deprecatedOperationsShouldProvideAlternative()` | SHOULD | Heuristic | Opt-in | Deprecated operations document migration guidance or alternatives. |

---

## 3. Security & Rate Limiting Standards (12 Rules — `SEC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `SEC-001` | `checkSecurity()` | `allEndpointsRequireAuthByDefault()` | MUST | Static | `INDITEX`, `MANIFESTO`, `security` | Global or operation-level security requirements defined by default (disallows unwaived `security: []` overrides). |
| `SEC-002` | `checkSecurity()` | `noEmptyGlobalSecurity()` | MUST NOT | Static | `INDITEX` | Global `security` array does not contain empty `{}` objects. |
| `SEC-003` | `checkSecurity()` | `productionServersMustUseHttps()` | MUST | Static | `INDITEX`, `MANIFESTO`, `security` | Production server URLs use `https://`. |
| `SEC-004` | `checkSecurity()` | `noBasicAuthOverHttp()` | MUST NOT | Static | `INDITEX`, `MANIFESTO`, `security` | HTTP Basic authentication is not used with unencrypted `http://` servers. |
| `SEC-005` | `checkSecurity()` | `noSensitiveDataInUrls()` | MUST NOT | Heuristic | `INDITEX`, `MANIFESTO`, `security` | Credentials or PII (e.g., `apiKey`, `password`, `ssn`) are not placed in URLs. |
| `SEC-006` | `checkSecurity()` | `noInsecureOAuth2Flows()` | MUST NOT | Static | `INDITEX` | OAuth2 schemes do not use `implicit` or `password` (ROPC) flows. |
| `SEC-007` | `checkSecurity()` | `noLegacyAuthSchemes()` | MUST NOT | Static | `INDITEX` | Security schemes do not use legacy `negotiate` or OAuth 1.0 schemes. |
| `SEC-008` | `checkSecurity()` | `onlyIanaAuthSchemes()` | MUST | Static | `INDITEX` | HTTP security schemes use IANA-registered authentication schemes. |
| `SEC-009` | `checkSecurity()` | `oauth2ScopesAreDeclared()` | MUST | Static | `INDITEX` | All OAuth2 scopes referenced in `security` are declared in `securitySchemes`. |
| `SEC-010` | `checkRateLimiting()` | `includesRateLimitHeaders()` | SHOULD | Static | Opt-in | Responses include `RateLimit*` or `X-RateLimit-*` rate-limiting headers. |
| `SEC-011` | `checkRateLimiting()` | `uses429OnExceeded()` | MUST | Static | Opt-in | Operations define a `429` response with `Retry-After`. |
| `SEC-012` | `checkCors()` | `noWildcardOriginWithCredentials()` | MUST NOT | Static | `INDITEX`, `MANIFESTO`, `security` | `Access-Control-Allow-Origin: *` is not combined with `Access-Control-Allow-Credentials: true`. |

---

## 4. Documentation Standards (10 Rules — `DOC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `DOC-001` | `checkDocumentation()` | `infoObjectComplete()` | MUST | Static | `INDITEX`, `MANIFESTO`, `documentation` | `info` includes required metadata (`title`, `version`, `description`, `contact`, `license`). |
| `DOC-002` | `checkDocumentation()` | `allOperationsHaveDescriptions()` | MUST | Static | `INDITEX`, `MANIFESTO`, `documentation` | Every operation includes `summary` and `description`. |
| `DOC-003` | `checkDocumentation()` | `allOperationsHaveOperationId()` | SHOULD | Static | `INDITEX`, `MANIFESTO`, `documentation` | Every operation defines an `operationId` for SDK method naming. |
| `DOC-004` | `checkDocumentation()` | `allOperationsIncludeExamples()` | SHOULD | Static | Opt-in | Operations include request and/or response examples. |
| `DOC-005` | `checkDocumentation()` | `allSchemaPropertiesHaveDescriptions()` | MUST | Static | `INDITEX`, `MANIFESTO`, `documentation` | All schema properties include descriptions. |
| `DOC-006` | `checkDocumentation()` | `allParametersIncludeExamples()` | SHOULD | Static | `INDITEX` | All parameters in paths and components include non-blank examples. |
| `DOC-007` | `checkDocumentation()` | `allSchemaPropertiesIncludeExamples()` | SHOULD | Static | `INDITEX` | All primitive schema properties include non-blank examples. |
| `DOC-008` | `checkFiltering()` | `allFilterParametersDocumented()` | MUST | Static | Opt-in | Collection filter query parameters include descriptions. |
| `DOC-009` | `checkDocumentation()` | `operationIdsFollowCanonicalNaming()` | SHOULD | Static | `INDITEX` | `operationId` values use `camelCase` and avoid transport/version suffixes (`Post`, `Rest`, `Api`, `V1`). |
| `DOC-010` | `checkDocumentation()` | `tagsAreDeclaredAndPascalCase()` | SHOULD | Static | `INDITEX` | Global `tags` use `PascalCase` with descriptions and all operation `tags` are declared globally. |

---

## 5. Advanced REST Patterns (12 Rules — `ADV-*`)

### Webhooks & Callbacks (2 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `ADV-001` | `checkWebhook()` | `webhookSecurityValidation()` | MUST | Static | `advanced` | Webhook endpoints require authentication. |
| `ADV-002` | `checkCallback()` | `callbackSchemaValidation()` | MUST | Static | `advanced` | Callback request/response bodies define explicit schemas. |

### HATEOAS / Hypermedia (3 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `ADV-003` | `checkHateoas()` | `includesLinkRelations()` | SHOULD | Static | `advanced` | Responses include `links` or `_links` properties. |
| `ADV-004` | `checkHateoas()` | `linksFollowRFC8288()` | SHOULD | Static | `advanced` | Link objects follow RFC 8288 (`rel`, `href`, standard/URI relations). |
| `ADV-005` | `checkHateoas()` | `paginationIncludesLinkRelations()` | SHOULD | Static | Opt-in | Paginated collections include navigation links (`self`, `first`, `last`, `next`, `prev`). |

### Idempotency (3 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `ADV-006` | `checkIdempotency()` | `mutationOperationsIncludeIdempotencyKey()` | SHOULD | Static | `advanced` | Mutation operations accept an `Idempotency-Key` / `X-Idempotency-Key` header. |
| `ADV-007` | `checkIdempotency()` | `idempotentOperationsDocumented()` | SHOULD | Heuristic | Opt-in | Operations document idempotent behavior and duplicate handling. |
| `ADV-008` | `checkIdempotency()` | `postCreationSupportsIdempotency()` | SHOULD | Static | Opt-in | POST creation endpoints support `Idempotency-Key` and `409 Conflict`. |

### Bulk Operations (4 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Profiles | Summary |
|---------|-----------------|-------------|----------|------|----------|---------|
| `ADV-009` | `checkBulkOperations()` | `bulkOperationsSupported()` | SHOULD | Heuristic | Opt-in | Collections support bulk create/update/delete operations. |
| `ADV-010` | `checkBulkOperations()` | `bulkRequestsHaveLimits()` | MUST | Static | `advanced` | Bulk endpoints enforce maximum batch sizes (`maxItems`, `413 Payload Too Large`). |
| `ADV-011` | `checkBulkOperations()` | `bulkResponsesIncludeItemResults()` | SHOULD | Static | Opt-in | Bulk responses return per-item status/results. |
| `ADV-012` | `checkBulkOperations()` | `bulkOperationsSupportPartialSuccess()` | SHOULD | Static | Opt-in | Bulk endpoints document `207 Multi-Status` partial success behavior. |

---

## References & Complete Example Specs

- **CI-Verified Specs in This Repo**: [`petstore-api.yaml`](../code/oas-shift-left-examples/src/test/resources/petstore-api.yaml) (`Grade A+` under `ApiConvention.INDITEX`) · [`ecommerce-api-complete.yaml`](../code/oas-shift-left-examples/src/test/resources/ecommerce-api-complete.yaml) (OAuth2, pagination, caching, webhooks, callbacks)
- **Specifications & RFCs**: [OpenAPI 3.1.0](https://spec.openapis.org/oas/v3.1.0) · [RFC 2119](https://www.rfc-editor.org/rfc/rfc2119) · [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110) · [RFC 9457: Problem Details](https://www.rfc-editor.org/rfc/rfc9457) · [RFC 8288: Web Linking](https://www.rfc-editor.org/rfc/rfc8288) · [RFC 8594: Sunset Header](https://www.rfc-editor.org/rfc/rfc8594) · [RFC 6902: JSON Patch](https://www.rfc-editor.org/rfc/rfc6902) · [RFC 7396: JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396) · [RFC 8259: JSON](https://www.rfc-editor.org/rfc/rfc8259)
- **Industry Guidelines**: [Inditex API Scoring Suite](https://inditextech.github.io/api-scoring-doc/scoring-system/rulesets/) · [Microsoft REST API Guidelines](https://github.com/microsoft/api-guidelines) · [Google API Design Guide](https://cloud.google.com/apis/design) · [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/) · [Stripe API Reference](https://docs.stripe.com/api)
