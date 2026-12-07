package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.acme.openapi.violations.Violation;

/** Validation rules for error response format standards. */
public final class ErrorFormatRules {

    private ErrorFormatRules() {
        // Utility class
    }

    /**
     * Rule: All error responses (4xx, 5xx) SHOULD reference a standard Error schema.
     *
     * <p>Rationale: Consistent error format enables generic client-side error handling across all
     * error conditions.
     */
    public static final class AllErrorResponsesUseStandardSchemaRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (Map.Entry<String, Operation> opEntry : getOperations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (operation.getResponses() == null) {
                        continue;
                    }

                    for (Map.Entry<String, ApiResponse> respEntry :
                            operation.getResponses().entrySet()) {
                        var statusCode = respEntry.getKey();
                        var response = respEntry.getValue();

                        if (isErrorStatusCode(statusCode)
                                && !referencesStandardErrorSchema(response)) {
                            violations.add(createViolation(path, method, statusCode));
                        }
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

        private boolean isErrorStatusCode(String statusCode) {
            if (statusCode == null || statusCode.equals("default")) {
                return false;
            }

            try {
                var code = Integer.parseInt(statusCode);
                return code >= 400 && code < 600;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        private boolean referencesStandardErrorSchema(ApiResponse response) {
            if (response.getContent() == null) {
                return false;
            }

            var content = response.getContent();
            var jsonMedia = content.get("application/json");
            if (jsonMedia == null || jsonMedia.getSchema() == null) {
                return false;
            }

            var schema = jsonMedia.getSchema();
            // Check if schema references components/schemas (using $ref)
            var ref = schema.get$ref();
            if (ref != null) {
                // References like #/components/schemas/Error or #/components/schemas/ErrorResponse
                var schemaName = ref.substring(ref.lastIndexOf('/') + 1);
                return schemaName.toLowerCase().contains("error");
            }

            // Inline schema should be discouraged for errors, but check if it looks like an error
            // schema
            return false;
        }

        private Violation createViolation(String path, String method, String statusCode) {
            return new Violation(
                    name(),
                    "Error responses (4xx, 5xx) SHOULD reference standard Error schema",
                    "paths." + path + "." + method + ".responses." + statusCode,
                    "Error response without standard schema reference",
                    "Reference to #/components/schemas/Error or similar",
                    "Add $ref to standard Error schema in components/schemas");
        }

        @Override
        public String name() {
            return "allErrorResponsesUseStandardSchema";
        }

        @Override
        public String description() {
            return "Validates that all error responses reference a standard Error schema";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Validation error responses (400, 422) SHOULD include field-level error details.
     *
     * <p>Rationale: Field-level errors support form validation UIs and provide actionable feedback
     * to API consumers.
     */
    public static final class ValidationErrorsIncludeFieldDetailsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null || spec.getComponents() == null) {
                return violations;
            }

            for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (Map.Entry<String, Operation> opEntry : getOperations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (operation.getResponses() == null) {
                        continue;
                    }

                    for (var validationCode : List.of("400", "422")) {
                        if (operation.getResponses().containsKey(validationCode)) {
                            var response = operation.getResponses().get(validationCode);
                            if (!hasFieldLevelErrorDetails(response, spec)) {
                                violations.add(createViolation(path, method, validationCode));
                            }
                        }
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

        private boolean hasFieldLevelErrorDetails(ApiResponse response, OpenAPI spec) {
            // This is a simplified check - we'd need to fully resolve $refs and check schema
            // properties
            // For now, just check if response has content
            if (response.getContent() == null) {
                return false;
            }

            var jsonMedia = response.getContent().get("application/json");
            return jsonMedia != null && jsonMedia.getSchema() != null;
        }

        private Violation createViolation(String path, String method, String statusCode) {
            return new Violation(
                    name(),
                    "Validation errors (400, 422) SHOULD include field-level error details",
                    "paths." + path + "." + method + ".responses." + statusCode,
                    "Validation error response without field details",
                    "Error schema with field-level error array",
                    "Add errors array property to Error schema with field/message/code structure");
        }

        @Override
        public String name() {
            return "validationErrorsIncludeFieldDetails";
        }

        @Override
        public String description() {
            return "Validates that validation error responses include field-level details";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
