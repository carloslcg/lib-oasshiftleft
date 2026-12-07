# OpenAPI Standards — Complete Rule Reference

This is the authoritative catalog of all **59 validation rules** implemented in `openapi-standards-core` (`StandardsBuilder`), covering the [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md) plus extended Phase 5–6 REST patterns (webhooks, callbacks, HATEOAS, idempotency, and bulk operations).

All single-spec rules return `ExceptionalRule`, allowing path-based exceptions via `.except("/path/*").withJustification("...")`. Custom organization rules can also be registered via `.checkCustom(name, openApi -> ...)`.

---

## 1. Structural Standards (11 Rules)

| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkResourceNaming()` | `collectionsMustUsePluralNouns()` | MUST | Collection endpoints use plural nouns (e.g., `/users`, not `/user`). |
| `checkResourceNaming()` | `pathSegmentsMustUseKebabCase()` | MUST | Multi-word path segments use `kebab-case` (not `camelCase` or `snake_case`). |
| `checkResourceNesting()` | `maximumDepth(int maxDepth)` | SHOULD NOT | Limit resource nesting depth (recommended max: `3`). |
| `checkVersioning()` | *(registered directly by `checkVersioning()`)* | MUST | API paths include a version segment (e.g., `/v1/...`). |
| *(compatibility)* | `detectBreakingChanges()` | MUST NOT | Detects breaking changes between two spec versions via `validate(oldSpec)`. |
| `checkSchema()` | `noInlineSchemas()` | MUST | All schemas defined globally in `components/schemas` via `$ref`. |
| `checkSchema()` | `allSchemasNamed()` | MUST | Component schemas use meaningful, non-generic names. |
| `checkQueryParameter()` | `queryParametersFollowNamingConvention()` | SHOULD | Query parameters consistently use `camelCase` or `snake_case`. |
| `checkQueryParameter()` | `queryParametersHaveSchema()` | MUST | Every query parameter defines a schema with an explicit type. |
| `checkQueryParameter()` | `filteringParametersAreTyped()` | SHOULD | Date/time and boolean filter parameters use proper types/formats. |
| `checkQueryParameter()` | `reservedParameterNamesFollowConvention()` | SHOULD | Standard pagination/sorting params (`limit`, `offset`, `sort`, etc.) use expected types. |

---

## 2. Operational Standards (23 Rules)

### HTTP Methods & Status Codes
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkHttpMethods()` | `getMustBeSafeAndIdempotent()` | MUST | GET operations have no mutative path segments or side effects. |
| `checkHttpMethods()` | `getCannotHaveRequestBody()` | MUST NOT | GET operations do not declare a `requestBody`. |
| `checkHttpMethods()` | `postCreationReturns201WithLocation()` | SHOULD | POST creation endpoints return `201 Created` with a `Location` header. |
| `checkHttpMethods()` | `putMustReplaceEntireResource()` | MUST | PUT operations represent full resource replacement. |
| `checkHttpMethods()` | `patchMustBePartialUpdate()` | MUST | PATCH operations represent partial resource updates. |
| `checkHttpMethods()` | `deleteMustBeIdempotent()` | MUST | DELETE operations document consistent idempotent responses (`204`/`404`). |
| `checkStatusCodes()` | `rateLimitMustIncludeRetryAfter()` | MUST | `429 Too Many Requests` responses include a `Retry-After` header. |
| `checkStatusCodes()` | `serviceUnavailableMustIncludeRetryAfter()` | SHOULD | `503 Service Unavailable` responses include a `Retry-After` header. |

### Error Format & Content Negotiation
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkErrorFormat()` | `allErrorResponsesUseStandardSchema()` | MUST | `4xx`/`5xx` responses reference a standard `Error` schema. |
| `checkErrorFormat()` | `validationErrorsIncludeFieldDetails()` | MUST | `400`/`422` validation errors include field-level error details. |
| `checkContentNegotiation()` | `allEndpointsSupportJson()` | MUST | `2xx` responses with content support `application/json`. |

### Pagination, Sorting, Caching & Deprecation
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkPagination()` | `collectionsSupportPagination()` | SHOULD | Collection GET endpoints define pagination query parameters. |
| `checkPagination()` | `limitHasMaximumValue([int maxAllowed])` | MUST | Pagination `limit`/`pageSize` parameters enforce a maximum value (default `100`). |
| `checkPagination()` | `cursorPaginationIncludesNextCursor()` | SHOULD | Cursor-based pagination responses include `nextCursor`. |
| `checkPagination()` | `offsetPaginationIncludesTotal()` | SHOULD | Offset-based pagination responses include a total count. |
| `checkSorting()` | `usesSortParameter()` | SHOULD | Collection sorting uses a `sort` query parameter. |
| `checkCaching()` | `getOperationsSpecifyCacheability()` | SHOULD | GET responses include `Cache-Control` headers. |
| `checkCaching()` | `mutableOperationsPreventCaching()` | MUST | POST/PUT/PATCH/DELETE responses prevent caching (`no-cache`/`no-store`). |
| `checkCaching()` | `conditionalRequestSupport()` | SHOULD | GET responses support `ETag` or `Last-Modified` headers. |
| `checkCaching()` | `optimisticLockingSupport()` | SHOULD | PUT/PATCH operations support `If-Match` headers. |
| `checkDeprecation()` | `deprecatedOperationsMustHaveSunsetHeader()` | MUST | Deprecated operations include a `Sunset` header (RFC 8594). |
| `checkDeprecation()` | `deprecationHeaderIncluded()` | SHOULD | Deprecated operations include a `Deprecation` header. |
| `checkDeprecation()` | `deprecatedOperationsShouldProvideAlternative()` | SHOULD | Deprecated operations document migration guidance or alternatives. |

---

## 3. Security & Rate Limiting Standards (7 Rules)

| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkSecurity()` | `allEndpointsRequireAuthByDefault()` | MUST | Global or operation-level security requirements defined by default. |
| `checkSecurity()` | `productionServersMustUseHttps()` | MUST | Production server URLs use `https://`. |
| `checkSecurity()` | `noBasicAuthOverHttp()` | MUST NOT | HTTP Basic authentication is not used with unencrypted `http://` servers. |
| `checkSecurity()` | `noSensitiveDataInUrls()` | MUST NOT | Credentials or PII (e.g., `apiKey`, `password`, `ssn`) are not placed in URLs. |
| `checkRateLimiting()` | `includesRateLimitHeaders()` | SHOULD | Responses include `X-RateLimit-*` rate-limiting headers. |
| `checkRateLimiting()` | `uses429OnExceeded()` | MUST | Operations define a `429` response with `Retry-After`. |
| `checkCors()` | `noWildcardOriginWithCredentials()` | MUST NOT | `Access-Control-Allow-Origin: *` is not combined with `Access-Control-Allow-Credentials: true`. |

---

## 4. Documentation Standards (6 Rules)

| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkDocumentation()` | `infoObjectComplete()` | MUST | `info` includes required metadata (`title`, `version`, `description`, `contact`, `license`). |
| `checkDocumentation()` | `allOperationsHaveDescriptions()` | MUST | Every operation includes `summary` and `description`. |
| `checkDocumentation()` | `allOperationsHaveOperationId()` | SHOULD | Every operation defines an `operationId` for SDK method naming. |
| `checkDocumentation()` | `allOperationsIncludeExamples()` | SHOULD | Operations include request and/or response examples. |
| `checkDocumentation()` | `allSchemaPropertiesHaveDescriptions()` | MUST | All schema properties include descriptions. |
| `checkFiltering()` | `allFilterParametersDocumented()` | MUST | Collection filter query parameters include descriptions. |

---

## 5. Advanced REST Patterns (12 Rules)

### Webhooks & Callbacks (2 Rules)
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkWebhook()` | `webhookSecurityValidation()` | MUST | Webhook endpoints require authentication. |
| `checkCallback()` | `callbackSchemaValidation()` | MUST | Callback request/response bodies define explicit schemas. |

### HATEOAS / Hypermedia (3 Rules)
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkHateoas()` | `includesLinkRelations()` | SHOULD | Responses include `links` or `_links` properties. |
| `checkHateoas()` | `linksFollowRFC8288()` | SHOULD | Link objects follow RFC 8288 (`rel`, `href`, standard/URI relations). |
| `checkHateoas()` | `paginationIncludesLinkRelations()` | SHOULD | Paginated collections include navigation links (`self`, `first`, `last`, `next`, `prev`). |

### Idempotency (3 Rules)
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkIdempotency()` | `mutationOperationsIncludeIdempotencyKey()` | SHOULD | Mutation operations accept an `Idempotency-Key` / `X-Idempotency-Key` header. |
| `checkIdempotency()` | `idempotentOperationsDocumented()` | SHOULD | Operations document idempotent behavior and duplicate handling. |
| `checkIdempotency()` | `postCreationSupportsIdempotency()` | SHOULD | POST creation endpoints support `Idempotency-Key` and `409 Conflict`. |

### Bulk Operations (4 Rules)
| Grouping Method | Rule Method | Severity | Summary |
|-----------------|-------------|----------|---------|
| `checkBulkOperations()` | `bulkOperationsSupported()` | SHOULD | Collections support bulk create/update/delete operations. |
| `checkBulkOperations()` | `bulkRequestsHaveLimits()` | MUST | Bulk endpoints enforce maximum batch sizes (`maxItems`, `413 Payload Too Large`). |
| `checkBulkOperations()` | `bulkResponsesIncludeItemResults()` | SHOULD | Bulk responses return per-item status/results. |
| `checkBulkOperations()` | `bulkOperationsSupportPartialSuccess()` | SHOULD | Bulk endpoints document `207 Multi-Status` partial success behavior. |

---

## CLI Coverage

`openapi-standards-cli` (`ValidateCommand`) executes **40 core rules** by default across all categories and allows selectively disabling rules via `.openapi-standards.yaml` (`disabledRules`). See [`openapi-standards-cli/README.md`](../openapi-standards-cli/README.md) for CLI configuration details.
