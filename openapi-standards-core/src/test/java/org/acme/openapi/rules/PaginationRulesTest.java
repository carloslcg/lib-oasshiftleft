package org.acme.openapi.rules;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

class PaginationRulesTest {

    @Test
    void shouldPassCursorPaginationWithNextCursor() {
        var rule = new PaginationRules.CursorPaginationIncludesNextCursorRule();
        var openApi = createPaginatedSpec("cursor", List.of("nextCursor"));
        var violations = rule.validate(openApi);
        assertThat(violations).isEmpty();
    }

    @Test
    void shouldFailCursorPaginationMissingNextCursor() {
        var rule = new PaginationRules.CursorPaginationIncludesNextCursorRule();
        var openApi = createPaginatedSpec("cursor", List.of("data"));
        var violations = rule.validate(openApi);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).ruleDescription()).contains("include nextCursor");
    }

    @Test
    void shouldPassOffsetPaginationWithTotal() {
        var rule = new PaginationRules.OffsetPaginationIncludesTotalRule();
        var openApi = createPaginatedSpec("offset", List.of("total"));
        var violations = rule.validate(openApi);
        assertThat(violations).isEmpty();
    }

    @Test
    void shouldPassOffsetPaginationWithTotalCount() {
        var rule = new PaginationRules.OffsetPaginationIncludesTotalRule();
        var openApi = createPaginatedSpec("offset", List.of("totalCount"));
        var violations = rule.validate(openApi);
        assertThat(violations).isEmpty();
    }

    @Test
    void shouldFailOffsetPaginationMissingTotal() {
        var rule = new PaginationRules.OffsetPaginationIncludesTotalRule();
        var openApi = createPaginatedSpec("offset", List.of("data"));
        var violations = rule.validate(openApi);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).ruleDescription()).contains("include total count");
    }

    @Test
    void shouldPassValidPaginationFixture() {
        var violations =
                OpenApiStandards.fromResource("/fixtures/pagination-valid.yaml")
                        .checkPagination()
                        .collectionsSupportPagination()
                        .checkPagination()
                        .limitHasMaximumValue()
                        .checkPagination()
                        .cursorPaginationIncludesNextCursor()
                        .checkPagination()
                        .offsetPaginationIncludesTotal()
                        .getViolations();

        assertThat(violations).isEmpty();
    }

    @Test
    void shouldDetectViolationsInPaginationViolationsFixture() {
        var violations =
                OpenApiStandards.fromResource("/fixtures/pagination-violations.yaml")
                        .checkPagination()
                        .collectionsSupportPagination()
                        .checkPagination()
                        .limitHasMaximumValue(100)
                        .checkPagination()
                        .offsetPaginationIncludesTotal()
                        .getViolations();

        assertThat(violations)
                .extracting("ruleName")
                .contains(
                        "collectionsSupportPagination",
                        "limitHasMaximumValue",
                        "offsetPaginationIncludesTotal");
    }

    @Test
    void shouldDetectLimitWithoutSchemaAndMissingLimitOrOffset() {
        var openApi = createPaginatedSpec("limit", List.of("items"));
        openApi.getPaths()
                .get("/items")
                .getGet()
                .getResponses()
                .get("200")
                .getContent()
                .get("application/json")
                .setSchema(new ArraySchema());
        var violations =
                OpenApiStandards.from(openApi)
                        .checkPagination()
                        .collectionsSupportPagination()
                        .checkPagination()
                        .limitHasMaximumValue(100)
                        .getViolations();

        assertThat(violations)
                .extracting("ruleName")
                .contains("collectionsSupportPagination", "limitHasMaximumValue");

        var offsetOnlySpec = createPaginatedSpec("offset", List.of("items"));
        offsetOnlySpec
                .getPaths()
                .get("/items")
                .getGet()
                .getResponses()
                .get("200")
                .getContent()
                .get("application/json")
                .setSchema(new ArraySchema());
        assertThat(
                        OpenApiStandards.from(offsetOnlySpec)
                                .checkPagination()
                                .collectionsSupportPagination()
                                .getViolations())
                .hasSize(1);
    }

    private OpenAPI createPaginatedSpec(String paramName, List<String> responseProperties) {
        var openApi = new OpenAPI();
        var paths = new Paths();
        var pathItem = new PathItem();
        var getOperation = new Operation();

        // Pagination parameter
        var param = new QueryParameter();
        param.setName(paramName);
        getOperation.setParameters(List.of(param));

        // Response with metadata
        var response200 = new ApiResponse();
        var content = new Content();
        var mediaType = new MediaType();
        var schema = new ObjectSchema();
        for (var prop : responseProperties) {
            schema.addProperty(prop, new Schema<>().type("string"));
        }
        mediaType.setSchema(schema);
        content.addMediaType("application/json", mediaType);
        response200.setContent(content);
        var responses = new ApiResponses();
        responses.addApiResponse("200", response200);
        getOperation.setResponses(responses);

        pathItem.setGet(getOperation);
        paths.addPathItem("/items", pathItem);
        openApi.setPaths(paths);
        return openApi;
    }
}
