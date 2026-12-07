package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Validation rules for HTTP method semantics. */
public final class HttpMethodRules {

    private HttpMethodRules() {
        // Utility class
    }

    /**
     * Rule: GET requests MUST NOT include request bodies.
     *
     * <p>Rationale: HTTP specification prohibits GET with request body. Many proxies, caches, and
     * clients reject or strip bodies from GET requests.
     */
    public static final class GetCannotHaveRequestBodyRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getGet() != null) {
                    var getOp = pathItem.getGet();
                    if (hasRequestBody(getOp)) {
                        violations.add(createViolation(path, "GET"));
                    }
                }
            }

            return violations;
        }

        private boolean hasRequestBody(Operation operation) {
            var requestBody = operation.getRequestBody();
            return requestBody != null && requestBody.getContent() != null;
        }

        private Violation createViolation(String path, String method) {
            return new Violation(
                    name(),
                    "GET requests MUST NOT include request bodies",
                    "paths." + path + "." + method.toLowerCase(),
                    "GET with requestBody",
                    "GET without requestBody",
                    "Remove requestBody from GET operation");
        }

        @Override
        public String name() {
            return "getCannotHaveRequestBody";
        }

        @Override
        public String description() {
            return "Validates that GET operations do not include request bodies";
        }
    }

    /**
     * Rule: POST creation operations SHOULD return 201 Created with Location header.
     *
     * <p>Rationale: 201 provides explicit creation semantics. Location header enables clients to
     * retrieve the created resource without parsing response bodies.
     */
    public static final class PostCreationReturns201WithLocationRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getPost() != null) {
                    var postOp = pathItem.getPost();

                    // Check if this looks like a creation operation
                    if (isLikelyCreationOperation(path, postOp)) {
                        if (!has201Response(postOp)) {
                            violations.add(createViolation(path, "missing 201 response"));
                        } else if (!has201WithLocationHeader(postOp)) {
                            violations.add(
                                    createViolation(path, "201 response missing Location header"));
                        }
                    }
                }
            }

            return violations;
        }

        private boolean isLikelyCreationOperation(String path, Operation operation) {
            // POST to collection endpoint is likely a creation
            // e.g., POST /users, POST /v1/products
            return !path.contains("{");
        }

        private boolean has201Response(Operation operation) {
            return operation.getResponses() != null && operation.getResponses().containsKey("201");
        }

        private boolean has201WithLocationHeader(Operation operation) {
            if (!has201Response(operation)) {
                return false;
            }

            var response201 = operation.getResponses().get("201");
            return response201.getHeaders() != null
                    && response201.getHeaders().containsKey("Location");
        }

        private Violation createViolation(String path, String issue) {
            return new Violation(
                    name(),
                    "POST creation operations SHOULD return 201 Created with Location header",
                    "paths." + path + ".post",
                    issue,
                    "201 response with Location header",
                    "Add 201 response with Location header to indicate created resource URI");
        }

        @Override
        public String name() {
            return "postCreationReturns201WithLocation";
        }

        @Override
        public String description() {
            return "Validates that POST creation operations return 201 with Location header";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: DELETE operations MUST be idempotent.
     *
     * <p>Rationale: Idempotency ensures safe retry behavior. Deleting a non-existent resource
     * should return consistent status (204 or 404), not 500.
     */
    public static final class DeleteMustBeIdempotentRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getDelete() != null) {
                    var deleteOp = pathItem.getDelete();

                    if (!hasIdempotentDeleteResponses(deleteOp)) {
                        violations.add(createViolation(path));
                    }
                }
            }

            return violations;
        }

        private boolean hasIdempotentDeleteResponses(Operation operation) {
            if (operation.getResponses() == null) {
                return false;
            }

            // DELETE should handle both success (204/200) and not-found (404) consistently
            var hasSuccessResponse =
                    operation.getResponses().containsKey("204")
                            || operation.getResponses().containsKey("200");
            var handles404 = operation.getResponses().containsKey("404");

            return hasSuccessResponse && handles404;
        }

        private Violation createViolation(String path) {
            return new Violation(
                    name(),
                    "DELETE operations MUST be idempotent (handle 204/404 consistently)",
                    "paths." + path + ".delete",
                    "Missing idempotent response handling",
                    "Responses: 204 (success), 404 (not found)",
                    "Add both 204 and 404 responses to ensure idempotent behavior");
        }

        @Override
        public String name() {
            return "deleteMustBeIdempotent";
        }

        @Override
        public String description() {
            return "Validates that DELETE operations handle success and not-found consistently";
        }
    }

    /**
     * Rule: GET requests MUST be safe (no side effects) and idempotent.
     *
     * <p>Rationale: HTTP specification requires GET safety. Caching, prefetching, and link crawlers
     * assume GET operations are safe.
     */
    public static final class GetMustBeSafeAndIdempotentRule implements ValidationRule {

        private static final String[] UNSAFE_VERBS = {
            "activate",
            "deactivate",
            "enable",
            "disable",
            "delete",
            "remove",
            "create",
            "update",
            "execute",
            "run",
            "trigger",
            "send",
            "submit",
            "process"
        };

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getGet() != null) {
                    if (pathContainsUnsafeVerbs(path)) {
                        violations.add(createViolation(path));
                    }
                }
            }

            return violations;
        }

        private boolean pathContainsUnsafeVerbs(String path) {
            var lowerPath = path.toLowerCase();
            for (var verb : UNSAFE_VERBS) {
                if (lowerPath.contains(verb)) {
                    return true;
                }
            }
            return false;
        }

        private Violation createViolation(String path) {
            return new Violation(
                    name(),
                    "GET requests MUST be safe (no side effects) and idempotent",
                    "paths." + path + ".get",
                    "GET operation appears to have side effects",
                    "Use POST/PUT/PATCH/DELETE for mutations",
                    "Change to appropriate mutative HTTP method (POST, PUT, PATCH, or DELETE)");
        }

        @Override
        public String name() {
            return "getMustBeSafeAndIdempotent";
        }

        @Override
        public String description() {
            return "Validates that GET operations do not perform mutations or side effects";
        }
    }

    /**
     * Rule: PUT operations MUST replace the entire resource.
     *
     * <p>Rationale: PUT semantics require full resource replacement. Use PATCH for partial updates.
     */
    public static final class PutMustReplaceEntireResourceRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getPut() != null) {
                    var putOp = pathItem.getPut();

                    // Check if description/summary suggests partial update
                    if (appearsToBePartialUpdate(putOp)) {
                        violations.add(createViolation(path));
                    }
                }
            }

            return violations;
        }

        private boolean appearsToBePartialUpdate(Operation operation) {
            var description = getOperationText(operation).toLowerCase();
            return description.contains("partial")
                    || description.contains("update field")
                    || description.contains("modify specific")
                    || description.contains("change only");
        }

        private String getOperationText(Operation operation) {
            var text = new StringBuilder();
            if (operation.getSummary() != null) {
                text.append(operation.getSummary()).append(" ");
            }
            if (operation.getDescription() != null) {
                text.append(operation.getDescription());
            }
            return text.toString();
        }

        private Violation createViolation(String path) {
            return new Violation(
                    name(),
                    "PUT operations MUST replace the entire resource (use PATCH for partial updates)",
                    "paths." + path + ".put",
                    "PUT operation appears to perform partial update",
                    "Use PATCH for partial updates",
                    "Change to PATCH if updating specific fields, or ensure PUT replaces entire resource");
        }

        @Override
        public String name() {
            return "putMustReplaceEntireResource";
        }

        @Override
        public String description() {
            return "Validates that PUT operations replace entire resources, not partial updates";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: PATCH operations MUST perform partial updates.
     *
     * <p>Rationale: PATCH semantics require partial updates. Use PUT for full replacement.
     */
    public static final class PatchMustBePartialUpdateRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem.getPatch() != null) {
                    var patchOp = pathItem.getPatch();

                    // Check if description suggests full replacement
                    if (appearsToBeFullReplacement(patchOp)) {
                        violations.add(createViolation(path));
                    }
                }
            }

            return violations;
        }

        private boolean appearsToBeFullReplacement(Operation operation) {
            var description = getOperationText(operation).toLowerCase();
            return description.contains("replace entire")
                    || description.contains("full replacement")
                    || description.contains("replace all");
        }

        private String getOperationText(Operation operation) {
            var text = new StringBuilder();
            if (operation.getSummary() != null) {
                text.append(operation.getSummary()).append(" ");
            }
            if (operation.getDescription() != null) {
                text.append(operation.getDescription());
            }
            return text.toString();
        }

        private Violation createViolation(String path) {
            return new Violation(
                    name(),
                    "PATCH operations MUST perform partial updates (use PUT for full replacement)",
                    "paths." + path + ".patch",
                    "PATCH operation appears to perform full replacement",
                    "Use PUT for full resource replacement",
                    "Change to PUT if replacing entire resource, or ensure PATCH updates specific fields");
        }

        @Override
        public String name() {
            return "patchMustBePartialUpdate";
        }

        @Override
        public String description() {
            return "Validates that PATCH operations perform partial updates, not full replacement";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
