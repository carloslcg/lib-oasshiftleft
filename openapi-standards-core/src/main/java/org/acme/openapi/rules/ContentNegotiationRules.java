package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Content negotiation and media type validation rules. */
public final class ContentNegotiationRules {

    private ContentNegotiationRules() {}

    /**
     * Rule: All endpoints MUST support application/json.
     *
     * <p>JSON is the industry standard for REST APIs. All successful response content types must
     * include application/json.
     */
    public static final class AllEndpointsSupportJsonRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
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

            // Check all successful responses (2xx)
            operation
                    .getResponses()
                    .forEach(
                            (statusCode, response) -> {
                                if (isSuccessResponse(statusCode)) {
                                    checkResponseSupportsJson(
                                            path, method, statusCode, response, violations);
                                }
                            });
        }

        private boolean isSuccessResponse(String statusCode) {
            try {
                var code = Integer.parseInt(statusCode);
                return code >= 200 && code < 300;
            } catch (NumberFormatException e) {
                // Handle 2XX pattern
                return statusCode.startsWith("2");
            }
        }

        private void checkResponseSupportsJson(
                String path,
                String method,
                String statusCode,
                ApiResponse response,
                List<Violation> violations) {
            var content = response.getContent();

            // No content is acceptable (e.g., 204 No Content)
            if (content == null || content.isEmpty()) {
                return;
            }

            // Check if application/json is present
            if (!content.containsKey("application/json")) {
                violations.add(
                        new Violation(
                                "allEndpointsSupportJson",
                                "All endpoints MUST support application/json",
                                "paths." + path + "." + method + ".responses." + statusCode,
                                null,
                                "Response content does not include application/json: "
                                        + content.keySet(),
                                "Add application/json to content types",
                                "Include application/json as a supported content type for this"
                                        + " response"));
            }
        }

        @Override
        public String name() {
            return "allEndpointsSupportJson";
        }
    }
}
