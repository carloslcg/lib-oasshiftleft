package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ETagDetector")
class ETagDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return none when spec is null")
    void shouldReturnNoneWhenSpecIsNull() {
        ETagPattern result = ETagDetector.detect(null);

        assertThat(result.hasSupport()).isFalse();
        assertThat(result.hasETagOnGet()).isFalse();
        assertThat(result.hasConditionalRequests()).isFalse();
        assertThat(result.has304Response()).isFalse();
    }

    @Test
    @DisplayName("should return none when paths are null")
    void shouldReturnNoneWhenPathsAreNull() {
        OpenAPI spec = new OpenAPI();

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should detect ETag header on GET responses")
    void shouldDetectETagOnGet() {
        OpenAPI spec = createSpecWithETagOnGet();

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.hasETagOnGet()).isTrue();
    }

    @Test
    @DisplayName("should detect 304 Not Modified responses")
    void shouldDetect304Response() {
        OpenAPI spec = createSpecWith304Response();

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.has304Response()).isTrue();
    }

    @Test
    @DisplayName("should detect If-Match header on PUT operations")
    void shouldDetectIfMatchOnPut() {
        OpenAPI spec = createSpecWithIfMatchOnPut();

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.hasConditionalRequests()).isTrue();
    }

    @Test
    @DisplayName("should detect If-None-Match header on PATCH operations")
    void shouldDetectIfNoneMatchOnPatch() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation patchOp = new Operation();

        HeaderParameter ifNoneMatch = new HeaderParameter();
        ifNoneMatch.setName("If-None-Match");
        ifNoneMatch.setSchema(new StringSchema());
        patchOp.addParametersItem(ifNoneMatch);

        PathItem pathItem = new PathItem();
        pathItem.setPatch(patchOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasConditionalRequests()).isTrue();
    }

    @Test
    @DisplayName("should detect conditional headers on DELETE operations")
    void shouldDetectConditionalHeadersOnDelete() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation deleteOp = new Operation();

        HeaderParameter ifMatch = new HeaderParameter();
        ifMatch.setName("If-Match");
        ifMatch.setSchema(new StringSchema());
        deleteOp.addParametersItem(ifMatch);

        PathItem pathItem = new PathItem();
        pathItem.setDelete(deleteOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasConditionalRequests()).isTrue();
    }

    @Test
    @DisplayName("should detect full compliance with all ETag features")
    void shouldDetectFullCompliance() {
        OpenAPI spec = createFullyCompliantSpec();

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.hasETagOnGet()).isTrue();
        assertThat(result.hasConditionalRequests()).isTrue();
        assertThat(result.has304Response()).isTrue();
        assertThat(result.isFullyCompliant()).isTrue();
    }

    @Test
    @DisplayName("should return false for isFullyCompliant when missing 304")
    void shouldReturnFalseWhenMissing304() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        // GET with ETag
        Operation getOp = new Operation();
        ApiResponse successResponse = new ApiResponse();
        Header etagHeader = new Header();
        etagHeader.setSchema(new StringSchema());
        successResponse.addHeaderObject("ETag", etagHeader);
        ApiResponses getResponses = new ApiResponses();
        getResponses.addApiResponse("200", successResponse);
        getOp.setResponses(getResponses);

        // PUT with If-Match
        Operation putOp = new Operation();
        HeaderParameter ifMatch = new HeaderParameter();
        ifMatch.setName("If-Match");
        ifMatch.setSchema(new StringSchema());
        putOp.addParametersItem(ifMatch);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);
        pathItem.setPut(putOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasETagOnGet()).isTrue();
        assertThat(result.hasConditionalRequests()).isTrue();
        assertThat(result.has304Response()).isFalse();
        assertThat(result.isFullyCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return none for endpoints without ETag support")
    void shouldReturnNoneForEndpointsWithoutETag() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        ApiResponse response = new ApiResponse();
        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should ignore non-header parameters")
    void shouldIgnoreNonHeaderParameters() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation putOp = new Operation();

        // Query parameter with name "If-Match" (should be ignored)
        HeaderParameter queryParam = new HeaderParameter();
        queryParam.setName("If-Match");
        queryParam.setIn("query"); // Not a header
        queryParam.setSchema(new StringSchema());
        putOp.addParametersItem(queryParam);

        PathItem pathItem = new PathItem();
        pathItem.setPut(putOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);

        ETagPattern result = ETagDetector.detect(spec);

        assertThat(result.hasConditionalRequests()).isFalse();
    }

    @Test
    @DisplayName("should use factory method none correctly")
    void shouldUseFactoryMethodNone() {
        ETagPattern result = ETagPattern.none();

        assertThat(result.hasSupport()).isFalse();
        assertThat(result.hasETagOnGet()).isFalse();
        assertThat(result.hasConditionalRequests()).isFalse();
        assertThat(result.has304Response()).isFalse();
        assertThat(result.isFullyCompliant()).isFalse();
    }

    // Helper methods

    private OpenAPI createSpecWithETagOnGet() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        ApiResponse response = new ApiResponse();

        Header etagHeader = new Header();
        etagHeader.setSchema(new StringSchema());
        response.addHeaderObject("ETag", etagHeader);

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);
        return spec;
    }

    private OpenAPI createSpecWith304Response() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();

        ApiResponse notModified = new ApiResponse();
        notModified.setDescription("Not Modified");

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("304", notModified);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);
        return spec;
    }

    private OpenAPI createSpecWithIfMatchOnPut() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation putOp = new Operation();

        HeaderParameter ifMatch = new HeaderParameter();
        ifMatch.setName("If-Match");
        ifMatch.setSchema(new StringSchema());
        putOp.addParametersItem(ifMatch);

        PathItem pathItem = new PathItem();
        pathItem.setPut(putOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);
        return spec;
    }

    private OpenAPI createFullyCompliantSpec() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        // GET with ETag and 304
        Operation getOp = new Operation();
        ApiResponse successResponse = new ApiResponse();
        Header etagHeader = new Header();
        etagHeader.setSchema(new StringSchema());
        successResponse.addHeaderObject("ETag", etagHeader);

        ApiResponse notModified = new ApiResponse();
        notModified.setDescription("Not Modified");

        ApiResponses getResponses = new ApiResponses();
        getResponses.addApiResponse("200", successResponse);
        getResponses.addApiResponse("304", notModified);
        getOp.setResponses(getResponses);

        // PUT with If-Match
        Operation putOp = new Operation();
        HeaderParameter ifMatch = new HeaderParameter();
        ifMatch.setName("If-Match");
        ifMatch.setSchema(new StringSchema());
        putOp.addParametersItem(ifMatch);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);
        pathItem.setPut(putOp);

        spec.getPaths().addPathItem("/users/{id}", pathItem);
        return spec;
    }
}
