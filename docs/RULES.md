# OpenAPI Standards — Complete Rule Reference

This is the authoritative catalog of all **81 validation rules** implemented in `oas-shift-left-core` (`StandardsBuilder`), aligned with the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md) and the **Inditex API Convention (`ApiConvention.INDITEX`)**.

All single-spec rule methods return `StandardsBuilder` directly for flat chaining (optional `.checkX()` category markers remain supported for readability). Call `.except("/path/*").withJustification("...")` immediately after a rule for a rule-scoped waiver, or `.exceptAll("/path/*").withJustification("...")` for an order-independent global waiver. Custom organization rules can also be registered via `.checkCustom(name, openApi -> ...)`.

**Verification Mode**:
- **Static**: 100% deterministically verifiable from the OpenAPI structure alone.
- **Heuristic**: Infers semantic intent from paths, descriptions, or naming patterns.

---

## 1. Structural & OWASP Schema Standards (23 Rules — `STR-*`)

### Resource Naming, Nesting & Versioning
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `STR-001` | `checkResourceNaming()` | `collectionsMustUsePluralNouns()` | MUST | Heuristic | Collection endpoints use plural nouns (e.g., `/v1/users`, not `/v1/user`). |
| `STR-002` | `checkResourceNaming()` | `pathSegmentsMustUseKebabCase()` | MUST | Static | Multi-word path segments use `kebab-case` (not `camelCase` or `snake_case`). |
| `STR-003` | `checkResourceNaming()` | `pathParametersUseCamelCase()` | SHOULD | Static | Path parameters use `camelCase` (e.g., `{userId}`, not `{user_id}`). |
| `STR-004` | `checkResourceNesting()` | `maximumDepth(int maxDepth)` | SHOULD NOT | Static | Limit resource nesting depth (recommended max: `3`). |
| `STR-005` | `checkVersioning()` | `pathsMustIncludeVersion()` *(alias: `checkVersioning()`)* | MUST | Static | API paths include a version segment (e.g., `/v1/...`). |
| `STR-006` | `checkVersioning()` | `infoVersionUsesSemVer()` | MUST | Static | `info.version` follows Semantic Versioning (`X.Y.Z`). |
| `STR-007` | *(compatibility)* | `detectBreakingChangesAgainst(...)` / `detectBreakingChanges()` | MUST NOT | Static | Detects breaking changes between two spec versions via `detectBreakingChangesAgainst(...)` or `validate(oldSpec)`. |

### Schema Modeling & OWASP Input Bounds
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `STR-008` | `checkSchema()` | `noInlineSchemas()` | MUST | Static | All complex schemas defined globally in `components/schemas` via `$ref`. |
| `STR-009` | `checkSchema()` | `allSchemasNamed()` | SHOULD | Heuristic | Component schemas use meaningful, non-generic names. |
| `STR-010` | `checkSchema()` | `schemaPropertiesUseCamelCase()` | SHOULD | Static | Schema property names use `camelCase`. |
| `STR-011` | `checkSchema()` | `schemasAvoidDtoSuffix()` | SHOULD | Static | Schema names do not end with `DTO`/`Dto` suffixes. |
| `STR-012` | `checkSchema()` | `stringsHaveMaxLength()` | SHOULD | Static | String properties and parameters define `maxLength` (mitigates OWASP resource exhaustion). |
| `STR-013` | `checkSchema()` | `numbersHaveMinMax()` | SHOULD | Static | Numeric properties define `minimum` and `maximum` bounds. |
| `STR-014` | `checkSchema()` | `arraysHaveMaxItems()` | SHOULD | Static | Array schemas and properties define `maxItems`. |
| `STR-015` | `checkSchema()` | `noEmptySchemas()` | MUST | Static | Component schemas and response headers do not use empty `{}` schemas. |
| `STR-016` | `checkSchema()` | `allParametersHaveSchema()` | MUST | Static | All parameters (path, query, header, cookie) define a typed schema or content. |
| `STR-017` | `checkSchema()` | `responsesHaveSchema()` | MUST | Static | All responses (except `204` and `304`) define a response schema. |
| `STR-018` | `checkSchema()` | `objectsDefineAdditionalProperties()` | SHOULD | Static | Object schemas explicitly set `additionalProperties: false`. |

### Query Parameter Conventions
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `STR-019` | `checkQueryParameter()` | `queryParametersFollowNamingConvention()` | SHOULD | Static | Query parameters consistently use `camelCase` or `snake_case`. |
| `STR-020` | `checkQueryParameter()` | `queryParametersUseCamelCase()` | SHOULD | Static | Query parameters strictly use `camelCase` (Inditex convention). |
| `STR-021` | `checkQueryParameter()` | `queryParametersHaveSchema()` | MUST | Static | Every query parameter defines a schema with an explicit type. |
| `STR-022` | `checkQueryParameter()` | `filteringParametersAreTyped()` | SHOULD | Heuristic | Date/time and boolean filter parameters use proper types/formats. |
| `STR-023` | `checkQueryParameter()` | `reservedParameterNamesFollowConvention()` | SHOULD | Static | Standard pagination/sorting params (`limit`, `offset`, `sort`, etc.) use expected types. |

---

## 2. Operational Standards (26 Rules — `OPS-*`)

### HTTP Methods & Status Codes
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `OPS-001` | `checkHttpMethods()` | `getMustBeSafeAndIdempotent()` | MUST | Heuristic | GET operations have no mutative path segments or side effects. |
| `OPS-002` | `checkHttpMethods()` | `getCannotHaveRequestBody()` | MUST NOT | Static | GET operations do not declare a `requestBody`. |
| `OPS-003` | `checkHttpMethods()` | `postCreationReturns201WithLocation()` | SHOULD | Heuristic | POST creation endpoints return `201 Created` with a `Location` header. |
| `OPS-004` | `checkHttpMethods()` | `putMustReplaceEntireResource()` | MUST | Heuristic | PUT operations represent full resource replacement. |
| `OPS-005` | `checkHttpMethods()` | `patchMustBePartialUpdate()` | MUST | Heuristic | PATCH operations represent partial resource updates. |
| `OPS-006` | `checkHttpMethods()` | `deleteMustBeIdempotent()` | MUST | Static | DELETE operations document consistent idempotent responses (`204`/`404`). |
| `OPS-007` | `checkStatusCodes()` | `successResponsesMustUse2xx()` | MUST | Static | Operations define at least one 2xx success status code. |
| `OPS-008` | `checkStatusCodes()` | `onlyStandardHttpStatusCodes()` | MUST | Static | Operations use only standard IANA HTTP status codes. |
| `OPS-009` | `checkStatusCodes()` | `statusCodesMatchHttpMethod()` | MUST | Static | Response status codes match HTTP method semantics (e.g., no `201`/`204` on `GET`). |
| `OPS-010` | `checkStatusCodes()` | `rateLimitMustIncludeRetryAfter()` | MUST | Static | `429 Too Many Requests` responses include a `Retry-After` header. |
| `OPS-011` | `checkStatusCodes()` | `serviceUnavailableMustIncludeRetryAfter()` | SHOULD | Static | `503 Service Unavailable` responses include a `Retry-After` header. |

### Error Format & Content Negotiation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `OPS-012` | `checkErrorFormat()` | `allErrorResponsesUseStandardSchema()` | SHOULD | Static | `4xx`/`5xx` responses (`application/problem+json` or `application/json`) reference a standard Error/Problem schema. |
| `OPS-013` | `checkErrorFormat()` | `validationErrorsIncludeFieldDetails()` | SHOULD | Static | `400`/`422` validation errors include field-level error details. |
| `OPS-014` | `checkContentNegotiation()` | `allEndpointsSupportJson()` | MUST | Static | `2xx` responses with content support `application/json`. |

### Pagination, Sorting, Caching & Deprecation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `OPS-015` | `checkPagination()` | `collectionsSupportPagination()` | SHOULD | Static | Collection GET endpoints define pagination query parameters. |
| `OPS-016` | `checkPagination()` | `limitHasMaximumValue([int maxAllowed])` | MUST | Static | Pagination `limit`/`pageSize` parameters enforce a maximum value (default `100`). |
| `OPS-017` | `checkPagination()` | `cursorPaginationIncludesNextCursor()` | SHOULD | Static | Cursor-based pagination responses include `nextCursor`. |
| `OPS-018` | `checkPagination()` | `offsetPaginationIncludesTotal()` | SHOULD | Static | Offset-based pagination responses include a total count. |
| `OPS-019` | `checkSorting()` | `usesSortParameter()` | SHOULD | Static | Collection sorting uses a `sort` query parameter. |
| `OPS-020` | `checkCaching()` | `getOperationsSpecifyCacheability()` | SHOULD | Static | GET responses include `Cache-Control` headers. |
| `OPS-021` | `checkCaching()` | `mutableOperationsPreventCaching()` | MUST | Static | POST/PUT/PATCH/DELETE responses prevent caching (`no-cache`/`no-store`). |
| `OPS-022` | `checkCaching()` | `conditionalRequestSupport()` | SHOULD | Static | GET responses support `ETag` or `Last-Modified` headers. |
| `OPS-023` | `checkCaching()` | `optimisticLockingSupport()` | SHOULD | Static | PUT/PATCH operations support `If-Match` headers. |
| `OPS-024` | `checkDeprecation()` | `deprecatedOperationsMustHaveSunsetHeader()` | MUST | Static | Deprecated operations include a `Sunset` header (RFC 8594). |
| `OPS-025` | `checkDeprecation()` | `deprecationHeaderIncluded()` | SHOULD | Static | Deprecated operations include a `Deprecation` header. |
| `OPS-026` | `checkDeprecation()` | `deprecatedOperationsShouldProvideAlternative()` | SHOULD | Heuristic | Deprecated operations document migration guidance or alternatives. |

---

## 3. Security & Rate Limiting Standards (12 Rules — `SEC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `SEC-001` | `checkSecurity()` | `allEndpointsRequireAuthByDefault()` | MUST | Static | Global or operation-level security requirements defined by default. |
| `SEC-002` | `checkSecurity()` | `noEmptyGlobalSecurity()` | MUST NOT | Static | Global `security` array does not contain empty `{}` objects. |
| `SEC-003` | `checkSecurity()` | `productionServersMustUseHttps()` | MUST | Static | Production server URLs use `https://`. |
| `SEC-004` | `checkSecurity()` | `noBasicAuthOverHttp()` | MUST NOT | Static | HTTP Basic authentication is not used with unencrypted `http://` servers. |
| `SEC-005` | `checkSecurity()` | `noSensitiveDataInUrls()` | MUST NOT | Heuristic | Credentials or PII (e.g., `apiKey`, `password`, `ssn`) are not placed in URLs. |
| `SEC-006` | `checkSecurity()` | `noInsecureOAuth2Flows()` | MUST NOT | Static | OAuth2 schemes do not use `implicit` or `password` (ROPC) flows. |
| `SEC-007` | `checkSecurity()` | `noLegacyAuthSchemes()` | MUST NOT | Static | Security schemes do not use legacy `negotiate` or OAuth 1.0 schemes. |
| `SEC-008` | `checkSecurity()` | `onlyIanaAuthSchemes()` | MUST | Static | HTTP security schemes use IANA-registered authentication schemes. |
| `SEC-009` | `checkSecurity()` | `oauth2ScopesAreDeclared()` | MUST | Static | All OAuth2 scopes referenced in `security` are declared in `securitySchemes`. |
| `SEC-010` | `checkRateLimiting()` | `includesRateLimitHeaders()` | SHOULD | Static | Responses include `RateLimit*` or `X-RateLimit-*` rate-limiting headers. |
| `SEC-011` | `checkRateLimiting()` | `uses429OnExceeded()` | MUST | Static | Operations define a `429` response with `Retry-After`. |
| `SEC-012` | `checkCors()` | `noWildcardOriginWithCredentials()` | MUST NOT | Static | `Access-Control-Allow-Origin: *` is not combined with `Access-Control-Allow-Credentials: true`. |

---

## 4. Documentation Standards (8 Rules — `DOC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `DOC-001` | `checkDocumentation()` | `infoObjectComplete()` | MUST | Static | `info` includes required metadata (`title`, `version`, `description`, `contact`, `license`). |
| `DOC-002` | `checkDocumentation()` | `allOperationsHaveDescriptions()` | MUST | Static | Every operation includes `summary` and `description`. |
| `DOC-003` | `checkDocumentation()` | `allOperationsHaveOperationId()` | SHOULD | Static | Every operation defines an `operationId` for SDK method naming. |
| `DOC-004` | `checkDocumentation()` | `allOperationsIncludeExamples()` | SHOULD | Static | Operations include request and/or response examples. |
| `DOC-005` | `checkDocumentation()` | `allSchemaPropertiesHaveDescriptions()` | MUST | Static | All schema properties include descriptions. |
| `DOC-006` | `checkDocumentation()` | `allParametersIncludeExamples()` | SHOULD | Static | All parameters in paths and components include examples. |
| `DOC-007` | `checkDocumentation()` | `allSchemaPropertiesIncludeExamples()` | SHOULD | Static | All primitive schema properties include examples. |
| `DOC-008` | `checkFiltering()` | `allFilterParametersDocumented()` | MUST | Static | Collection filter query parameters include descriptions. |

---

## 5. Advanced REST Patterns (12 Rules — `ADV-*`)

### Webhooks & Callbacks (2 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `ADV-001` | `checkWebhook()` | `webhookSecurityValidation()` | MUST | Static | Webhook endpoints require authentication. |
| `ADV-002` | `checkCallback()` | `callbackSchemaValidation()` | MUST | Static | Callback request/response bodies define explicit schemas. |

### HATEOAS / Hypermedia (3 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `ADV-003` | `checkHateoas()` | `includesLinkRelations()` | SHOULD | Static | Responses include `links` or `_links` properties. |
| `ADV-004` | `checkHateoas()` | `linksFollowRFC8288()` | SHOULD | Static | Link objects follow RFC 8288 (`rel`, `href`, standard/URI relations). |
| `ADV-005` | `checkHateoas()` | `paginationIncludesLinkRelations()` | SHOULD | Static | Paginated collections include navigation links (`self`, `first`, `last`, `next`, `prev`). |

### Idempotency (3 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `ADV-006` | `checkIdempotency()` | `mutationOperationsIncludeIdempotencyKey()` | SHOULD | Static | Mutation operations accept an `Idempotency-Key` / `X-Idempotency-Key` header. |
| `ADV-007` | `checkIdempotency()` | `idempotentOperationsDocumented()` | SHOULD | Heuristic | Operations document idempotent behavior and duplicate handling. |
| `ADV-008` | `checkIdempotency()` | `postCreationSupportsIdempotency()` | SHOULD | Static | POST creation endpoints support `Idempotency-Key` and `409 Conflict`. |

### Bulk Operations (4 Rules)
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `ADV-009` | `checkBulkOperations()` | `bulkOperationsSupported()` | SHOULD | Heuristic | Collections support bulk create/update/delete operations. |
| `ADV-010` | `checkBulkOperations()` | `bulkRequestsHaveLimits()` | MUST | Static | Bulk endpoints enforce maximum batch sizes (`maxItems`, `413 Payload Too Large`). |
| `ADV-011` | `checkBulkOperations()` | `bulkResponsesIncludeItemResults()` | SHOULD | Static | Bulk responses return per-item status/results. |
| `ADV-012` | `checkBulkOperations()` | `bulkOperationsSupportPartialSuccess()` | SHOULD | Static | Bulk endpoints document `207 Multi-Status` partial success behavior. |
