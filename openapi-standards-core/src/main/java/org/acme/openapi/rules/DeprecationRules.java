package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** API deprecation and lifecycle management validation rules. */
public final class DeprecationRules {

    private DeprecationRules() {}

    /**
     * Rule: Deprecated operations MUST include Sunset header.
     *
     * <p>Operations marked as deprecated must include the Sunset HTTP header (RFC 8594) indicating
     * when the endpoint will be removed.
     */
    public static final class DeprecatedOperationsMustHaveSunsetHeaderRule
            implements ValidationRule {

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
            if (operation == null) {
                return;
            }

            if (Boolean.TRUE.equals(operation.getDeprecated())) {
                var successResponse = getSuccessResponse(operation);
                if (successResponse == null || !hasSunsetHeader(successResponse)) {
                    violations.add(
                            new Violation(
                                    "deprecatedOperationsMustHaveSunsetHeader",
                                    "Deprecated operations MUST include Sunset header",
                                    "paths." + path + "." + method,
                                    null,
                                    "deprecated: true without Sunset header",
                                    "Add Sunset header to response",
                                    "Add Sunset header (RFC 8594) indicating when this endpoint"
                                            + " will be removed"));
                }
            }
        }

        private ApiResponse getSuccessResponse(Operation operation) {
            if (operation.getResponses() == null) {
                return null;
            }
            for (var code : List.of("200", "201", "204")) {
                var response = operation.getResponses().get(code);
                if (response != null) {
                    return response;
                }
            }
            return null;
        }

        private boolean hasSunsetHeader(ApiResponse response) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase("sunset"));
        }

        @Override
        public String name() {
            return "deprecatedOperationsMustHaveSunsetHeader";
        }
    }

    /**
     * Rule: Deprecated operations SHOULD include Deprecation header.
     *
     * <p>In addition to the Sunset header, deprecated operations should include the Deprecation
     * header for immediate deprecation notice.
     */
    public static final class DeprecationHeaderIncludedRule implements ValidationRule {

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
            if (operation == null) {
                return;
            }

            if (Boolean.TRUE.equals(operation.getDeprecated())) {
                var successResponse = getSuccessResponse(operation);
                if (successResponse == null || !hasDeprecationHeader(successResponse)) {
                    violations.add(
                            new Violation(
                                    "deprecationHeaderIncluded",
                                    "Deprecated operations SHOULD include Deprecation header",
                                    "paths." + path + "." + method + ".responses",
                                    null,
                                    "No Deprecation header",
                                    "Add Deprecation header",
                                    "Add Deprecation header (e.g., 'Deprecation: true') to signal"
                                            + " deprecation"));
                }
            }
        }

        private ApiResponse getSuccessResponse(Operation operation) {
            if (operation.getResponses() == null) {
                return null;
            }
            for (var code : List.of("200", "201", "204")) {
                var response = operation.getResponses().get(code);
                if (response != null) {
                    return response;
                }
            }
            return null;
        }

        private boolean hasDeprecationHeader(ApiResponse response) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase("deprecation"));
        }

        @Override
        public String name() {
            return "deprecationHeaderIncluded";
        }
    }

    /**
     * Rule: Deprecated operations SHOULD provide migration guidance.
     *
     * <p>Deprecated operations should document alternatives via description, x-migration-guide
     * extension, or Link headers to help consumers migrate.
     */
    public static final class DeprecatedOperationsShouldProvideAlternativeRule
            implements ValidationRule {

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
            if (operation == null) {
                return;
            }

            if (Boolean.TRUE.equals(operation.getDeprecated())) {
                var hasMigrationGuide = hasMigrationGuidance(operation);

                if (!hasMigrationGuide) {
                    violations.add(
                            new Violation(
                                    "deprecatedOperationsShouldProvideAlternative",
                                    "Deprecated operations SHOULD provide migration guidance",
                                    "paths." + path + "." + method,
                                    null,
                                    "No migration guidance found",
                                    "Add x-migration-guide or update description",
                                    "Provide migration guidance via x-migration-guide extension,"
                                            + " description mentioning alternatives, or Link"
                                            + " headers"));
                }
            }
        }

        private boolean hasMigrationGuidance(Operation operation) {
            // Check for x-migration-guide extension
            if (operation.getExtensions() != null
                    && operation.getExtensions().containsKey("x-migration-guide")) {
                return true;
            }

            // Check for migration keywords in description
            if (operation.getDescription() != null) {
                var desc = operation.getDescription().toLowerCase();
                return desc.contains("use")
                        || desc.contains("migrate")
                        || desc.contains("replace")
                        || desc.contains("instead")
                        || desc.contains("alternative");
            }

            // Check for Link header in success response
            var successResponse = getSuccessResponse(operation);
            if (successResponse != null && hasLinkHeader(successResponse)) {
                return true;
            }

            return false;
        }

        private ApiResponse getSuccessResponse(Operation operation) {
            if (operation.getResponses() == null) {
                return null;
            }
            for (var code : List.of("200", "201", "204")) {
                var response = operation.getResponses().get(code);
                if (response != null) {
                    return response;
                }
            }
            return null;
        }

        private boolean hasLinkHeader(ApiResponse response) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase("link"));
        }

        @Override
        public String name() {
            return "deprecatedOperationsShouldProvideAlternative";
        }
    }
}
