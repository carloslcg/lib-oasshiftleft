package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Rate limiting standards validation rules. */
public final class RateLimitingRules {

    private RateLimitingRules() {}

    /**
     * Rule: Responses SHOULD include rate limit information headers.
     *
     * <p>Proactive rate limit disclosure enables clients to implement backoff strategies before
     * hitting limits. Standard headers: X-RateLimit-Limit, X-RateLimit-Remaining,
     * X-RateLimit-Reset.
     */
    public static final class IncludesRateLimitHeadersRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        checkOperation(path, "get", pathItem.getGet(), violations);
                        checkOperation(path, "post", pathItem.getPost(), violations);
                        checkOperation(path, "put", pathItem.getPut(), violations);
                        checkOperation(path, "patch", pathItem.getPatch(), violations);
                        checkOperation(path, "delete", pathItem.getDelete(), violations);
                    });

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation == null || operation.getResponses() == null) {
                return;
            }

            // Check all successful responses for rate limit headers
            operation
                    .getResponses()
                    .forEach((statusCode, response) -> {
                        if (isSuccessResponse(statusCode)) {
                            checkRateLimitHeaders(path, method, statusCode, response, violations);
                        }
                    });
        }

        private boolean isSuccessResponse(String statusCode) {
            try {
                var code = Integer.parseInt(statusCode);
                return code >= 200 && code < 300;
            } catch (NumberFormatException e) {
                return statusCode.startsWith("2");
            }
        }

        private void checkRateLimitHeaders(
                String path,
                String method,
                String statusCode,
                ApiResponse response,
                List<Violation> violations) {
            var headers = response.getHeaders();

            if (headers == null || headers.isEmpty()) {
                violations.add(
                        new Violation(
                                "includesRateLimitHeaders",
                                "Responses SHOULD include rate limit headers",
                                "paths." + path + "." + method + ".responses." + statusCode,
                                null,
                                "No rate limit headers defined",
                                "Add X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset",
                                "Include rate limit headers to inform clients about usage limits"));
                return;
            }

            // Check for legacy X-RateLimit-* or standard IETF RateLimit* headers
            var hasLimit =
                    headers.containsKey("X-RateLimit-Limit")
                            || headers.containsKey("RateLimit-Limit")
                            || headers.containsKey("RateLimit");
            var hasRemaining =
                    headers.containsKey("X-RateLimit-Remaining")
                            || headers.containsKey("RateLimit-Remaining");
            var hasReset =
                    headers.containsKey("X-RateLimit-Reset")
                            || headers.containsKey("RateLimit-Reset")
                            || headers.containsKey("RateLimit-Policy");

            if (!hasLimit && !hasRemaining && !hasReset) {
                violations.add(
                        new Violation(
                                "includesRateLimitHeaders",
                                "Responses SHOULD include rate limit headers",
                                "paths." + path + "." + method + ".responses." + statusCode,
                                null,
                                "Missing rate limit headers: X-RateLimit-Limit, X-RateLimit-Remaining,"
                                        + " X-RateLimit-Reset",
                                "Add rate limit headers",
                                "Include X-RateLimit-Limit, X-RateLimit-Remaining, and"
                                        + " X-RateLimit-Reset headers"));
            }
        }

        @Override
        public String name() {
            return "includesRateLimitHeaders";
        }
    }

    /**
     * Rule: Rate limit exceeded MUST return 429 Too Many Requests.
     *
     * <p>When rate limits are exceeded, the API must return HTTP 429 status code with appropriate
     * Retry-After header.
     */
    public static final class Uses429OnExceededRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        checkOperation(path, "get", pathItem.getGet(), violations);
                        checkOperation(path, "post", pathItem.getPost(), violations);
                        checkOperation(path, "put", pathItem.getPut(), violations);
                        checkOperation(path, "patch", pathItem.getPatch(), violations);
                        checkOperation(path, "delete", pathItem.getDelete(), violations);
                    });

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation == null || operation.getResponses() == null) {
                return;
            }

            // Check if 429 response is defined
            if (!operation.getResponses().containsKey("429")) {
                violations.add(
                        new Violation(
                                "uses429OnExceeded",
                                "Operations MUST define 429 response for rate limiting",
                                "paths." + path + "." + method + ".responses",
                                null,
                                "No 429 response defined",
                                "Add 429 response with Retry-After header",
                                "Define 429 Too Many Requests response to handle rate limit"
                                        + " exceeded scenarios"));
            } else {
                // If 429 exists, verify it has Retry-After header
                var response429 = operation.getResponses().get("429");
                if (response429.getHeaders() == null
                        || !response429.getHeaders().containsKey("Retry-After")) {
                    violations.add(
                            new Violation(
                                    "uses429OnExceeded",
                                    "429 response SHOULD include Retry-After header",
                                    "paths." + path + "." + method + ".responses.429",
                                    null,
                                    "429 response missing Retry-After header",
                                    "Add Retry-After header to 429 response",
                                    "Include Retry-After header to inform clients when to retry"));
                }
            }
        }

        @Override
        public String name() {
            return "uses429OnExceeded";
        }
    }
}
