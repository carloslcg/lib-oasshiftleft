package inditex.oasleft.standards;

import inditex.oasleft.engine.RuleExecutor;
import inditex.oasleft.parser.OasParser;
import inditex.oasleft.rules.*;
import inditex.oasleft.violations.OasValidationException;
import inditex.oasleft.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Fluent builder for accumulating and executing OpenAPI validation rules. */
public final class StandardsBuilder {

    private final ValidationContext context;
    private final List<CompatibilityRule> compatibilityRules = new ArrayList<>();
    private OpenAPI baselineSpec;

    public StandardsBuilder(OpenAPI spec) {
        this.context = new ValidationContext(spec);
    }

    /** Returns the parsed OpenAPI specification bound to this builder. */
    public OpenAPI getSpec() {
        return context.getSpec();
    }

    public StandardsBuilder checkResourceNaming() {
        return this;
    }

    public StandardsBuilder checkResourceNesting() {
        return this;
    }

    public StandardsBuilder checkSecurity() {
        return this;
    }

    public StandardsBuilder checkDocumentation() {
        return this;
    }

    public ExceptionalRule checkVersioning() {
        var rule = new VersioningRules.PathsMustIncludeVersionRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** Rule: Detect breaking changes between two versions of an OpenAPI specification. */
    public StandardsBuilder detectBreakingChanges() {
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
    public ExceptionalRule collectionsMustUsePluralNouns() {
        var rule = new ResourceNamingRules.CollectionPluralNounsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * MUST: Path segments use kebab-case for multi-word names. Validates paths like /user-profiles
     * (not /userProfiles or /user_profiles).
     */
    public ExceptionalRule pathSegmentsMustUseKebabCase() {
        var rule = new ResourceNamingRules.KebabCasePathRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Path parameters use camelCase naming (e.g., {userId}, not {user_id}). */
    public ExceptionalRule pathParametersUseCamelCase() {
        var rule = new ResourceNamingRules.PathParametersUseCamelCaseRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: API info.version follows Semantic Versioning (X.Y.Z). */
    public ExceptionalRule infoVersionUsesSemVer() {
        var rule = new VersioningRules.InfoVersionUsesSemVerRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that resources are not nested more than the specified depth.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ /orgs/{orgId}/teams/{teamId}/projects/{projId}/tasks/{taskId}/comments/{cId} (depth 5)
     * ✅ /organizations/{orgId}/projects/{projectId}/tasks/{taskId} (depth 3)
     * </pre>
     *
     * @param maxDepth Maximum allowed nesting depth (recommended: 3)
     */
    public ExceptionalRule maximumDepth(int maxDepth) {
        var rule = new ResourceNestingRules.MaximumDepthRule(maxDepth);
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Production servers use HTTPS. */
    public ExceptionalRule productionServersMustUseHttps() {
        var rule = new SecurityRules.HttpsRequiredRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: All endpoints require authentication by default. */
    public ExceptionalRule allEndpointsRequireAuthByDefault() {
        var rule = new SecurityRules.AuthenticationRequiredRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * MUST NOT: Use HTTP Basic authentication over unencrypted connections.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ HTTP Basic auth with http:// server
     * ✅ HTTP Basic auth with https:// server only
     * ✅ Bearer token auth with any server
     * </pre>
     */
    public ExceptionalRule noBasicAuthOverHttp() {
        var rule = new SecurityRules.NoBasicAuthOverHttpRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * MUST NOT: Include sensitive data in URLs (query parameters or path segments).
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ GET /users?apiKey=secret123
     * ❌ GET /users?ssn=123-45-6789
     * ❌ GET /auth?password=secret
     * ✅ GET /users (with Authorization header)
     * </pre>
     */
    public ExceptionalRule noSensitiveDataInUrls() {
        var rule = new SecurityRules.NoSensitiveDataInUrlsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST NOT: Use OAuth2 implicit or resource owner password flows. */
    public ExceptionalRule noInsecureOAuth2Flows() {
        var rule = new SecurityRules.NoInsecureOAuth2FlowsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST NOT: Use legacy Negotiate or OAuth 1.0 authentication schemes. */
    public ExceptionalRule noLegacyAuthSchemes() {
        var rule = new SecurityRules.NoLegacyAuthSchemesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Use IANA-registered HTTP authentication schemes. */
    public ExceptionalRule onlyIanaAuthSchemes() {
        var rule = new SecurityRules.OnlyIanaAuthSchemesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST NOT: Include empty security requirement objects in global security. */
    public ExceptionalRule noEmptyGlobalSecurity() {
        var rule = new SecurityRules.NoEmptyGlobalSecurityRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Declare all referenced OAuth2 scopes in components.securitySchemes. */
    public ExceptionalRule oauth2ScopesAreDeclared() {
        var rule = new SecurityRules.OAuth2ScopesAreDeclaredRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Info object is complete with required metadata. */
    public ExceptionalRule infoObjectComplete() {
        var rule = new DocumentationRules.InfoObjectCompleteRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: All operations have descriptions. */
    public ExceptionalRule allOperationsHaveDescriptions() {
        var rule = new DocumentationRules.OperationDescriptionsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * SHOULD: All operations have operationId for SDK method naming.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ GET /users/{userId} without operationId
     * ✅ GET /users/{userId} with operationId: getUserById
     * </pre>
     */
    public ExceptionalRule allOperationsHaveOperationId() {
        var rule = new DocumentationRules.AllOperationsHaveOperationIdRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * SHOULD: All operations include request/response examples.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ POST /users without request body examples
     * ❌ GET /users without 200 response examples
     * ✅ POST /users with request and response examples
     * </pre>
     */
    public ExceptionalRule allOperationsIncludeExamples() {
        var rule = new DocumentationRules.AllOperationsIncludeExamplesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * MUST: All schema properties have descriptions.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ User schema with 'email' property without description
     * ✅ User schema with 'email' property described as "User's email address"
     * </pre>
     */
    public ExceptionalRule allSchemaPropertiesHaveDescriptions() {
        var rule = new DocumentationRules.AllSchemaPropertiesHaveDescriptionsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: All parameters in paths and components include examples. */
    public ExceptionalRule allParametersIncludeExamples() {
        var rule = new DocumentationRules.AllParametersIncludeExamplesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: All primitive schema properties include examples. */
    public ExceptionalRule allSchemaPropertiesIncludeExamples() {
        var rule = new DocumentationRules.AllSchemaPropertiesIncludeExamplesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that all schemas are defined globally in components/schemas, not inline.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ Request body with inline schema definition
     * ❌ Response with inline object schema
     * ✅ Request body with $ref: '#/components/schemas/User'
     * </pre>
     */
    public ExceptionalRule noInlineSchemas() {
        var rule = new SchemaRules.NoInlineSchemasRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that all schemas in components/schemas have unique, meaningful names.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ Schema named "Schema" or "Object"
     * ❌ Generic names like "Schema1", "Data", "Response"
     * ✅ Meaningful names like "User", "Product", "OrderRequest"
     * </pre>
     */
    public ExceptionalRule allSchemasNamed() {
        var rule = new SchemaRules.AllSchemasNamedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Schema property names use camelCase. */
    public ExceptionalRule schemaPropertiesUseCamelCase() {
        var rule = new SchemaRules.SchemaPropertiesUseCamelCaseRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Schema names avoid ending with DTO/Dto suffixes. */
    public ExceptionalRule schemasAvoidDtoSuffix() {
        var rule = new SchemaRules.SchemasAvoidDtoSuffixRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: String properties and parameters define maxLength. */
    public ExceptionalRule stringsHaveMaxLength() {
        var rule = new SchemaRules.StringsHaveMaxLengthRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Numeric properties define minimum and maximum bounds. */
    public ExceptionalRule numbersHaveMinMax() {
        var rule = new SchemaRules.NumbersHaveMinMaxRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Array schemas define maxItems. */
    public ExceptionalRule arraysHaveMaxItems() {
        var rule = new SchemaRules.ArraysHaveMaxItemsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Schemas and response headers do not use empty schema definitions. */
    public ExceptionalRule noEmptySchemas() {
        var rule = new SchemaRules.NoEmptySchemasRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: All parameters define a typed schema or content. */
    public ExceptionalRule allParametersHaveSchema() {
        var rule = new SchemaRules.AllParametersHaveSchemaRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: All responses (except 204 and 304) define a response schema. */
    public ExceptionalRule responsesHaveSchema() {
        var rule = new SchemaRules.ResponsesHaveSchemaRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Object schemas explicitly set additionalProperties: false. */
    public ExceptionalRule objectsDefineAdditionalProperties() {
        var rule = new SchemaRules.ObjectsDefineAdditionalPropertiesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Query parameters strictly use camelCase naming. */
    public ExceptionalRule queryParametersUseCamelCase() {
        var rule = new QueryParameterRules.QueryParametersUseCamelCaseRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ All camelCase: userId, orderDate, pageSize
     *   <li>✓ All snake_case: user_id, order_date, page_size
     *   <li>✗ Mixed: userId, order_date (inconsistent)
     *   <li>✗ Non-standard: UserID, order-date
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public ExceptionalRule queryParametersFollowNamingConvention() {
        var rule = new QueryParameterRules.QueryParametersFollowNamingConventionRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ limit: schema: {type: integer}
     *   <li>✓ sortBy: schema: {type: string}
     *   <li>✗ filter: (no schema)
     *   <li>✗ status: schema: {} (no type)
     * </ul>
     *
     * <p><strong>MUST</strong> rule - critical for client generation
     */
    public ExceptionalRule queryParametersHaveSchema() {
        var rule = new QueryParameterRules.QueryParametersHaveSchemaRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ createdAt: {type: string, format: date-time}
     *   <li>✓ isActive: {type: boolean}
     *   <li>✗ createdAt: {type: string} (missing format)
     *   <li>✗ isActive: {type: string} (should be boolean)
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public ExceptionalRule filteringParametersAreTyped() {
        var rule = new QueryParameterRules.FilteringParametersAreTypedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ limit: {type: integer}
     *   <li>✓ sort: {type: string}
     *   <li>✗ limit: {type: string} (should be integer)
     *   <li>✗ sortBy: {type: integer} (should be string)
     * </ul>
     *
     * <p><strong>SHOULD</strong> rule - supports exceptions via .except()
     */
    public ExceptionalRule reservedParameterNamesFollowConvention() {
        var rule = new QueryParameterRules.ReservedParameterNamesFollowConventionRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that GET operations do not include request bodies.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ GET /users with requestBody
     * ✅ GET /users without requestBody
     * </pre>
     */
    public ExceptionalRule getCannotHaveRequestBody() {
        var rule = new HttpMethodRules.GetCannotHaveRequestBodyRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that POST creation operations return 201 with Location header.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ POST /users returns 200
     * ❌ POST /users returns 201 without Location header
     * ✅ POST /users returns 201 with Location header
     * </pre>
     */
    public ExceptionalRule postCreationReturns201WithLocation() {
        var rule = new HttpMethodRules.PostCreationReturns201WithLocationRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that DELETE operations are idempotent (handle 204/404 consistently).
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ DELETE /users/{id} only defines 204 response
     * ✅ DELETE /users/{id} defines both 204 and 404 responses
     * </pre>
     */
    public ExceptionalRule deleteMustBeIdempotent() {
        var rule = new HttpMethodRules.DeleteMustBeIdempotentRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that GET operations are safe (no side effects) and idempotent.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ GET /users/{id}/activate
     * ❌ GET /orders/{id}/process
     * ✅ GET /users/{id}
     * </pre>
     */
    public ExceptionalRule getMustBeSafeAndIdempotent() {
        var rule = new HttpMethodRules.GetMustBeSafeAndIdempotentRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that PUT operations replace entire resources (not partial updates).
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ PUT /users/{id} with description "Update specific fields"
     * ✅ PUT /users/{id} with description "Replace entire user resource"
     * </pre>
     */
    public ExceptionalRule putMustReplaceEntireResource() {
        var rule = new HttpMethodRules.PutMustReplaceEntireResourceRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that PATCH operations perform partial updates (not full replacement).
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ PATCH /users/{id} with description "Replace entire user"
     * ✅ PATCH /users/{id} with description "Update user email"
     * </pre>
     */
    public ExceptionalRule patchMustBePartialUpdate() {
        var rule = new HttpMethodRules.PatchMustBePartialUpdateRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Operations define at least one 2xx success status code (Manifesto §3.1). */
    public ExceptionalRule successResponsesMustUse2xx() {
        var rule = new StatusCodeRules.SuccessResponsesMustUse2xxRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that 429 Too Many Requests responses include Retry-After header.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ 429 response without Retry-After header
     * ✅ 429 response with Retry-After header
     * </pre>
     */
    public ExceptionalRule rateLimitMustIncludeRetryAfter() {
        var rule = new StatusCodeRules.RateLimitMustIncludeRetryAfterRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that 503 Service Unavailable responses include Retry-After header.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ 503 response without Retry-After header
     * ✅ 503 response with Retry-After header
     * </pre>
     */
    public ExceptionalRule serviceUnavailableMustIncludeRetryAfter() {
        var rule = new StatusCodeRules.ServiceUnavailableMustIncludeRetryAfterRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: Use only standard IANA HTTP status codes. */
    public ExceptionalRule onlyStandardHttpStatusCodes() {
        var rule = new StatusCodeRules.OnlyStandardHttpStatusCodesRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** MUST: HTTP response status codes match HTTP method semantics. */
    public ExceptionalRule statusCodesMatchHttpMethod() {
        var rule = new StatusCodeRules.StatusCodesMatchHttpMethodRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that all error responses (4xx, 5xx) reference a standard Error schema.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ 404 response with inline schema
     * ✅ 404 response with $ref: '#/components/schemas/Error'
     * </pre>
     */
    public ExceptionalRule allErrorResponsesUseStandardSchema() {
        var rule = new ErrorFormatRules.AllErrorResponsesUseStandardSchemaRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validates that validation error responses (400, 422) include field-level error details.
     *
     * <p>Example violations:
     *
     * <pre>
     * ❌ 422 response without field-level errors array
     * ✅ 422 response with errors array containing field/message/code
     * </pre>
     */
    public ExceptionalRule validationErrorsIncludeFieldDetails() {
        var rule = new ErrorFormatRules.ValidationErrorsIncludeFieldDetailsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule collectionsSupportPagination() {
        var rule = new PaginationRules.CollectionsSupportPaginationRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule limitHasMaximumValue(int maxAllowed) {
        var rule = new PaginationRules.LimitHasMaximumValueRule(maxAllowed);
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Validate that pagination limit parameters have maximum values (default: 100).
     *
     * <p>Uses industry-standard default of 100 items per page.
     */
    public ExceptionalRule limitHasMaximumValue() {
        return limitHasMaximumValue(100);
    }

    /** SHOULD: Cursor-based pagination includes nextCursor in response. */
    public ExceptionalRule cursorPaginationIncludesNextCursor() {
        var rule = new PaginationRules.CursorPaginationIncludesNextCursorRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** SHOULD: Offset-based pagination includes total count in response. */
    public ExceptionalRule offsetPaginationIncludesTotal() {
        var rule = new PaginationRules.OffsetPaginationIncludesTotalRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule getOperationsSpecifyCacheability() {
        var rule = new CachingRules.GetOperationsSpecifyCacheabilityRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule mutableOperationsPreventCaching() {
        var rule = new CachingRules.MutableOperationsPreventCachingRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule conditionalRequestSupport() {
        var rule = new CachingRules.ConditionalRequestSupportRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule optimisticLockingSupport() {
        var rule = new CachingRules.OptimisticLockingSupportRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * SHOULD: Collection endpoints use 'sort' query parameter with field names.
     *
     * <p>Example: GET /users?sort=-createdAt,email
     */
    public ExceptionalRule usesSortParameter() {
        var rule = new SortingRules.UsesSortParameterRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule deprecatedOperationsMustHaveSunsetHeader() {
        var rule = new DeprecationRules.DeprecatedOperationsMustHaveSunsetHeaderRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule deprecationHeaderIncluded() {
        var rule = new DeprecationRules.DeprecationHeaderIncludedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule deprecatedOperationsShouldProvideAlternative() {
        var rule = new DeprecationRules.DeprecatedOperationsShouldProvideAlternativeRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ 200 response with application/json content
     *   <li>✓ 204 No Content (no content required)
     *   <li>✗ 200 response with only application/xml
     *   <li>✗ 201 response with text/plain only
     * </ul>
     */
    public ExceptionalRule allEndpointsSupportJson() {
        var rule = new ContentNegotiationRules.AllEndpointsSupportJsonRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ 200 response with X-RateLimit-* headers
     *   <li>✗ 200 response without any rate limit headers
     * </ul>
     */
    public ExceptionalRule includesRateLimitHeaders() {
        var rule = new RateLimitingRules.IncludesRateLimitHeadersRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ Operation has 429 response with Retry-After header
     *   <li>✗ Operation missing 429 response
     *   <li>✗ 429 response without Retry-After header
     * </ul>
     */
    public ExceptionalRule uses429OnExceeded() {
        var rule = new RateLimitingRules.Uses429OnExceededRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
     *   <li>✓ Access-Control-Allow-Origin: https://app.example.com (explicit origin)
     *   <li>✓ Access-Control-Allow-Origin: * with no credentials header
     *   <li>✗ Access-Control-Allow-Origin: * with Access-Control-Allow-Credentials: true
     * </ul>
     */
    public ExceptionalRule noWildcardOriginWithCredentials() {
        var rule = new CorsRules.NoWildcardOriginWithCredentialsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** Validates that all webhook endpoints require authentication. */
    public ExceptionalRule webhookSecurityValidation() {
        var rule = new WebhookRules.WebhookSecurityValidationRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** Validates that callback request/response bodies have schema definitions. */
    public ExceptionalRule callbackSchemaValidation() {
        var rule = new CallbackRules.CallbackSchemaValidationRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /** Validates that filter parameters in collection endpoints have descriptions. */
    public ExceptionalRule allFilterParametersDocumented() {
        var rule = new FilteringRules.AllFilterParametersDocumentedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule includesLinkRelations() {
        var rule = new HateoasRules.IncludesLinkRelationsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule linksFollowRFC8288() {
        var rule = new HateoasRules.LinksFollowRFC8288Rule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule paginationIncludesLinkRelations() {
        var rule = new HateoasRules.PaginationIncludesLinkRelationsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule mutationOperationsIncludeIdempotencyKey() {
        var rule = new IdempotencyRules.MutationOperationsIncludeIdempotencyKeyRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule idempotentOperationsDocumented() {
        var rule = new IdempotencyRules.IdempotentOperationsDocumentedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule postCreationSupportsIdempotency() {
        var rule = new IdempotencyRules.PostCreationSupportsIdempotencyRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule bulkOperationsSupported() {
        var rule = new BulkOperationsRules.BulkOperationsSupportedRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule bulkRequestsHaveLimits() {
        var rule = new BulkOperationsRules.BulkRequestsHaveLimitsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule bulkResponsesIncludeItemResults() {
        var rule = new BulkOperationsRules.BulkResponsesIncludeItemResultsRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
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
    public ExceptionalRule bulkOperationsSupportPartialSuccess() {
        var rule = new BulkOperationsRules.BulkOperationsSupportPartialSuccessRule();
        context.addRule(rule);
        return new ExceptionalRule(this, context, rule);
    }

    /**
     * Add custom validation rule.
     *
     * @param validator Function that validates spec and returns violations
     */
    public StandardsBuilder checkCustom(Function<OpenAPI, List<Violation>> validator) {
        return checkCustom("customRule", validator);
    }

    /**
     * Add custom validation rule with name.
     *
     * @param ruleName Name for the custom rule
     * @param validator Function that validates spec and returns violations
     */
    public StandardsBuilder checkCustom(
            String ruleName, Function<OpenAPI, List<Violation>> validator) {
        context.addRule(
                new ValidationRule() {
                    @Override
                    public List<Violation> validate(OpenAPI spec) {
                        return validator.apply(spec);
                    }

                    @Override
                    public String name() {
                        return ruleName;
                    }
                });
        return this;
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
        return this;
    }

    /**
     * Except specific path or location patterns across all rules (regardless of registration
     * order).
     *
     * @param pathPatterns Path or location patterns to except (supports * wildcard)
     * @return this builder for chaining
     */
    public StandardsBuilder except(String... pathPatterns) {
        for (var pattern : pathPatterns) {
            context.addGlobalException(pattern);
        }
        return this;
    }

    /**
     * Document a justification across all rules that have exceptions.
     *
     * @param justification Documented reason for the exceptions
     * @return this builder for chaining
     */
    public StandardsBuilder withJustification(String justification) {
        context.setGlobalJustification(justification);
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
        var violations = baselineSpec != null ? getViolations(baselineSpec) : getViolations();

        if (!violations.isEmpty()) {
            throw new OasValidationException(violations, context.getJustificationsByRuleName());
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
            throw new OasValidationException(violations, context.getJustificationsByRuleName());
        }
    }

    /** Execute validation and return violations without throwing. */
    public List<Violation> getViolations() {
        var violations = new ArrayList<>(RuleExecutor.execute(context));
        if (baselineSpec != null) {
            for (var rule : compatibilityRules) {
                violations.addAll(rule.validate(baselineSpec, context.getSpec()));
            }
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
        var mustViolations = getViolations(RequirementLevel.MUST);

        if (!mustViolations.isEmpty()) {
            throw new OasValidationException(mustViolations, context.getJustificationsByRuleName());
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
