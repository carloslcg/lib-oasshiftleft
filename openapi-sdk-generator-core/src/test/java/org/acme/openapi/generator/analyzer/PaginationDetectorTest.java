package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PaginationDetector")
class PaginationDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return none when spec is null")
    void shouldReturnNoneWhenSpecIsNull() {
        PaginationPattern result = PaginationDetector.detect(null);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.NONE);
        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should return none when paths are null")
    void shouldReturnNoneWhenPathsAreNull() {
        OpenAPI spec = new OpenAPI();

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.NONE);
    }

    @Test
    @DisplayName("should detect offset pagination with limit and offset parameters")
    void shouldDetectOffsetPagination() {
        OpenAPI spec = createSpecWithPagination("limit", "offset");

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.OFFSET);
        assertThat(result.hasOffsetSupport()).isTrue();
        assertThat(result.hasCursorSupport()).isFalse();
    }

    @Test
    @DisplayName("should detect offset pagination with page and pageSize parameters")
    void shouldDetectOffsetPaginationWithPageSize() {
        OpenAPI spec = createSpecWithPagination("pageSize", "page");

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.OFFSET);
        assertThat(result.hasOffsetSupport()).isTrue();
    }

    @Test
    @DisplayName("should detect cursor pagination")
    void shouldDetectCursorPagination() {
        OpenAPI spec = createSpecWithPagination("cursor", null);

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.CURSOR);
        assertThat(result.hasCursorSupport()).isTrue();
        assertThat(result.hasOffsetSupport()).isFalse();
    }

    @Test
    @DisplayName("should detect cursor pagination with next_token")
    void shouldDetectCursorPaginationWithNextToken() {
        OpenAPI spec = createSpecWithPagination("next_token", null);

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.CURSOR);
    }

    @Test
    @DisplayName("should detect both pagination types")
    void shouldDetectBothPaginationTypes() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        // Add offset pagination endpoint
        spec.getPaths().addPathItem("/users", createPathWithGetOperation("limit", "offset"));

        // Add cursor pagination endpoint
        spec.getPaths().addPathItem("/products", createPathWithGetOperation("cursor", null));

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.BOTH);
        assertThat(result.hasOffsetSupport()).isTrue();
        assertThat(result.hasCursorSupport()).isTrue();
    }

    @Test
    @DisplayName("should detect Link headers")
    void shouldDetectLinkHeaders() {
        OpenAPI spec = createSpecWithLinkHeader();

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.hasLinkHeaders()).isTrue();
    }

    @Test
    @DisplayName("should return none for non-paginated endpoints")
    void shouldReturnNoneForNonPaginatedEndpoints() {
        OpenAPI spec = new OpenAPI().paths(new Paths());
        PathItem pathItem = new PathItem();
        pathItem.setGet(new Operation());

        spec.getPaths().addPathItem("/users", pathItem);

        PaginationPattern result = PaginationDetector.detect(spec);

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.NONE);
        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should use factory method none correctly")
    void shouldUseFactoryMethodNone() {
        PaginationPattern result = PaginationPattern.none();

        assertThat(result.type()).isEqualTo(PaginationPattern.PaginationType.NONE);
        assertThat(result.hasSupport()).isFalse();
        assertThat(result.hasLinkHeaders()).isFalse();
    }

    // Helper methods

    private OpenAPI createSpecWithPagination(String param1, String param2) {
        OpenAPI spec = new OpenAPI().paths(new Paths());
        spec.getPaths().addPathItem("/users", createPathWithGetOperation(param1, param2));
        return spec;
    }

    private PathItem createPathWithGetOperation(String param1, String param2) {
        Operation getOp = new Operation();

        if (param1 != null) {
            QueryParameter p1 = new QueryParameter();
            p1.setName(param1);
            getOp.addParametersItem(p1);
        }

        if (param2 != null) {
            QueryParameter p2 = new QueryParameter();
            p2.setName(param2);
            getOp.addParametersItem(p2);
        }

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);
        return pathItem;
    }

    private OpenAPI createSpecWithLinkHeader() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        QueryParameter limitParam = new QueryParameter();
        limitParam.setName("limit");
        getOp.addParametersItem(limitParam);

        ApiResponse response = new ApiResponse();
        Header linkHeader = new Header();
        linkHeader.setSchema(new StringSchema());
        response.addHeaderObject("Link", linkHeader);

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);
        return spec;
    }
}
