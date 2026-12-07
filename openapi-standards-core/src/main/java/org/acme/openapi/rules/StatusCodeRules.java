package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.acme.openapi.violations.Violation;

/** Validation rules for HTTP status code usage. */
public final class StatusCodeRules {

    private StatusCodeRules() {
        // Utility class
    }

    /**
     * Rule: Rate limiting MUST use 429 Too Many Requests status code with Retry-After header.
     *
     * <p>Rationale: 429 is the standard HTTP status code for rate limiting. Retry-After header
     * prevents thundering herd problems.
     */
    public static final class RateLimitMustIncludeRetryAfterRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : getOperations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (has429Response(operation) && !has429WithRetryAfter(operation)) {
                        violations.add(createViolation(path, method));
                    }
                }
            }

            return violations;
        }

        private Map<String, Operation> getOperations(PathItem pathItem) {
            return Map.of(
                    "get", pathItem.getGet() != null ? pathItem.getGet() : new Operation(),
                    "post", pathItem.getPost() != null ? pathItem.getPost() : new Operation(),
                    "put", pathItem.getPut() != null ? pathItem.getPut() : new Operation(),
                    "patch", pathItem.getPatch() != null ? pathItem.getPatch() : new Operation(),
                    "delete",
                            pathItem.getDelete() != null ? pathItem.getDelete() : new Operation());
        }

        private boolean has429Response(Operation operation) {
            return operation.getResponses() != null && operation.getResponses().containsKey("429");
        }

        private boolean has429WithRetryAfter(Operation operation) {
            if (!has429Response(operation)) {
                return false;
            }

            var response429 = operation.getResponses().get("429");
            return response429.getHeaders() != null
                    && (response429.getHeaders().containsKey("Retry-After")
                            || response429.getHeaders().containsKey("retry-after"));
        }

        private Violation createViolation(String path, String method) {
            return new Violation(
                    name(),
                    "429 Too Many Requests responses MUST include Retry-After header",
                    "paths." + path + "." + method + ".responses.429",
                    "429 response missing Retry-After header",
                    "429 response with Retry-After header",
                    "Add Retry-After header to 429 response (seconds or HTTP-date)");
        }

        @Override
        public String name() {
            return "rateLimitMustIncludeRetryAfter";
        }

        @Override
        public String description() {
            return "Validates that 429 responses include Retry-After header for rate limiting";
        }
    }

    /**
     * Rule: 503 Service Unavailable responses SHOULD include Retry-After header.
     *
     * <p>Rationale: Retry-After enables clients to intelligently schedule retries during planned
     * maintenance or temporary unavailability.
     */
    public static final class ServiceUnavailableMustIncludeRetryAfterRule
            implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : getOperations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (has503Response(operation) && !has503WithRetryAfter(operation)) {
                        violations.add(createViolation(path, method));
                    }
                }
            }

            return violations;
        }

        private Map<String, Operation> getOperations(PathItem pathItem) {
            return Map.of(
                    "get", pathItem.getGet() != null ? pathItem.getGet() : new Operation(),
                    "post", pathItem.getPost() != null ? pathItem.getPost() : new Operation(),
                    "put", pathItem.getPut() != null ? pathItem.getPut() : new Operation(),
                    "patch", pathItem.getPatch() != null ? pathItem.getPatch() : new Operation(),
                    "delete",
                            pathItem.getDelete() != null ? pathItem.getDelete() : new Operation());
        }

        private boolean has503Response(Operation operation) {
            return operation.getResponses() != null && operation.getResponses().containsKey("503");
        }

        private boolean has503WithRetryAfter(Operation operation) {
            if (!has503Response(operation)) {
                return false;
            }

            var response503 = operation.getResponses().get("503");
            return response503.getHeaders() != null
                    && (response503.getHeaders().containsKey("Retry-After")
                            || response503.getHeaders().containsKey("retry-after"));
        }

        private Violation createViolation(String path, String method) {
            return new Violation(
                    name(),
                    "503 Service Unavailable responses SHOULD include Retry-After header",
                    "paths." + path + "." + method + ".responses.503",
                    "503 response missing Retry-After header",
                    "503 response with Retry-After header",
                    "Add Retry-After header to 503 response for planned maintenance periods");
        }

        @Override
        public String name() {
            return "serviceUnavailableMustIncludeRetryAfter";
        }

        @Override
        public String description() {
            return "Validates that 503 responses include Retry-After header for maintenance";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
