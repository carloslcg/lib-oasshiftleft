package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RateLimitDetector")
class RateLimitDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return none when spec is null")
    void shouldReturnNoneWhenSpecIsNull() {
        RateLimitPattern result = RateLimitDetector.detect(null);

        assertThat(result.hasSupport()).isFalse();
        assertThat(result.hasStandardHeaders()).isFalse();
        assertThat(result.has429Response()).isFalse();
    }

    @Test
    @DisplayName("should return none when paths are null")
    void shouldReturnNoneWhenPathsAreNull() {
        OpenAPI spec = new OpenAPI();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should detect standard rate limit headers")
    void shouldDetectStandardRateLimitHeaders() {
        OpenAPI spec = createSpecWithRateLimitHeaders();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.hasStandardHeaders()).isTrue();
    }

    @Test
    @DisplayName("should detect 429 response")
    void shouldDetect429Response() {
        OpenAPI spec = createSpecWith429Response();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.has429Response()).isTrue();
    }

    @Test
    @DisplayName("should detect full compliance with headers and 429")
    void shouldDetectFullCompliance() {
        OpenAPI spec = createFullyCompliantSpec();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasSupport()).isTrue();
        assertThat(result.hasStandardHeaders()).isTrue();
        assertThat(result.has429Response()).isTrue();
        assertThat(result.isFullyCompliant()).isTrue();
    }

    @Test
    @DisplayName("should return false for isFullyCompliant when missing 429")
    void shouldReturnFalseWhenMissing429() {
        OpenAPI spec = createSpecWithRateLimitHeaders();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasStandardHeaders()).isTrue();
        assertThat(result.has429Response()).isFalse();
        assertThat(result.isFullyCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return false for isFullyCompliant when missing headers")
    void shouldReturnFalseWhenMissingHeaders() {
        OpenAPI spec = createSpecWith429Response();

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasStandardHeaders()).isFalse();
        assertThat(result.has429Response()).isTrue();
        assertThat(result.isFullyCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return none when rate limit headers are incomplete")
    void shouldReturnNoneWhenHeadersIncomplete() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        ApiResponse response = new ApiResponse();

        // Only 2 of 3 required headers
        Header limitHeader = new Header();
        limitHeader.setSchema(new IntegerSchema());
        response.addHeaderObject("X-RateLimit-Limit", limitHeader);

        Header remainingHeader = new Header();
        remainingHeader.setSchema(new IntegerSchema());
        response.addHeaderObject("X-RateLimit-Remaining", remainingHeader);

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasStandardHeaders()).isFalse();
    }

    @Test
    @DisplayName("should check all HTTP methods for rate limit patterns")
    void shouldCheckAllHttpMethods() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        // Create POST operation with rate limit headers
        Operation postOp = new Operation();
        ApiResponse response = createResponseWithRateLimitHeaders();
        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        postOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setPost(postOp);

        spec.getPaths().addPathItem("/users", pathItem);

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasStandardHeaders()).isTrue();
    }

    @Test
    @DisplayName("should return none for endpoints without rate limiting")
    void shouldReturnNoneForEndpointsWithoutRateLimiting() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        ApiResponse response = new ApiResponse();
        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);

        RateLimitPattern result = RateLimitDetector.detect(spec);

        assertThat(result.hasSupport()).isFalse();
    }

    @Test
    @DisplayName("should use factory method none correctly")
    void shouldUseFactoryMethodNone() {
        RateLimitPattern result = RateLimitPattern.none();

        assertThat(result.hasSupport()).isFalse();
        assertThat(result.hasStandardHeaders()).isFalse();
        assertThat(result.has429Response()).isFalse();
        assertThat(result.isFullyCompliant()).isFalse();
    }

    // Helper methods

    private OpenAPI createSpecWithRateLimitHeaders() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        ApiResponse response = createResponseWithRateLimitHeaders();

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", response);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);
        return spec;
    }

    private OpenAPI createSpecWith429Response() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();

        ApiResponse tooManyRequests = new ApiResponse();
        tooManyRequests.setDescription("Too Many Requests");

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("429", tooManyRequests);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);
        return spec;
    }

    private OpenAPI createFullyCompliantSpec() {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();

        // Add 200 response with rate limit headers
        ApiResponse successResponse = createResponseWithRateLimitHeaders();

        // Add 429 response
        ApiResponse tooManyRequests = new ApiResponse();
        tooManyRequests.setDescription("Too Many Requests");

        ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", successResponse);
        responses.addApiResponse("429", tooManyRequests);
        getOp.setResponses(responses);

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);
        return spec;
    }

    private ApiResponse createResponseWithRateLimitHeaders() {
        ApiResponse response = new ApiResponse();

        Header limitHeader = new Header();
        limitHeader.setSchema(new IntegerSchema());
        response.addHeaderObject("X-RateLimit-Limit", limitHeader);

        Header remainingHeader = new Header();
        remainingHeader.setSchema(new IntegerSchema());
        response.addHeaderObject("X-RateLimit-Remaining", remainingHeader);

        Header resetHeader = new Header();
        resetHeader.setSchema(new IntegerSchema());
        response.addHeaderObject("X-RateLimit-Reset", resetHeader);

        return response;
    }
}
