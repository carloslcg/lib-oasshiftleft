package com.inditex.oas.shift.left.standards;

import com.inditex.oas.shift.left.parser.OasParser;
import com.inditex.oas.shift.left.rules.*;
import com.inditex.oas.shift.left.violations.OasValidationException;
import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Fluent builder for accumulating and executing OpenAPI validation rules. */
public final class StandardsBuilder {

    private final ValidationContext context;
    private final String specSource;
    private final List<CompatibilityRule> compatibilityRules = new ArrayList<>();
    private ValidationRule lastRule;
    private OpenAPI baselineSpec;

    public StandardsBuilder(OpenAPI spec) {
        this(spec, null);
    }

    public StandardsBuilder(OpenAPI spec, String specSource) {
        this.context = new ValidationContext(spec);
        this.specSource = specSource;
    }

    /** Returns the parsed OpenAPI specification bound to this builder. */
    public OpenAPI getSpec() {
        return context.getSpec();
    }

    /** Returns the display source of the specification (path, resource, or URL), if known. */
    public String getSpecSource() {
        return specSource;
    }

    private StandardsBuilder register(ValidationRule rule) {
        context.addRule(rule);
        this.lastRule = rule;
        return this;
    }

    /** Fluent grouping marker for resource naming rules (does not register rules by itself). */
    public StandardsBuilder checkResourceNaming() {
        return this;
    }

    /** Fluent grouping marker for resource nesting rules (does not register rules by itself). */
    public StandardsBuilder checkResourceNesting() {
        return this;
    }

    /** Fluent grouping marker for security rules (does not register rules by itself). */
    public StandardsBuilder checkSecurity() {
        return this;
    }

    /** Fluent grouping marker for documentation rules (does not register rules by itself). */
    public StandardsBuilder checkDocumentation() {
        return this;
    }

    /** Rule: Paths must include an API version prefix (e.g., {@code /v1/...}). */
    public StandardsBuilder pathsMustIncludeVersion() {
        return register(new VersioningRules.PathsMustIncludeVersionRule());
    }

    /**
     * Rule: Paths must include an API version prefix (or allow version segment in {@code
     * servers[].url} when {@code allowServerVersion} is {@code true}).
     */
    public StandardsBuilder pathsMustIncludeVersion(boolean allowServerVersion) {
        return register(new VersioningRules.PathsMustIncludeVersionRule(allowServerVersion));
    }

    /** Alias for {@link #pathsMustIncludeVersion()}. */
    public StandardsBuilder checkVersioning() {
        return pathsMustIncludeVersion();
    }

    /** Rule: Detect breaking changes between two versions of an OpenAPI specification. */
    public StandardsBuilder detectBreakingChanges() {
        this.lastRule = null;
        compatibilityRules.add(new VersioningRules.BreakingChangeRule());
        return this;
    }

    /** Rule: Detect breaking changes against a previous {@link OpenAPI} baseline. */
    public StandardsBuilder detectBreakingChangesAgainst(OpenAPI oldSpec) {
        this.baselineSpec = Objects.requireNonNull(oldSpec, "Baseline OpenAPI spec cannot be null");
        return detectBreakingChanges();
    }

    /** Rule: Detect breaking changes against a previous specification file path. */
    public StandardsBuilder detectBreakingChangesAgainst(String oldSpecPath) {
        return detectBreakingChangesAgainst(OasParser.parse(oldSpecPath));
    }

    /** Rule: Detect breaking changes against a previous classpath specification resource. */
    public StandardsBuilder detectBreakingChangesAgainstResource(String oldSpecResourcePath) {
        return detectBreakingChangesAgainst(OasParser.parseResource(oldSpecResourcePath));
    }

    public StandardsBuilder checkSchema() {
        return this;
    }

    public StandardsBuilder checkQueryParameter() {
        return this;
    }

    public StandardsBuilder checkHttpMethods() {
        return this;
    }

    public StandardsBuilder checkStatusCodes() {
        return this;
    }

    public StandardsBuilder checkErrorFormat() {
        return this;
    }

    public StandardsBuilder checkPagination() {
        return this;
    }

    public StandardsBuilder checkCaching() {
        return this;
    }

    public StandardsBuilder checkSorting() {
        return this;
    }

    public StandardsBuilder checkDeprecation() {
        return this;
    }

    public StandardsBuilder checkContentNegotiation() {
        return this;
    }

    public StandardsBuilder checkRateLimiting() {
        return this;
    }

    public StandardsBuilder checkCors() {
        return this;
    }

    public StandardsBuilder checkWebhook() {
        return this;
    }

    public StandardsBuilder checkCallback() {
        return this;
    }

    public StandardsBuilder checkFiltering() {
        return this;
    }

    public StandardsBuilder checkHateoas() {
        return this;
    }

    public StandardsBuilder checkIdempotency() {
        return this;
    }

    public StandardsBuilder checkBulkOperations() {
        return this;
    }

    /**
     * MUST: Collection resources use plural nouns. Validates paths like /users, /invoices (not
     * /user, /invoice).
     */
    public StandardsBuilder collectionsMustUsePluralNouns() {
        return register(new ResourceNamingRules.CollectionPluralNounsRule());
    }

    /**
     * MUST: Path segments use kebab-case for multi-word names. Validates paths like /user-profiles
     * (not /userProfiles or /user_profiles).
     */
    public StandardsBuilder pathSegmentsMustUseKebabCase() {
        return register(new ResourceNamingRules.KebabCasePathRule());
    }

    /** SHOULD: Path parameters use camelCase naming (e.g., {userId}, not {user_id}). */
    public StandardsBuilder pathParametersUseCamelCase() {
        return register(new ResourceNamingRules.PathParametersUseCamelCaseRule());
    }

    /** MUST: API info.version follows Semantic Versioning (X.Y.Z). */
    public StandardsBuilder infoVersionUsesSemVer() {
        return register(new VersioningRules.InfoVersionUsesSemVerRule());
    }

    /**
     * Validates that resources are not nested more than the specified depth.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: /orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}/comments/{cId} (depth 5)
     * Valid: /organizations/{orgId}/projects/{projectId}/tasks/{taskId} (depth 3)
     * </pre>
     *
     * @param maxDepth Maximum allowed nesting depth (recommended: 3)
     */
    public StandardsBuilder maximumDepth(int maxDepth) {
        return register(new ResourceNestingRules.MaximumDepthRule(maxDepth));
    }

    /** MUST: Production servers use HTTPS. */
    public StandardsBuilder productionServersMustUseHttps() {
        return register(new SecurityRules.HttpsRequiredRule());
    }

    /** MUST: All endpoints require authentication by default. */
    public StandardsBuilder allEndpointsRequireAuthByDefault() {
        return register(new SecurityRules.AuthenticationRequiredRule());
    }

    /**
     * MUST NOT: Use HTTP Basic authentication over unencrypted connections.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: HTTP Basic auth with http:// server
     * Valid: HTTP Basic auth with https:// server only
     * Valid: Bearer token auth with any server
     * </pre>
     */
    public StandardsBuilder noBasicAuthOverHttp() {
        return register(new SecurityRules.NoBasicAuthOverHttpRule());
    }

    /**
     * MUST NOT: Include sensitive data in URLs (query parameters or path segments).
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: GET /users?apiKey=secret123
     * Invalid: GET /users?ssn=123-45-6789
     * Invalid: GET /auth?password=secret
     * Valid: GET /users (with Authorization header)
     * </pre>
     */
    public StandardsBuilder noSensitiveDataInUrls() {
        return register(new SecurityRules.NoSensitiveDataInUrlsRule());
    }

    /** MUST NOT: Use OAuth2 implicit or resource owner password flows. */
    public StandardsBuilder noInsecureOAuth2Flows() {
        return register(new SecurityRules.NoInsecureOAuth2FlowsRule());
    }

    /** MUST NOT: Use legacy Negotiate or OAuth 1.0 authentication schemes. */
    public StandardsBuilder noLegacyAuthSchemes() {
        return register(new SecurityRules.NoLegacyAuthSchemesRule());
    }

    /** MUST: Use IANA-registered HTTP authentication schemes. */
    public StandardsBuilder onlyIanaAuthSchemes() {
        return register(new SecurityRules.OnlyIanaAuthSchemesRule());
    }

    /** MUST NOT: Include empty security requirement objects in global security. */
    public StandardsBuilder noEmptyGlobalSecurity() {
        return register(new SecurityRules.NoEmptyGlobalSecurityRule());
    }

    /** MUST: Declare all referenced OAuth2 scopes in components.securitySchemes. */
    public StandardsBuilder oauth2ScopesAreDeclared() {
        return register(new SecurityRules.OAuth2ScopesAreDeclaredRule());
    }

    /** MUST: Info object is complete with required metadata. */
    public StandardsBuilder infoObjectComplete() {
        return register(new DocumentationRules.InfoObjectCompleteRule());
    }

    /** MUST: All operations have descriptions. */
    public StandardsBuilder allOperationsHaveDescriptions() {
        return register(new DocumentationRules.OperationDescriptionsRule());
    }

    /**
     * SHOULD: All operations have operationId for SDK method naming.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: GET /users/{userId} without operationId
     * Valid: GET /users/{userId} with operationId: getUserById
     * </pre>
     */
    public StandardsBuilder allOperationsHaveOperationId() {
        return register(new DocumentationRules.AllOperationsHaveOperationIdRule());
    }

    /**
     * SHOULD: All operations include request/response examples.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: POST /users without request body examples
     * Invalid: GET /users without 200 response examples
     * Valid: POST /users with request and response examples
     * </pre>
     */
    public StandardsBuilder allOperationsIncludeExamples() {
        return register(new DocumentationRules.AllOperationsIncludeExamplesRule());
    }

    /**
     * MUST: All schema properties have descriptions.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: User schema with 'email' property without description
     * Valid: User schema with 'email' property described as "User's email address"
     * </pre>
     */
    public StandardsBuilder allSchemaPropertiesHaveDescriptions() {
        return register(new DocumentationRules.AllSchemaPropertiesHaveDescriptionsRule());
    }

    /** SHOULD: All parameters in paths and components include examples. */
    public StandardsBuilder allParametersIncludeExamples() {
        return register(new DocumentationRules.AllParametersIncludeExamplesRule());
    }

    /** SHOULD: All primitive schema properties include examples. */
    public StandardsBuilder allSchemaPropertiesIncludeExamples() {
        return register(new DocumentationRules.AllSchemaPropertiesIncludeExamplesRule());
    }

    /**
     * Validates that all schemas are defined globally in components/schemas, not inline.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: Request body with inline schema definition
     * Invalid: Response with inline object schema
     * Valid: Request body with $ref: '#/components/schemas/User'
     * </pre>
     */
    public StandardsBuilder noInlineSchemas() {
        return register(new SchemaRules.NoInlineSchemasRule());
    }

    /**
     * Validates that all schemas in components/schemas have unique, meaningful names.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: Schema named "Schema" or "Object"
     * Invalid: Generic names like "Schema1", "Data", "Response"
     * Valid: Meaningful names like "User", "Product", "OrderRequest"
     * </pre>
     */
    public StandardsBuilder allSchemasNamed() {
        return register(new SchemaRules.AllSchemasNamedRule());
    }

    /** SHOULD: Schema property names use camelCase. */
    public StandardsBuilder schemaPropertiesUseCamelCase() {
        return register(new SchemaRules.SchemaPropertiesUseCamelCaseRule());
    }

    /** SHOULD: Schema names avoid ending with DTO/Dto suffixes. */
    public StandardsBuilder schemasAvoidDtoSuffix() {
        return register(new SchemaRules.SchemasAvoidDtoSuffixRule());
    }

    /** SHOULD: String properties and parameters define maxLength. */
    public StandardsBuilder stringsHaveMaxLength() {
        return register(new SchemaRules.StringsHaveMaxLengthRule());
    }

    /** SHOULD: Numeric properties define minimum and maximum bounds. */
    public StandardsBuilder numbersHaveMinMax() {
        return register(new SchemaRules.NumbersHaveMinMaxRule());
    }

    /** SHOULD: Array schemas define maxItems. */
    public StandardsBuilder arraysHaveMaxItems() {
        return register(new SchemaRules.ArraysHaveMaxItemsRule());
    }

    /** MUST: Schemas and response headers do not use empty schema definitions. */
    public StandardsBuilder noEmptySchemas() {
        return register(new SchemaRules.NoEmptySchemasRule());
    }

    /** MUST: All parameters define a typed schema or content. */
    public StandardsBuilder allParametersHaveSchema() {
        return register(new SchemaRules.AllParametersHaveSchemaRule());
    }

    /** MUST: All responses (except 204 and 304) define a response schema. */
    public StandardsBuilder responsesHaveSchema() {
        return register(new SchemaRules.ResponsesHaveSchemaRule());
    }

    /** SHOULD: Object schemas explicitly set additionalProperties: false. */
    public StandardsBuilder objectsDefineAdditionalProperties() {
        return register(new SchemaRules.ObjectsDefineAdditionalPropertiesRule());
    }

    /**
     * SHOULD: Collection GET 200 responses wrap items in an object under a {@code data} array
     * property rather than returning a root-level array.
     */
    public StandardsBuilder collectionResponsesWrapDataArray() {
        return register(new PaginationRules.CollectionResponsesWrapDataArrayRule());
    }

    /** SHOULD: Boolean schema properties use an {@code is} prefix (e.g., {@code isEnabled}). */
    public StandardsBuilder booleanPropertiesUseIsPrefix() {
        return register(new SchemaRules.BooleanPropertiesUseIsPrefixRule());
    }

    /**
     * SHOULD: Date and date-time properties end with {@code Date} or {@code DateTime}/{@code At}
     * suffixes.
     */
    public StandardsBuilder datePropertiesUseDateSuffix() {
        return register(new SchemaRules.DatePropertiesUseDateSuffixRule());
    }

    /** SHOULD: String enum values use {@code UPPER_SNAKE_CASE}. */
    public StandardsBuilder enumValuesUseUpperCase() {
        return register(new SchemaRules.EnumValuesUseUpperCaseRule());
    }

    /**
     * MUST: Polymorphic base schemas with {@code discriminator} define {@code mapping} and avoid
     * {@code oneOf}/{@code anyOf} on the base schema.
     */
    public StandardsBuilder discriminatorsDefineMapping() {
        return register(new SchemaRules.DiscriminatorsDefineMappingRule());
    }

    /** SHOULD: Query parameters are optional ({@code required: false}) and define a default. */
    public StandardsBuilder queryParametersAreOptionalWithDefaults() {
        return register(new QueryParameterRules.QueryParametersAreOptionalWithDefaultsRule());
    }

    /**
     * SHOULD: Operations define mandatory error responses ({@code 400}, {@code 401}, {@code 403},
     * {@code 404}) matching their parameters, body, and security.
     */
    public StandardsBuilder operationsDefineMandatoryErrorResponses() {
        return register(new StatusCodeRules.OperationsDefineMandatoryErrorResponsesRule());
    }

    /**
     * SHOULD: Operation IDs use canonical {@code camelCase} without transport or version suffixes.
     */
    public StandardsBuilder operationIdsFollowCanonicalNaming() {
        return register(new DocumentationRules.OperationIdsFollowCanonicalNamingRule());
    }

    /**
     * SHOULD: Global tags use {@code PascalCase} with descriptions and all operation tags are
     * declared globally.
     */
    public StandardsBuilder tagsAreDeclaredAndPascalCase() {
        return register(new DocumentationRules.TagsAreDeclaredAndPascalCaseRule());
    }

    /** SHOULD: Query parameters strictly use camelCase naming. */
    public StandardsBuilder queryParametersUseCamelCase() {
        return register(new QueryParameterRules.QueryParametersUseCamelCaseRule());
    }

    /**
     * Validate that query parameters follow consistent naming convention (camelCase or snake_case).
     *
     * <p>APIs should use consistent naming convention throughout the specification. This rule
     * detects mixed naming conventions and non-standard parameter names.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: All camelCase: userId, orderDate, pageSize
     *   <li>Valid: All snake_case: user_id, order_date, page_size
     *   <li>Invalid: Mixed: userId, order_date (inconsistent)
     *   <li>Invalid: Non-standard: UserID, order-date
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public StandardsBuilder queryParametersFollowNamingConvention() {
        return register(new QueryParameterRules.QueryParametersFollowNamingConventionRule());
    }

    /**
     * Validate that all query parameters have schema with type definition.
     *
     * <p>All query parameters must include a schema that defines the parameter type for proper
     * client code generation and validation.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: limit: schema: {type: integer}
     *   <li>Valid: sortBy: schema: {type: string}
     *   <li>Invalid: filter: (no schema)
     *   <li>Invalid: status: schema: {} (no type)
     * </ul>
     *
     * <p><strong>MUST</strong> rule - critical for client generation
     */
    public StandardsBuilder queryParametersHaveSchema() {
        return register(new QueryParameterRules.QueryParametersHaveSchemaRule());
    }

    /**
     * Validate that common filtering parameters use appropriate types.
     *
     * <p>Common filtering patterns should use appropriate schema types for better validation and
     * client generation:
     *
     * <ul>
     *   <li>Date/time parameters (createdAt, updatedAt, *Date, *Time, *before, *after): string with
     *       date-time format
     *   <li>Boolean parameters (is*, has*, enable*): boolean type
     * </ul>
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: createdAt: {type: string, format: date-time}
     *   <li>Valid: isActive: {type: boolean}
     *   <li>Invalid: createdAt: {type: string} (missing format)
     *   <li>Invalid: isActive: {type: string} (should be boolean)
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public StandardsBuilder filteringParametersAreTyped() {
        return register(new QueryParameterRules.FilteringParametersAreTypedRule());
    }

    /**
     * Validate that reserved parameter names follow standard conventions.
     *
     * <p>Common reserved parameter names should follow industry standard patterns:
     *
     * <ul>
     *   <li>Pagination: limit, pageSize, offset, page → integer type
     *   <li>Sorting: sort, sortBy → string type
     * </ul>
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: limit: {type: integer}
     *   <li>Valid: sort: {type: string}
     *   <li>Invalid: limit: {type: string} (should be integer)
     *   <li>Invalid: sortBy: {type: integer} (should be string)
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public StandardsBuilder reservedParameterNamesFollowConvention() {
        return register(new QueryParameterRules.ReservedParameterNamesFollowConventionRule());
    }

    /**
     * Validates that GET operations do not include request bodies.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: GET /users with requestBody
     * Valid: GET /users without requestBody
     * </pre>
     */
    public StandardsBuilder getCannotHaveRequestBody() {
        return register(new HttpMethodRules.GetCannotHaveRequestBodyRule());
    }

    /**
     * Validates that POST creation operations return 201 with Location header.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: POST /users returns 200
     * Invalid: POST /users returns 201 without Location header
     * Valid: POST /users returns 201 with Location header
     * </pre>
     */
    public StandardsBuilder postCreationReturns201WithLocation() {
        return register(new HttpMethodRules.PostCreationReturns201WithLocationRule());
    }

    /**
     * Validates that DELETE operations are idempotent (handle 204/404 consistently).
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: DELETE /users/{id} only defines 204 response
     * Valid: DELETE /users/{id} defines both 204 and 404 responses
     * </pre>
     */
    public StandardsBuilder deleteMustBeIdempotent() {
        return register(new HttpMethodRules.DeleteMustBeIdempotentRule());
    }

    /**
     * Validates that GET operations are safe (no side effects) and idempotent.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: GET /users/{id}/activate
     * Invalid: GET /orders/{id}/process
     * Valid: GET /users/{id}
     * </pre>
     */
    public StandardsBuilder getMustBeSafeAndIdempotent() {
        return register(new HttpMethodRules.GetMustBeSafeAndIdempotentRule());
    }

    /**
     * Validates that PUT operations replace entire resources (not partial updates).
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: PUT /users/{id} with description "Update specific fields"
     * Valid: PUT /users/{id} with description "Replace entire user resource"
     * </pre>
     */
    public StandardsBuilder putMustReplaceEntireResource() {
        return register(new HttpMethodRules.PutMustReplaceEntireResourceRule());
    }

    /**
     * Validates that PATCH operations perform partial updates (not full replacement).
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: PATCH /users/{id} with description "Replace entire user"
     * Valid: PATCH /users/{id} with description "Update user email"
     * </pre>
     */
    public StandardsBuilder patchMustBePartialUpdate() {
        return register(new HttpMethodRules.PatchMustBePartialUpdateRule());
    }

    /** MUST: Operations define at least one 2xx success status code (Manifesto §3.1). */
    public StandardsBuilder successResponsesMustUse2xx() {
        return register(new StatusCodeRules.SuccessResponsesMustUse2xxRule());
    }

    /**
     * Validates that 429 Too Many Requests responses include Retry-After header.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: 429 response without Retry-After header
     * Valid: 429 response with Retry-After header
     * </pre>
     */
    public StandardsBuilder rateLimitMustIncludeRetryAfter() {
        return register(new StatusCodeRules.RateLimitMustIncludeRetryAfterRule());
    }

    /**
     * Validates that 503 Service Unavailable responses include Retry-After header.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: 503 response without Retry-After header
     * Valid: 503 response with Retry-After header
     * </pre>
     */
    public StandardsBuilder serviceUnavailableMustIncludeRetryAfter() {
        return register(new StatusCodeRules.ServiceUnavailableMustIncludeRetryAfterRule());
    }

    /** MUST: Use only standard IANA HTTP status codes. */
    public StandardsBuilder onlyStandardHttpStatusCodes() {
        return register(new StatusCodeRules.OnlyStandardHttpStatusCodesRule());
    }

    /** MUST: HTTP response status codes match HTTP method semantics. */
    public StandardsBuilder statusCodesMatchHttpMethod() {
        return register(new StatusCodeRules.StatusCodesMatchHttpMethodRule());
    }

    /**
     * Validates that all error responses (4xx, 5xx) reference a standard Error schema.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: 404 response with inline schema
     * Valid: 404 response with $ref: '#/components/schemas/Error'
     * </pre>
     */
    public StandardsBuilder allErrorResponsesUseStandardSchema() {
        return register(new ErrorFormatRules.AllErrorResponsesUseStandardSchemaRule());
    }

    /**
     * Validates that validation error responses (400, 422) include field-level error details.
     *
     * <p>Example violations:
     *
     * <pre>
     * Invalid: 422 response without field-level errors array
     * Valid: 422 response with errors array containing field/message/code
     * </pre>
     */
    public StandardsBuilder validationErrorsIncludeFieldDetails() {
        return register(new ErrorFormatRules.ValidationErrorsIncludeFieldDetailsRule());
    }

    /**
     * Validate that collection endpoints support pagination.
     *
     * <p>GET operations returning arrays SHOULD include pagination parameters (limit/offset,
     * cursor, or page/pageSize) to prevent large response payloads.
     *
     * <p><b>Rationale:</b> Pagination prevents performance issues with large datasets and provides
     * better user experience.
     */
    public StandardsBuilder collectionsSupportPagination() {
        return register(new PaginationRules.CollectionsSupportPaginationRule());
    }

    /**
     * Validate that pagination limit parameters have maximum values.
     *
     * <p>The limit/pageSize parameter MUST have a maximum value to prevent clients from requesting
     * excessively large result sets that could exhaust server resources.
     *
     * <p><b>Rationale:</b> Prevents resource exhaustion attacks and ensures predictable
     * performance.
     *
     * @param maxAllowed Maximum allowed page size (recommended: 100-1000)
     */
    public StandardsBuilder limitHasMaximumValue(int maxAllowed) {
        return register(new PaginationRules.LimitHasMaximumValueRule(maxAllowed));
    }

    /**
     * Validate that pagination limit parameters have maximum values (default: 100).
     *
     * <p>Uses industry-standard default of 100 items per page.
     */
    public StandardsBuilder limitHasMaximumValue() {
        return limitHasMaximumValue(100);
    }

    /** SHOULD: Cursor-based pagination includes nextCursor in response. */
    public StandardsBuilder cursorPaginationIncludesNextCursor() {
        return register(new PaginationRules.CursorPaginationIncludesNextCursorRule());
    }

    /** SHOULD: Offset-based pagination includes total count in response. */
    public StandardsBuilder offsetPaginationIncludesTotal() {
        return register(new PaginationRules.OffsetPaginationIncludesTotalRule());
    }

    /**
     * Validate that GET operations specify cacheability.
     *
     * <p>GET operations SHOULD include Cache-Control headers to explicitly declare cache behavior.
     * This prevents unexpected caching and enables performance optimization.
     *
     * <p><b>Rationale:</b> Explicit cache directives improve performance and prevent stale data
     * issues.
     */
    public StandardsBuilder getOperationsSpecifyCacheability() {
        return register(new CachingRules.GetOperationsSpecifyCacheabilityRule());
    }

    /**
     * Validate that mutation operations prevent caching.
     *
     * <p>POST, PUT, PATCH, and DELETE operations MUST include Cache-Control headers (no-cache or
     * no-store) to prevent clients from caching mutation responses.
     *
     * <p><b>Rationale:</b> Caching mutation responses can lead to inconsistent client state and
     * data corruption.
     */
    public StandardsBuilder mutableOperationsPreventCaching() {
        return register(new CachingRules.MutableOperationsPreventCachingRule());
    }

    /**
     * Validate that GET operations support conditional requests.
     *
     * <p>GET operations SHOULD support conditional requests with ETag or Last-Modified headers.
     * This enables efficient cache validation and 304 Not Modified responses.
     *
     * <p><b>Rationale:</b> Conditional requests reduce bandwidth usage and improve performance for
     * unchanged resources.
     */
    public StandardsBuilder conditionalRequestSupport() {
        return register(new CachingRules.ConditionalRequestSupportRule());
    }

    /**
     * Validate that PUT/PATCH operations support optimistic locking.
     *
     * <p>PUT and PATCH operations SHOULD support optimistic locking with If-Match headers to
     * prevent lost updates in concurrent modification scenarios.
     *
     * <p><b>Rationale:</b> Optimistic locking prevents lost updates when multiple clients modify
     * the same resource.
     */
    public StandardsBuilder optimisticLockingSupport() {
        return register(new CachingRules.OptimisticLockingSupportRule());
    }

    /**
     * SHOULD: Collection endpoints use 'sort' query parameter with field names.
     *
     * <p>Example: GET /users?sort=-createdAt,email
     */
    public StandardsBuilder usesSortParameter() {
        return register(new SortingRules.UsesSortParameterRule());
    }

    /**
     * Validate that deprecated operations include Sunset header.
     *
     * <p>Operations marked as deprecated MUST include the Sunset HTTP header (RFC 8594) indicating
     * when the endpoint will be removed. This enables API consumers to plan their migration.
     *
     * <p><b>Rationale:</b> Consumers need clear timelines for when deprecated endpoints will be
     * removed to plan migrations effectively.
     */
    public StandardsBuilder deprecatedOperationsMustHaveSunsetHeader() {
        return register(new DeprecationRules.DeprecatedOperationsMustHaveSunsetHeaderRule());
    }

    /**
     * Validate that deprecated operations include Deprecation header.
     *
     * <p>In addition to Sunset header, deprecated operations SHOULD include the Deprecation header
     * for immediate deprecation notice following modern API standards.
     *
     * <p><b>Rationale:</b> Deprecation header provides explicit, immediate signal that an endpoint
     * is deprecated, complementing the Sunset header's future date.
     */
    public StandardsBuilder deprecationHeaderIncluded() {
        return register(new DeprecationRules.DeprecationHeaderIncludedRule());
    }

    /**
     * Validate that deprecated operations provide migration guidance.
     *
     * <p>Deprecated operations SHOULD document alternatives via x-migration-guide extension,
     * description mentioning replacements, or Link headers to migration documentation.
     *
     * <p><b>Rationale:</b> Clear migration guidance reduces friction for API consumers and
     * accelerates adoption of replacement endpoints.
     */
    public StandardsBuilder deprecatedOperationsShouldProvideAlternative() {
        return register(new DeprecationRules.DeprecatedOperationsShouldProvideAlternativeRule());
    }

    /**
     * Validate that all endpoints support application/json content type.
     *
     * <p>JSON is the industry standard for REST APIs. All successful responses (2xx) with content
     * must include application/json as a supported media type.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: 200 response with application/json content
     *   <li>Valid: 204 No Content (no content required)
     *   <li>Invalid: 200 response with only application/xml
     *   <li>Invalid: 201 response with text/plain only
     * </ul>
     */
    public StandardsBuilder allEndpointsSupportJson() {
        return register(new ContentNegotiationRules.AllEndpointsSupportJsonRule());
    }

    /**
     * Validate that responses include rate limit information headers.
     *
     * <p>Proactive rate limit disclosure enables clients to implement backoff strategies before
     * hitting limits. Standard headers are:
     *
     * <ul>
     *   <li>X-RateLimit-Limit: Maximum requests per window
     *   <li>X-RateLimit-Remaining: Requests remaining in current window
     *   <li>X-RateLimit-Reset: Unix timestamp when limit resets
     * </ul>
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: 200 response with X-RateLimit-* headers
     *   <li>Invalid: 200 response without any rate limit headers
     * </ul>
     */
    public StandardsBuilder includesRateLimitHeaders() {
        return register(new RateLimitingRules.IncludesRateLimitHeadersRule());
    }

    /**
     * Validate that operations define 429 Too Many Requests response.
     *
     * <p>When rate limits are exceeded, the API must return HTTP 429 status code with appropriate
     * Retry-After header to inform clients when to retry.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: Operation has 429 response with Retry-After header
     *   <li>Invalid: Operation missing 429 response
     *   <li>Invalid: 429 response without Retry-After header
     * </ul>
     */
    public StandardsBuilder uses429OnExceeded() {
        return register(new RateLimitingRules.Uses429OnExceededRule());
    }

    /**
     * Validate that wildcard origin is not used with credentials support.
     *
     * <p>Using Access-Control-Allow-Origin: * with Access-Control-Allow-Credentials: true is a
     * security vulnerability. When credentials (cookies, authorization headers) are supported,
     * origins must be explicitly specified.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>Valid: Access-Control-Allow-Origin: https://app.example.com (explicit origin)
     *   <li>Valid: Access-Control-Allow-Origin: * with no credentials header
     *   <li>Invalid: Access-Control-Allow-Origin: * with Access-Control-Allow-Credentials: true
     * </ul>
     */
    public StandardsBuilder noWildcardOriginWithCredentials() {
        return register(new CorsRules.NoWildcardOriginWithCredentialsRule());
    }

    /** Validates that all webhook endpoints require authentication. */
    public StandardsBuilder webhookSecurityValidation() {
        return register(new WebhookRules.WebhookSecurityValidationRule());
    }

    /** Validates that callback request/response bodies have schema definitions. */
    public StandardsBuilder callbackSchemaValidation() {
        return register(new CallbackRules.CallbackSchemaValidationRule());
    }

    /** Validates that filter parameters in collection endpoints have descriptions. */
    public StandardsBuilder allFilterParametersDocumented() {
        return register(new FilteringRules.AllFilterParametersDocumentedRule());
    }

    /**
     * SHOULD: Resources with relationships include link relations for discoverability.
     *
     * <p>Validates that:
     *
     * <ul>
     *   <li>Response schemas include 'links' or '_links' property
     *   <li>Links follow RFC 8288 format (rel, href)
     *   <li>Common relations are documented (self, next, prev, first, last)
     * </ul>
     */
    public StandardsBuilder includesLinkRelations() {
        return register(new HateoasRules.IncludesLinkRelationsRule());
    }

    /**
     * SHOULD: Link relations follow RFC 8288 format and semantics.
     *
     * <p>Validates that:
     *
     * <ul>
     *   <li>Links include required properties (rel, href)
     *   <li>IANA-registered link relations use standard names
     *   <li>Custom relations use URI format
     *   <li>Link objects may include optional properties (type, title, hreflang)
     * </ul>
     */
    public StandardsBuilder linksFollowRFC8288() {
        return register(new HateoasRules.LinksFollowRFC8288Rule());
    }

    /**
     * SHOULD: Collection responses include pagination link relations.
     *
     * <p>Validates that collection endpoints include standard pagination links:
     *
     * <ul>
     *   <li>self - Current page
     *   <li>first - First page
     *   <li>last - Last page
     *   <li>next - Next page (if not last)
     *   <li>prev - Previous page (if not first)
     * </ul>
     */
    public StandardsBuilder paginationIncludesLinkRelations() {
        return register(new HateoasRules.PaginationIncludesLinkRelationsRule());
    }

    /**
     * SHOULD: Mutation operations (POST, PUT, PATCH, DELETE) support idempotency keys.
     *
     * <p>Validates that non-safe operations include:
     *
     * <ul>
     *   <li>Idempotency-Key header parameter
     *   <li>Documentation explaining idempotency behavior
     *   <li>Proper response codes for duplicate operations
     * </ul>
     *
     * <p>Common header names: Idempotency-Key, X-Idempotency-Key
     */
    public StandardsBuilder mutationOperationsIncludeIdempotencyKey() {
        return register(new IdempotencyRules.MutationOperationsIncludeIdempotencyKeyRule());
    }

    /**
     * SHOULD: Operations document their idempotent behavior.
     *
     * <p>Validates that operations clearly document:
     *
     * <ul>
     *   <li>Whether the operation is idempotent
     *   <li>Expected behavior on repeated calls
     *   <li>How duplicate requests are detected
     *   <li>Response codes for idempotent operations (e.g., 409 for conflicts)
     * </ul>
     */
    public StandardsBuilder idempotentOperationsDocumented() {
        return register(new IdempotencyRules.IdempotentOperationsDocumentedRule());
    }

    /**
     * SHOULD: POST operations for creation support idempotency to prevent duplicate resources.
     *
     * <p>Validates that POST operations creating resources:
     *
     * <ul>
     *   <li>Accept Idempotency-Key header
     *   <li>Return 409 Conflict if duplicate key detected
     *   <li>Document key expiration policy
     *   <li>Return same 201 response for duplicate requests
     * </ul>
     */
    public StandardsBuilder postCreationSupportsIdempotency() {
        return register(new IdempotencyRules.PostCreationSupportsIdempotencyRule());
    }

    /**
     * SHOULD: APIs provide bulk operation endpoints for efficiency.
     *
     * <p>Validates that APIs with resource collections provide:
     *
     * <ul>
     *   <li>Bulk create: POST /resources with array body
     *   <li>Bulk update: PATCH /resources with array body
     *   <li>Bulk delete: DELETE /resources with query parameters or body
     * </ul>
     */
    public StandardsBuilder bulkOperationsSupported() {
        return register(new BulkOperationsRules.BulkOperationsSupportedRule());
    }

    /**
     * MUST: Bulk operations enforce request size limits to prevent abuse.
     *
     * <p>Validates that bulk endpoints:
     *
     * <ul>
     *   <li>Document maximum batch size (e.g., 100 items)
     *   <li>Return 413 Payload Too Large if exceeded
     *   <li>Include size limits in schema (maxItems)
     *   <li>Document recommendations for large datasets
     * </ul>
     */
    public StandardsBuilder bulkRequestsHaveLimits() {
        return register(new BulkOperationsRules.BulkRequestsHaveLimitsRule());
    }

    /**
     * SHOULD: Bulk operations return detailed results for each item.
     *
     * <p>Validates that bulk responses include:
     *
     * <ul>
     *   <li>Array of results matching request order
     *   <li>Success/failure status for each item
     *   <li>Error details for failed items
     *   <li>Overall summary (total, succeeded, failed counts)
     * </ul>
     */
    public StandardsBuilder bulkResponsesIncludeItemResults() {
        return register(new BulkOperationsRules.BulkResponsesIncludeItemResultsRule());
    }

    /**
     * SHOULD: Bulk operations support partial success responses.
     *
     * <p>Validates that bulk operations:
     *
     * <ul>
     *   <li>Return 207 Multi-Status for partial success
     *   <li>Process all items even if some fail
     *   <li>Don't use all-or-nothing transactions by default
     *   <li>Document transactional vs non-transactional behavior
     * </ul>
     */
    public StandardsBuilder bulkOperationsSupportPartialSuccess() {
        return register(new BulkOperationsRules.BulkOperationsSupportPartialSuccessRule());
    }

    /**
     * Add custom validation rule.
     *
     * @param validator Function that validates spec and returns violations
     */
    public StandardsBuilder checkCustom(Function<OpenAPI, List<Violation>> validator) {
        return checkCustom("customRule", RequirementLevel.MUST, validator);
    }

    /**
     * Add custom validation rule with name and default {@link RequirementLevel#MUST} severity.
     *
     * @param ruleName Name for the custom rule
     * @param validator Function that validates spec and returns violations
     */
    public StandardsBuilder checkCustom(
            String ruleName, Function<OpenAPI, List<Violation>> validator) {
        return checkCustom(ruleName, RequirementLevel.MUST, validator);
    }

    /**
     * Add custom validation rule with name and explicit {@link RequirementLevel}.
     *
     * @param ruleName Name for the custom rule
     * @param level Requirement level ({@code MUST}, {@code SHOULD}, or {@code MAY})
     * @param validator Function that validates spec and returns violations
     */
    public StandardsBuilder checkCustom(
            String ruleName, RequirementLevel level, Function<OpenAPI, List<Violation>> validator) {
        Objects.requireNonNull(level, "RequirementLevel cannot be null");
        return register(
                new ValidationRule() {
                    @Override
                    public List<Violation> validate(OpenAPI spec) {
                        return validator.apply(spec);
                    }

                    @Override
                    public String name() {
                        return ruleName;
                    }

                    @Override
                    public RequirementLevel level() {
                        return level;
                    }
                });
    }

    /**
     * Apply the specified {@link ApiConvention} profile to this builder.
     *
     * @param convention API convention profile (e.g., {@link ApiConvention#INDITEX})
     * @return this builder for chaining
     */
    public StandardsBuilder withConvention(ApiConvention convention) {
        if (convention == null || convention == ApiConvention.NONE) {
            return this;
        }
        return switch (convention) {
            case INDITEX -> useInditexConvention();
            case MANIFESTO -> useManifestoConvention();
            case NONE -> this;
        };
    }

    /**
     * Apply the Inditex OpenAPI REST, OWASP input-bounding, OAuth2, and documentation convention
     * profile.
     *
     * @return this builder for chaining
     */
    public StandardsBuilder useInditexConvention() {
        collectionsMustUsePluralNouns();
        pathSegmentsMustUseKebabCase();
        pathParametersUseCamelCase();
        maximumDepth(3);
        checkVersioning();
        infoVersionUsesSemVer();
        noInlineSchemas();
        allSchemasNamed();
        schemaPropertiesUseCamelCase();
        schemasAvoidDtoSuffix();
        stringsHaveMaxLength();
        numbersHaveMinMax();
        arraysHaveMaxItems();
        noEmptySchemas();
        allParametersHaveSchema();
        responsesHaveSchema();
        objectsDefineAdditionalProperties();
        queryParametersUseCamelCase();
        queryParametersHaveSchema();
        getMustBeSafeAndIdempotent();
        getCannotHaveRequestBody();
        postCreationReturns201WithLocation();
        putMustReplaceEntireResource();
        patchMustBePartialUpdate();
        deleteMustBeIdempotent();
        successResponsesMustUse2xx();
        onlyStandardHttpStatusCodes();
        statusCodesMatchHttpMethod();
        rateLimitMustIncludeRetryAfter();
        serviceUnavailableMustIncludeRetryAfter();
        allErrorResponsesUseStandardSchema();
        validationErrorsIncludeFieldDetails();
        allEndpointsSupportJson();
        collectionsSupportPagination();
        limitHasMaximumValue(100);
        allEndpointsRequireAuthByDefault();
        noEmptyGlobalSecurity();
        productionServersMustUseHttps();
        noBasicAuthOverHttp();
        noSensitiveDataInUrls();
        noInsecureOAuth2Flows();
        noLegacyAuthSchemes();
        onlyIanaAuthSchemes();
        oauth2ScopesAreDeclared();
        noWildcardOriginWithCredentials();
        infoObjectComplete();
        allOperationsHaveDescriptions();
        allOperationsHaveOperationId();
        allSchemaPropertiesHaveDescriptions();
        allParametersIncludeExamples();
        allSchemaPropertiesIncludeExamples();
        collectionResponsesWrapDataArray();
        booleanPropertiesUseIsPrefix();
        datePropertiesUseDateSuffix();
        enumValuesUseUpperCase();
        discriminatorsDefineMapping();
        queryParametersAreOptionalWithDefaults();
        operationsDefineMandatoryErrorResponses();
        operationIdsFollowCanonicalNaming();
        tagsAreDeclaredAndPascalCase();
        this.lastRule = null;
        return this;
    }

    /**
     * Apply the baseline OpenAPI Standards Manifesto convention profile.
     *
     * @return this builder for chaining
     */
    public StandardsBuilder useManifestoConvention() {
        collectionsMustUsePluralNouns();
        pathSegmentsMustUseKebabCase();
        maximumDepth(3);
        checkVersioning();
        noInlineSchemas();
        allSchemasNamed();
        queryParametersFollowNamingConvention();
        queryParametersHaveSchema();
        getMustBeSafeAndIdempotent();
        getCannotHaveRequestBody();
        postCreationReturns201WithLocation();
        putMustReplaceEntireResource();
        patchMustBePartialUpdate();
        deleteMustBeIdempotent();
        successResponsesMustUse2xx();
        rateLimitMustIncludeRetryAfter();
        serviceUnavailableMustIncludeRetryAfter();
        allErrorResponsesUseStandardSchema();
        validationErrorsIncludeFieldDetails();
        allEndpointsSupportJson();
        collectionsSupportPagination();
        allEndpointsRequireAuthByDefault();
        productionServersMustUseHttps();
        noBasicAuthOverHttp();
        noSensitiveDataInUrls();
        noWildcardOriginWithCredentials();
        infoObjectComplete();
        allOperationsHaveDescriptions();
        allOperationsHaveOperationId();
        allSchemaPropertiesHaveDescriptions();
        this.lastRule = null;
        return this;
    }

    /**
     * Except specific path or location patterns. When invoked immediately after registering a
     * single rule, scopes the exception to that rule; when invoked after a convention profile or
     * before any rule, applies globally across all rules.
     *
     * @param pathPatterns Path or location patterns to except (supports * wildcard)
     * @return this builder for chaining
     */
    public StandardsBuilder except(String... pathPatterns) {
        for (var pattern : pathPatterns) {
            if (lastRule != null) {
                context.addException(lastRule, pattern);
            } else {
                context.addGlobalException(pattern);
            }
        }
        return this;
    }

    /**
     * Except specific path or location patterns globally across all rules (regardless of
     * registration order).
     *
     * @param pathPatterns Path or location patterns to except (supports * wildcard)
     * @return this builder for chaining
     */
    public StandardsBuilder exceptAll(String... pathPatterns) {
        for (var pattern : pathPatterns) {
            context.addGlobalException(pattern);
        }
        return this;
    }

    /**
     * Document a justification for exceptions on the last registered rule, or globally when no
     * single rule is active.
     *
     * @param justification Documented reason for the exceptions
     * @return this builder for chaining
     */
    public StandardsBuilder withJustification(String justification) {
        if (lastRule != null) {
            context.setJustification(lastRule, justification);
        } else {
            context.setGlobalJustification(justification);
        }
        return this;
    }

    /**
     * Compute an Inditex-style {@link ValidationScore} (0–100 score and {@code A+} to {@code D}
     * grade) across all registered rules in a single pass.
     *
     * @return calculated {@link ValidationScore}
     */
    public ValidationScore score() {
        var byLevel = RuleExecutor.executeByLevel(context);
        var mustViolations = byLevel.get(RequirementLevel.MUST);
        var shouldViolations = byLevel.get(RequirementLevel.SHOULD);
        var allViolations = new ArrayList<Violation>();
        allViolations.addAll(mustViolations);
        allViolations.addAll(shouldViolations);
        allViolations.addAll(byLevel.get(RequirementLevel.MAY));
        return ValidationScore.calculate(
                mustViolations.size(),
                shouldViolations.size(),
                context.getRules().size(),
                allViolations);
    }

    /**
     * Execute all registered validation rules. Throws OasValidationException if violations found.
     */
    public void validate() {
        ensureRulesRegistered();
        if (!compatibilityRules.isEmpty() && baselineSpec == null) {
            throw new IllegalStateException(
                    "Breaking-change rules were registered, but no baseline spec was provided. "
                            + "Call validate(oldSpec) or detectBreakingChangesAgainst(...).");
        }
        if (baselineSpec != null) {
            validate(baselineSpec);
            return;
        }
        var score = score();
        if (!score.violations().isEmpty()) {
            throw new OasValidationException(
                    score.violations(), context.getJustificationsByRuleName(), score, specSource);
        }
    }

    /**
     * Execute all registered validation and compatibility rules. Throws OasValidationException if
     * violations found.
     *
     * @param oldSpec Previous version of the specification for compatibility checks
     */
    public void validate(OpenAPI oldSpec) {
        ensureRulesRegistered();
        var violations = getViolations(oldSpec);

        if (!violations.isEmpty()) {
            throw new OasValidationException(
                    violations, context.getJustificationsByRuleName(), null, specSource);
        }
    }

    /** Execute validation and return violations without throwing. */
    public List<Violation> getViolations() {
        var violations = new ArrayList<>(RuleExecutor.execute(context));
        violations.addAll(getCompatibilityViolations());
        return violations;
    }

    /**
     * Execute only registered compatibility rules against the configured baseline specification.
     *
     * @return List of compatibility violations (empty if no baseline or compatibility rules)
     */
    public List<Violation> getCompatibilityViolations() {
        if (baselineSpec == null || compatibilityRules.isEmpty()) {
            return List.of();
        }
        var violations = new ArrayList<Violation>();
        for (var rule : compatibilityRules) {
            violations.addAll(rule.validate(baselineSpec, context.getSpec()));
        }
        return violations;
    }

    /** Execute only rules at the specified {@link RequirementLevel} and return their violations. */
    public List<Violation> getViolations(RequirementLevel level) {
        return RuleExecutor.execute(context, level);
    }

    /**
     * Execute only {@link RequirementLevel#MUST} rules and throw if any MUST violations are found.
     * SHOULD and MAY rules are ignored.
     */
    public void validateMustOnly() {
        ensureRulesRegistered();
        var score = score();
        var mustViolations =
                score.violations().stream()
                        .filter(v -> v.level() == RequirementLevel.MUST)
                        .toList();

        if (!mustViolations.isEmpty()) {
            throw new OasValidationException(
                    mustViolations, context.getJustificationsByRuleName(), score, specSource);
        }
    }

    /**
     * Execute all registered validation and compatibility rules and return violations.
     *
     * @param oldSpec Previous version of the specification for compatibility checks
     */
    public List<Violation> getViolations(OpenAPI oldSpec) {
        var violations = new ArrayList<>(RuleExecutor.execute(context));

        for (var rule : compatibilityRules) {
            violations.addAll(rule.validate(oldSpec, context.getSpec()));
        }

        return violations;
    }

    private void ensureRulesRegistered() {
        if (context.getRules().isEmpty() && compatibilityRules.isEmpty()) {
            throw new IllegalStateException(
                    "No validation rules registered. Apply a convention (e.g.,"
                            + " .withConvention(ApiConvention.INDITEX)) or register at least one"
                            + " rule before calling validate().");
        }
    }

    /** Check if spec conforms to all registered rules. */
    public boolean isValid() {
        return getViolations().isEmpty();
    }

    /**
     * Check if spec conforms to all registered validation and compatibility rules.
     *
     * @param oldSpec Previous version of the specification for compatibility checks
     */
    public boolean isValid(OpenAPI oldSpec) {
        return getViolations(oldSpec).isEmpty();
    }

    ValidationContext getContext() {
        return context;
    }
}
