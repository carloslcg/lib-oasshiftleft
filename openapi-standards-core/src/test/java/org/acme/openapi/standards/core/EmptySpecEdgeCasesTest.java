package org.acme.openapi.standards.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import org.acme.openapi.standards.ApiConvention;
import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

/**
 * Tests for edge cases with empty or minimal OpenAPI specifications.
 *
 * <p>Validates that the framework handles edge cases gracefully: empty paths, minimal specs,
 * missing optional fields, and null values. Ensures rules don't fail on valid but minimal API
 * definitions.
 *
 * @see org.acme.openapi.standards.OpenApiStandards
 */
class EmptySpecEdgeCasesTest {

    // Empty Paths

    @Test
    void emptySpec_withNoPaths_shouldPassAllRules() {
        // Spec with no paths should pass all path-based rules
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .checkResourceNaming()
                                .pathSegmentsMustUseKebabCase()
                                .checkVersioning()
                                .checkResourceNesting()
                                .maximumDepth(3)
                                .validate());
    }

    @Test
    void emptySpec_withNoOperations_shouldPassOperationRules() {
        // Spec with no operations should pass operation-based rules
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkHttpMethods()
                                .getCannotHaveRequestBody()
                                .checkHttpMethods()
                                .postCreationReturns201WithLocation()
                                .checkDocumentation()
                                .allOperationsHaveDescriptions()
                                .validate());
    }

    @Test
    void emptySpec_withNoSchemas_shouldPassSchemaRules() {
        // Spec with no schemas should pass schema-based rules
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkSchema()
                                .noInlineSchemas()
                                .checkSchema()
                                .allSchemasNamed()
                                .validate());
    }

    // Minimal Valid Specs

    @Test
    void emptySpec_shouldReturnEmptyViolationsList() {
        // Empty spec should produce zero violations
        // Need to use validate() or convert to StandardsBuilder
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .checkResourceNaming()
                                .pathSegmentsMustUseKebabCase()
                                .checkVersioning()
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .validate());
    }

    @Test
    void emptySpec_isValidShouldReturnTrue() {
        // Empty spec should be considered valid
        // Convert from StandardsBuilder (not ExceptionalRule) to use isValid()
        var builder = OpenApiStandards.fromResource("/fixtures/empty-spec.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns();
        builder.checkVersioning();

        assertThat(builder.isValid()).isTrue();
    }

    // Security Edge Cases

    @Test
    void emptySpec_withGlobalSecurity_shouldPassAuthRequirements() {
        // Empty spec with global security should pass auth requirements
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .validate());
    }

    @Test
    void emptySpec_withHttpsServer_shouldPassHttpsRequirement() {
        // Empty spec with HTTPS server should pass
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .validate());
    }

    // Documentation Edge Cases

    @Test
    void emptySpec_withCompleteInfo_shouldPassInfoObjectRule() {
        // Empty spec with complete info should pass documentation requirements
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                                .checkDocumentation()
                                .infoObjectComplete()
                                .validate());
    }

    // Multiple Rules on Empty Spec

    @Test
    void emptySpec_withAllRules_shouldPass() {
        // Empty spec should pass comprehensive rule set
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .checkResourceNaming()
                                .pathSegmentsMustUseKebabCase()
                                .checkVersioning()
                                .checkResourceNesting()
                                .maximumDepth(3)
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .checkSecurity()
                                .noBasicAuthOverHttp()
                                .checkSecurity()
                                .noSensitiveDataInUrls()
                                .checkHttpMethods()
                                .getCannotHaveRequestBody()
                                .checkHttpMethods()
                                .postCreationReturns201WithLocation()
                                .checkSchema()
                                .noInlineSchemas()
                                .checkSchema()
                                .allSchemasNamed()
                                .validate());
    }

    @Test
    void specWithNullPaths_shouldNotThrowNullPointerExceptionAcrossAnyRule() {
        var emptyOpenApi = new OpenAPI();
        var sparseOpenApi =
                new OpenAPI()
                        .components(new Components())
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/null-item", null)
                                        .addPathItem(
                                                "/v1/items",
                                                new PathItem()
                                                        .get(new Operation())
                                                        .post(new Operation())
                                                        .put(new Operation())
                                                        .patch(new Operation())
                                                        .delete(new Operation())));

        var emptyResponses =
                new ApiResponses()
                        .addApiResponse("200", new ApiResponse())
                        .addApiResponse("201", new ApiResponse())
                        .addApiResponse("400", new ApiResponse())
                        .addApiResponse("429", new ApiResponse())
                        .addApiResponse("503", new ApiResponse())
                        .addApiResponse("default", new ApiResponse());
        var opWithEmptyBodies =
                new Operation()
                        .deprecated(true)
                        .requestBody(new RequestBody())
                        .responses(emptyResponses);
        var emptyPayloadOpenApi =
                new OpenAPI()
                        .components(new Components().addSchemas("NullSchema", null))
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/items",
                                                new PathItem()
                                                        .get(opWithEmptyBodies)
                                                        .post(opWithEmptyBodies)
                                                        .put(opWithEmptyBodies)
                                                        .patch(opWithEmptyBodies)
                                                        .delete(opWithEmptyBodies)));

        for (var openApi : List.of(emptyOpenApi, sparseOpenApi, emptyPayloadOpenApi)) {
            assertThatNoException()
                    .isThrownBy(() -> {
                        var builder =
                                OpenApiStandards.from(openApi)
                                        .withConvention(ApiConvention.INDITEX)
                                        .useManifestoConvention();
                        builder.checkPagination().cursorPaginationIncludesNextCursor();
                        builder.checkPagination().offsetPaginationIncludesTotal();
                        builder.checkSorting().usesSortParameter();
                        builder.checkCaching().getOperationsSpecifyCacheability();
                        builder.checkCaching().mutableOperationsPreventCaching();
                        builder.checkCaching().conditionalRequestSupport();
                        builder.checkCaching().optimisticLockingSupport();
                        builder.checkDeprecation().deprecatedOperationsMustHaveSunsetHeader();
                        builder.checkDeprecation().deprecationHeaderIncluded();
                        builder.checkDeprecation().deprecatedOperationsShouldProvideAlternative();
                        builder.checkRateLimiting().includesRateLimitHeaders();
                        builder.checkRateLimiting().uses429OnExceeded();
                        builder.checkQueryParameter().filteringParametersAreTyped();
                        builder.checkQueryParameter().reservedParameterNamesFollowConvention();
                        builder.checkDocumentation().allOperationsIncludeExamples();
                        builder.checkBulkOperations().bulkOperationsSupported();
                        builder.checkBulkOperations().bulkOperationsSupportPartialSuccess();
                        builder.checkBulkOperations().bulkResponsesIncludeItemResults();
                        builder.checkBulkOperations().bulkRequestsHaveLimits();
                        builder.checkIdempotency().mutationOperationsIncludeIdempotencyKey();
                        builder.checkIdempotency().idempotentOperationsDocumented();
                        builder.checkIdempotency().postCreationSupportsIdempotency();
                        builder.checkHateoas().includesLinkRelations();
                        builder.checkHateoas().linksFollowRFC8288();
                        builder.checkHateoas().paginationIncludesLinkRelations();
                        builder.checkCors().noWildcardOriginWithCredentials();
                        builder.checkWebhook().webhookSecurityValidation();
                        builder.checkCallback().callbackSchemaValidation();
                        builder.checkFiltering().allFilterParametersDocumented();
                        builder.getViolations();
                    });
        }
    }

    @Test
    void specWithUnresolvedSchemaRefs_shouldNotThrowNullPointerExceptionInHateoasRules() {
        var missingRefSchema = new Schema<>().$ref("#/components/schemas/NonExistent");
        var externalRefSchema = new Schema<>().$ref("common.yaml#/Item");

        var operation =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .content(
                                                                new Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new MediaType()
                                                                                        .schema(
                                                                                                missingRefSchema))))
                                        .addApiResponse(
                                                "201",
                                                new ApiResponse()
                                                        .content(
                                                                new Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new MediaType()
                                                                                        .schema(
                                                                                                externalRefSchema)))));

        var openApi =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/orders", new PathItem().get(operation)));

        assertThatNoException()
                .isThrownBy(() -> {
                    var builder = OpenApiStandards.from(openApi);
                    builder.checkHateoas().includesLinkRelations();
                    builder.checkHateoas().linksFollowRFC8288();
                    builder.checkHateoas().paginationIncludesLinkRelations();
                    builder.getViolations();
                });
    }
}
