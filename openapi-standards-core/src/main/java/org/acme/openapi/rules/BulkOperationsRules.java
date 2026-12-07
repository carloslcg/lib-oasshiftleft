package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Bulk/batch operation validation rules. */
public final class BulkOperationsRules {

    /** APIs SHOULD provide bulk operation endpoints for efficiency. */
    public static class BulkOperationsSupportedRule implements ValidationRule {

        @Override
        public String name() {
            return "bulkOperationsSupported";
        }

        @Override
        public String description() {
            return "APIs SHOULD provide bulk operation endpoints for efficiency";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            // Check for collection endpoints that might benefit from bulk operations
            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (isCollectionPath(path) && !path.contains("{")) {
                                    checkForBulkOperations(path, pathItem, violations);
                                }
                            });

            return violations;
        }

        private boolean isCollectionPath(String path) {
            var segments = path.split("/");
            if (segments.length == 0) return false;
            var lastSegment = segments[segments.length - 1];
            return lastSegment.length() > 1 && lastSegment.endsWith("s");
        }

        private void checkForBulkOperations(
                String path,
                io.swagger.v3.oas.models.PathItem pathItem,
                List<Violation> violations) {
            // Check if POST accepts array for bulk create
            var hasBulkCreate = false;
            if (pathItem.getPost() != null) {
                hasBulkCreate = acceptsArrayInput(pathItem.getPost());
            }

            // Check if PATCH exists for bulk update
            var hasBulkUpdate = pathItem.getPatch() != null;

            if (!hasBulkCreate && !hasBulkUpdate) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s", path),
                                "Collection endpoint missing bulk operation support",
                                "POST accepting array for bulk create, or PATCH for bulk update",
                                "Add bulk operation support: POST with array body for batch create, or PATCH for batch update"));
            }
        }

        private boolean acceptsArrayInput(Operation operation) {
            if (operation.getRequestBody() == null
                    || operation.getRequestBody().getContent() == null) {
                return false;
            }

            var jsonContent = operation.getRequestBody().getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) {
                return false;
            }

            return jsonContent.getSchema() instanceof ArraySchema;
        }
    }

    /** Bulk operations MUST enforce request size limits to prevent abuse. */
    public static class BulkRequestsHaveLimitsRule implements ValidationRule {

        @Override
        public String name() {
            return "bulkRequestsHaveLimits";
        }

        @Override
        public String description() {
            return "Bulk operations MUST enforce request size limits to prevent abuse";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPost() != null) {
                                    checkBulkLimits(path, "POST", pathItem.getPost(), violations);
                                }
                                if (pathItem.getPatch() != null) {
                                    checkBulkLimits(path, "PATCH", pathItem.getPatch(), violations);
                                }
                                if (pathItem.getDelete() != null) {
                                    checkBulkLimits(
                                            path, "DELETE", pathItem.getDelete(), violations);
                                }
                            });

            return violations;
        }

        private void checkBulkLimits(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getRequestBody() == null
                    || operation.getRequestBody().getContent() == null) {
                return;
            }

            var jsonContent = operation.getRequestBody().getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) {
                return;
            }

            var schema = jsonContent.getSchema();
            if (schema instanceof ArraySchema arraySchema) {
                var maxItems = arraySchema.getMaxItems();
                var has413Response =
                        operation.getResponses() != null
                                && operation.getResponses().containsKey("413");

                if (maxItems == null || maxItems <= 0 || !has413Response) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    String.format("paths.%s.%s", path, method.toLowerCase()),
                                    "Bulk operation missing size limits or 413 response",
                                    "Schema with maxItems property and 413 Payload Too Large response",
                                    "Add maxItems constraint (e.g., 100) to request body schema and document 413 response for exceeded limits"));
                }
            }
        }
    }

    /** Bulk operations SHOULD return detailed results for each item. */
    public static class BulkResponsesIncludeItemResultsRule implements ValidationRule {

        @Override
        public String name() {
            return "bulkResponsesIncludeItemResults";
        }

        @Override
        public String description() {
            return "Bulk operations SHOULD return detailed results for each item";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPost() != null
                                        && acceptsArrayInput(pathItem.getPost())) {
                                    checkBulkResponse(path, "POST", pathItem.getPost(), violations);
                                }
                                if (pathItem.getPatch() != null) {
                                    checkBulkResponse(
                                            path, "PATCH", pathItem.getPatch(), violations);
                                }
                            });

            return violations;
        }

        private boolean acceptsArrayInput(Operation operation) {
            if (operation.getRequestBody() == null
                    || operation.getRequestBody().getContent() == null) {
                return false;
            }

            var jsonContent = operation.getRequestBody().getContent().get("application/json");
            return jsonContent != null && jsonContent.getSchema() instanceof ArraySchema;
        }

        private void checkBulkResponse(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getResponses() == null) return;

            ApiResponse successResponse = null;
            if (operation.getResponses().containsKey("200")) {
                successResponse = operation.getResponses().get("200");
            } else if (operation.getResponses().containsKey("201")) {
                successResponse = operation.getResponses().get("201");
            } else if (operation.getResponses().containsKey("207")) {
                // 207 Multi-Status is good for bulk operations
                return;
            }

            if (successResponse == null || successResponse.getContent() == null) {
                return;
            }

            var jsonContent = successResponse.getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) {
                return;
            }

            var responseSchema = jsonContent.getSchema();
            if (responseSchema instanceof ObjectSchema objectSchema) {
                var properties = objectSchema.getProperties();
                if (properties == null
                        || !properties.containsKey("results") && !properties.containsKey("items")) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    String.format(
                                            "paths.%s.%s.responses", path, method.toLowerCase()),
                                    "Bulk response missing item-level results",
                                    "Response with 'results' or 'items' array containing per-item status/errors",
                                    "Add 'results' array to response with status and error details for each processed item"));
                }
            }
        }
    }

    /** Bulk operations SHOULD support partial success responses (207 Multi-Status). */
    public static class BulkOperationsSupportPartialSuccessRule implements ValidationRule {

        @Override
        public String name() {
            return "bulkOperationsSupportPartialSuccess";
        }

        @Override
        public String description() {
            return "Bulk operations SHOULD support partial success responses (207 Multi-Status)";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPost() != null
                                        && acceptsArrayInput(pathItem.getPost())) {
                                    checkPartialSuccess(
                                            path, "POST", pathItem.getPost(), violations);
                                }
                                if (pathItem.getPatch() != null
                                        && acceptsArrayInput(pathItem.getPatch())) {
                                    checkPartialSuccess(
                                            path, "PATCH", pathItem.getPatch(), violations);
                                }
                            });

            return violations;
        }

        private boolean acceptsArrayInput(Operation operation) {
            if (operation.getRequestBody() == null
                    || operation.getRequestBody().getContent() == null) {
                return false;
            }

            var jsonContent = operation.getRequestBody().getContent().get("application/json");
            return jsonContent != null && jsonContent.getSchema() instanceof ArraySchema;
        }

        private void checkPartialSuccess(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getResponses() == null || !operation.getResponses().containsKey("207")) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s.%s", path, method.toLowerCase()),
                                "Bulk operation missing 207 Multi-Status response",
                                "207 Multi-Status response for partial success scenarios",
                                "Add 207 Multi-Status response to handle cases where some items succeed and others fail"));
            }
        }
    }
}
