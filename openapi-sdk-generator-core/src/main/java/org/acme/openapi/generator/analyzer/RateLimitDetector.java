package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Map;

/**
 * Detects rate limiting patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 10.1 recommends rate limiting with standard headers. This detector
 * identifies:
 *
 * <ul>
 *   <li><b>Standard rate limit headers</b>: X-RateLimit-Limit, X-RateLimit-Remaining,
 *       X-RateLimit-Reset
 *   <li><b>429 responses</b>: Proper "Too Many Requests" error responses
 *   <li><b>Retry-After header</b>: Guidance for retries in 429 responses
 * </ul>
 *
 * <p>Example manifesto-compliant rate limiting:
 *
 * <pre>{@code
 * /users:
 *   get:
 *     responses:
 *       '200':
 *         headers:
 *           X-RateLimit-Limit:
 *             schema: { type: integer }
 *           X-RateLimit-Remaining:
 *             schema: { type: integer }
 *           X-RateLimit-Reset:
 *             schema: { type: integer }
 *       '429':
 *         description: Too Many Requests
 *         headers:
 *           Retry-After:
 *             schema: { type: integer }
 * }</pre>
 *
 * @see RateLimitPattern
 */
public final class RateLimitDetector {

    private static final String[] RATE_LIMIT_HEADERS = {
        "X-RateLimit-Limit", "X-RateLimit-Remaining", "X-RateLimit-Reset"
    };
    private static final String RETRY_AFTER_HEADER = "Retry-After";
    private static final String TOO_MANY_REQUESTS = "429";

    private RateLimitDetector() {
        // Utility class
    }

    /**
     * Detects rate limiting patterns in the OpenAPI specification.
     *
     * <p>Scans all operations for rate limit headers in success responses and 429 responses.
     *
     * @param spec the OpenAPI specification to analyze
     * @return rate limit pattern detection result
     */
    public static RateLimitPattern detect(OpenAPI spec) {
        if (spec == null || spec.getPaths() == null) {
            return RateLimitPattern.none();
        }

        boolean hasRateLimitHeaders = false;
        boolean has429Response = false;
        boolean hasRetryAfter = false;

        for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
            PathItem pathItem = pathEntry.getValue();

            for (Operation operation : getAllOperations(pathItem)) {
                if (operation != null && operation.getResponses() != null) {
                    // Check 200 response for rate limit headers
                    ApiResponse successResponse = operation.getResponses().get("200");
                    if (successResponse != null
                            && successResponse.getHeaders() != null
                            && hasAllRateLimitHeaders(successResponse)) {
                        hasRateLimitHeaders = true;
                    }

                    // Check for 429 response
                    ApiResponse tooManyRequests = operation.getResponses().get(TOO_MANY_REQUESTS);
                    if (tooManyRequests != null) {
                        has429Response = true;

                        // Check for Retry-After header in 429 response
                        if (tooManyRequests.getHeaders() != null
                                && tooManyRequests.getHeaders().containsKey(RETRY_AFTER_HEADER)) {
                            hasRetryAfter = true;
                        }
                    }
                }
            }
        }

        boolean hasSupport = hasRateLimitHeaders || has429Response;
        return new RateLimitPattern(hasSupport, hasRateLimitHeaders, has429Response);
    }

    /**
     * Gets all operations from a path item.
     *
     * @param pathItem the path item
     * @return array of operations (GET, POST, PUT, DELETE, PATCH)
     */
    private static Operation[] getAllOperations(PathItem pathItem) {
        return new Operation[] {
            pathItem.getGet(),
            pathItem.getPost(),
            pathItem.getPut(),
            pathItem.getDelete(),
            pathItem.getPatch()
        };
    }

    /**
     * Checks if response has all standard rate limit headers.
     *
     * @param response the API response
     * @return true if all rate limit headers present
     */
    private static boolean hasAllRateLimitHeaders(ApiResponse response) {
        for (String headerName : RATE_LIMIT_HEADERS) {
            if (!response.getHeaders().containsKey(headerName)) {
                return false;
            }
        }
        return true;
    }
}
