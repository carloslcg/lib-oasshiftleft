package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Idempotency validation rules. */
public final class IdempotencyRules {

    /**
     * Mutation operations (POST, PUT, PATCH, DELETE) SHOULD support idempotency keys to prevent
     * duplicate operations.
     */
    public static class MutationOperationsIncludeIdempotencyKeyRule implements ValidationRule {

        @Override
        public String name() {
            return "mutationOperationsIncludeIdempotencyKey";
        }

        @Override
        public String description() {
            return "Mutation operations SHOULD support idempotency keys to prevent duplicate operations";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                checkOperation(path, "POST", pathItem.getPost(), violations);
                                checkOperation(path, "PUT", pathItem.getPut(), violations);
                                checkOperation(path, "PATCH", pathItem.getPatch(), violations);
                                checkOperation(path, "DELETE", pathItem.getDelete(), violations);
                            });

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation == null) return;

            var hasIdempotencyKey = false;
            if (operation.getParameters() != null) {
                hasIdempotencyKey =
                        operation.getParameters().stream()
                                .anyMatch(
                                        p ->
                                                "header".equals(p.getIn())
                                                        && isIdempotencyKeyHeader(p.getName()));
            }

            if (!hasIdempotencyKey) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s.%s", path, method.toLowerCase()),
                                "Mutation operation missing idempotency key support",
                                "Header parameter named 'Idempotency-Key' or 'X-Idempotency-Key'",
                                "Add Idempotency-Key header parameter to support safe retries and prevent duplicate operations"));
            }
        }

        private boolean isIdempotencyKeyHeader(String name) {
            return name != null
                    && (name.equalsIgnoreCase("Idempotency-Key")
                            || name.equalsIgnoreCase("X-Idempotency-Key"));
        }
    }

    /** Operations SHOULD document their idempotent behavior. */
    public static class IdempotentOperationsDocumentedRule implements ValidationRule {

        @Override
        public String name() {
            return "idempotentOperationsDocumented";
        }

        @Override
        public String description() {
            return "Operations SHOULD document their idempotent behavior";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                // Check idempotent methods
                                checkIdempotentOperation(
                                        path, "GET", pathItem.getGet(), violations);
                                checkIdempotentOperation(
                                        path, "PUT", pathItem.getPut(), violations);
                                checkIdempotentOperation(
                                        path, "DELETE", pathItem.getDelete(), violations);

                                // Check POST for idempotency documentation if key is present
                                if (pathItem.getPost() != null
                                        && hasIdempotencyKey(pathItem.getPost())) {
                                    checkIdempotentOperation(
                                            path, "POST", pathItem.getPost(), violations);
                                }
                            });

            return violations;
        }

        private void checkIdempotentOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation == null) return;

            var description = operation.getDescription();
            var documentsIdempotency =
                    description != null
                            && (description.toLowerCase().contains("idempotent")
                                    || description.toLowerCase().contains("safe to retry")
                                    || description.toLowerCase().contains("duplicate"));

            if (!documentsIdempotency) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s.%s", path, method.toLowerCase()),
                                "Operation missing idempotency documentation",
                                "Description explaining idempotent behavior and retry safety",
                                "Document that this operation is idempotent and safe to retry, or explain duplicate request handling"));
            }
        }

        private boolean hasIdempotencyKey(Operation operation) {
            if (operation.getParameters() == null) return false;
            return operation.getParameters().stream()
                    .anyMatch(
                            p ->
                                    "header".equals(p.getIn())
                                            && p.getName() != null
                                            && (p.getName().equalsIgnoreCase("Idempotency-Key")
                                                    || p.getName()
                                                            .equalsIgnoreCase(
                                                                    "X-Idempotency-Key")));
        }
    }

    /**
     * POST operations for creation SHOULD support idempotency to prevent duplicate resource
     * creation.
     */
    public static class PostCreationSupportsIdempotencyRule implements ValidationRule {

        @Override
        public String name() {
            return "postCreationSupportsIdempotency";
        }

        @Override
        public String description() {
            return "POST creation operations SHOULD support idempotency to prevent duplicate resources";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new java.util.ArrayList<Violation>();

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPost() != null) {
                                    checkPostCreation(path, pathItem.getPost(), violations);
                                }
                            });

            return violations;
        }

        private void checkPostCreation(
                String path, Operation operation, List<Violation> violations) {
            // Check if this is a creation endpoint (returns 201)
            if (operation.getResponses() == null || !operation.getResponses().containsKey("201")) {
                return;
            }

            var hasIdempotencyKey = false;
            var has409Response = operation.getResponses().containsKey("409");

            if (operation.getParameters() != null) {
                hasIdempotencyKey =
                        operation.getParameters().stream()
                                .anyMatch(
                                        p ->
                                                "header".equals(p.getIn())
                                                        && isIdempotencyKeyHeader(p.getName()));
            }

            if (!hasIdempotencyKey || !has409Response) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s.post", path),
                                "POST creation missing complete idempotency support",
                                "Idempotency-Key header parameter and 409 Conflict response",
                                "Add Idempotency-Key header and 409 response to handle duplicate creation requests safely"));
            }
        }

        private boolean isIdempotencyKeyHeader(String name) {
            return name != null
                    && (name.equalsIgnoreCase("Idempotency-Key")
                            || name.equalsIgnoreCase("X-Idempotency-Key"));
        }
    }
}
