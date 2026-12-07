# OpenAPI Standards — Complete Rule Reference

This is the authoritative catalog of all **60 validation rules** implemented in `openapi-standards-core` (`StandardsBuilder`), aligned with the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md).

All single-spec rules return `ExceptionalRule`, allowing path-based exceptions via `.except("/path/*").withJustification("...")`. Custom organization rules can also be registered via `.checkCustom(name, openApi -> ...)`.

**Verification Mode**:
- **Static**: 100% deterministically verifiable from the OpenAPI structure alone.
- **Heuristic**: Infers semantic intent from paths, descriptions, or naming patterns.

---

## 1. Structural Standards (11 Rules — `STR-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `STR-001` | `checkResourceNaming()` | `collectionsMustUsePluralNouns()` | MUST | Heuristic | Collection endpoints use plural nouns (e.g., `/v1/users`, not `/v1/user`). |
| `STR-002` | `checkResourceNaming()` | `pathSegmentsMustUseKebabCase()` | MUST | Static | Multi-word path segments use `kebab-case` (not `camelCase` or `snake_case`). |
| `STR-003` | `checkResourceNesting()` | `maximumDepth(int maxDepth)` | SHOULD NOT | Static | Limit resource nesting depth (recommended max: `3`). |
| `STR-004` | `checkVersioning()` | `checkVersioning()` | MUST | Static | API paths include a version segment (e.g., `/v1/...`). |
| `STR-005` | *(compatibility)* | `detectBreakingChanges()` | MUST NOT | Static | Detects breaking changes between two spec versions via `validate(oldSpec)`. |
| `STR-006` | `checkSchema()` | `noInlineSchemas()` | MUST | Static | All complex schemas defined globally in `components/schemas` via `$ref`. |
| `STR-007` | `checkSchema()` | `allSchemasNamed()` | MUST | Heuristic | Component schemas use meaningful, non-generic names. |
| `STR-008` | `checkQueryParameter()` | `queryParametersFollowNamingConvention()` | SHOULD | Static | Query parameters consistently use `camelCase` or `snake_case`. |
| `STR-009` | `checkQueryParameter()` | `queryParametersHaveSchema()` | MUST | Static | Every query parameter defines a schema with an explicit type. |
| `STR-010` | `checkQueryParameter()` | `filteringParametersAreTyped()` | SHOULD | Heuristic | Date/time and boolean filter parameters use proper types/formats. |
| `STR-011` | `checkQueryParameter()` | `reservedParameterNamesFollowConvention()` | SHOULD | Static | Standard pagination/sorting params (`limit`, `offset`, `sort`, etc.) use expected types. |

---

## 2. Operational Standards (24 Rules — `OPS-*`)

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
| `OPS-008` | `checkStatusCodes()` | `rateLimitMustIncludeRetryAfter()` | MUST | Static | `429 Too Many Requests` responses include a `Retry-After` header. |
| `OPS-009` | `checkStatusCodes()` | `serviceUnavailableMustIncludeRetryAfter()` | SHOULD | Static | `503 Service Unavailable` responses include a `Retry-After` header. |

### Error Format & Content Negotiation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `OPS-010` | `checkErrorFormat()` | `allErrorResponsesUseStandardSchema()` | SHOULD | Static | `4xx`/`5xx` responses (`application/problem+json` or `application/json`) reference a standard Error/Problem schema. |
| `OPS-011` | `checkErrorFormat()` | `validationErrorsIncludeFieldDetails()` | SHOULD | Static | `400`/`422` validation errors include field-level error details. |
| `OPS-012` | `checkContentNegotiation()` | `allEndpointsSupportJson()` | MUST | Static | `2xx` responses with content support `application/json`. |

### Pagination, Sorting, Caching & Deprecation
| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `OPS-013` | `checkPagination()` | `collectionsSupportPagination()` | SHOULD | Static | Collection GET endpoints define pagination query parameters. |
| `OPS-014` | `checkPagination()` | `limitHasMaximumValue([int maxAllowed])` | MUST | Static | Pagination `limit`/`pageSize` parameters enforce a maximum value (default `100`). |
| `OPS-015` | `checkPagination()` | `cursorPaginationIncludesNextCursor()` | SHOULD | Static | Cursor-based pagination responses include `nextCursor`. |
| `OPS-016` | `checkPagination()` | `offsetPaginationIncludesTotal()` | SHOULD | Static | Offset-based pagination responses include a total count. |
| `OPS-017` | `checkSorting()` | `usesSortParameter()` | SHOULD | Static | Collection sorting uses a `sort` query parameter. |
| `OPS-018` | `checkCaching()` | `getOperationsSpecifyCacheability()` | SHOULD | Static | GET responses include `Cache-Control` headers. |
| `OPS-019` | `checkCaching()` | `mutableOperationsPreventCaching()` | MUST | Static | POST/PUT/PATCH/DELETE responses prevent caching (`no-cache`/`no-store`). |
| `OPS-020` | `checkCaching()` | `conditionalRequestSupport()` | SHOULD | Static | GET responses support `ETag` or `Last-Modified` headers. |
| `OPS-021` | `checkCaching()` | `optimisticLockingSupport()` | SHOULD | Static | PUT/PATCH operations support `If-Match` headers. |
| `OPS-022` | `checkDeprecation()` | `deprecatedOperationsMustHaveSunsetHeader()` | MUST | Static | Deprecated operations include a `Sunset` header (RFC 8594). |
| `OPS-023` | `checkDeprecation()` | `deprecationHeaderIncluded()` | SHOULD | Static | Deprecated operations include a `Deprecation` header. |
| `OPS-024` | `checkDeprecation()` | `deprecatedOperationsShouldProvideAlternative()` | SHOULD | Heuristic | Deprecated operations document migration guidance or alternatives. |

---

## 3. Security & Rate Limiting Standards (7 Rules — `SEC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `SEC-001` | `checkSecurity()` | `allEndpointsRequireAuthByDefault()` | MUST | Static | Global or operation-level security requirements defined by default. |
| `SEC-002` | `checkSecurity()` | `productionServersMustUseHttps()` | MUST | Static | Production server URLs use `https://`. |
| `SEC-003` | `checkSecurity()` | `noBasicAuthOverHttp()` | MUST NOT | Static | HTTP Basic authentication is not used with unencrypted `http://` servers. |
| `SEC-004` | `checkSecurity()` | `noSensitiveDataInUrls()` | MUST NOT | Heuristic | Credentials or PII (e.g., `apiKey`, `password`, `ssn`) are not placed in URLs. |
| `SEC-005` | `checkRateLimiting()` | `includesRateLimitHeaders()` | SHOULD | Static | Responses include `RateLimit*` or `X-RateLimit-*` rate-limiting headers. |
| `SEC-006` | `checkRateLimiting()` | `uses429OnExceeded()` | MUST | Static | Operations define a `429` response with `Retry-After`. |
| `SEC-007` | `checkCors()` | `noWildcardOriginWithCredentials()` | MUST NOT | Static | `Access-Control-Allow-Origin: *` is not combined with `Access-Control-Allow-Credentials: true`. |

---

## 4. Documentation Standards (6 Rules — `DOC-*`)

| Rule ID | Grouping Method | Rule Method | Severity | Mode | Summary |
|---------|-----------------|-------------|----------|------|---------|
| `DOC-001` | `checkDocumentation()` | `infoObjectComplete()` | MUST | Static | `info` includes required metadata (`title`, `version`, `description`, `contact`, `license`). |
| `DOC-002` | `checkDocumentation()` | `allOperationsHaveDescriptions()` | MUST | Static | Every operation includes `summary` and `description`. |
| `DOC-003` | `checkDocumentation()` | `allOperationsHaveOperationId()` | SHOULD | Static | Every operation defines an `operationId` for SDK method naming. |
| `DOC-004` | `checkDocumentation()` | `allOperationsIncludeExamples()` | SHOULD | Static | Operations include request and/or response examples. |
| `DOC-005` | `checkDocumentation()` | `allSchemaPropertiesHaveDescriptions()` | MUST | Static | All schema properties include descriptions. |
| `DOC-006` | `checkFiltering()` | `allFilterParametersDocumented()` | MUST | Static | Collection filter query parameters include descriptions. |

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
