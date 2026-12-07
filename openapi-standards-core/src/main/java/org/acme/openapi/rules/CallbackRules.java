package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/**
 * Validation rules for callback schema definitions and documentation.
 *
 * <p>Callbacks (OpenAPI 3.0+) describe asynchronous, out-of-band requests that the API may make to
 * client-provided URLs. Proper schema validation ensures callbacks are well-documented and
 * type-safe.
 *
 * @see <a href="https://spec.openapis.org/oas/v3.0.3#callback-object">OpenAPI 3.0 Callbacks</a>
 */
public final class CallbackRules {

    private CallbackRules() {}

    /**
     * Validates that all callback request/response bodies have schema definitions.
     *
     * <p><strong>Requirement Level</strong>: SHOULD (Strong recommendation)
     *
     * <p><strong>Rationale</strong>: Callbacks without schemas make it difficult for client
     * developers to understand the structure of callback requests. Schema definitions enable:
     *
     * <ul>
     *   <li>Type-safe client code generation
     *   <li>Request/response validation
     *   <li>Better API documentation
     *   <li>Contract testing
     * </ul>
     *
     * <p><strong>Violation Example</strong>:
     *
     * <pre>{@code
     * callbacks:
     *   onData:
     *     '{$request.body#/callbackUrl}':
     *       post:
     *         requestBody:
     *           content:
     *             application/json: {}  # Missing schema - VIOLATION
     * }</pre>
     *
     * <p><strong>Compliant Example</strong>:
     *
     * <pre>{@code
     * callbacks:
     *   onData:
     *     '{$request.body#/callbackUrl}':
     *       post:
     *         requestBody:
     *           content:
     *             application/json:
     *               schema:
     *                 $ref: '#/components/schemas/CallbackPayload'
     * }</pre>
     *
     * @see <a href="https://swagger.io/docs/specification/v3_0/callbacks/">Swagger Callbacks
     *     Guide</a>
     */
    public static final class CallbackSchemaValidationRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem == null) {
                                    return;
                                }

                                pathItem.readOperations()
                                        .forEach(
                                                operation -> {
                                                    if (operation.getCallbacks() == null) {
                                                        return;
                                                    }

                                                    validateCallbacks(path, operation, violations);
                                                });
                            });

            return violations;
        }

        private void validateCallbacks(
                String path, Operation operation, List<Violation> violations) {
            var callbacks = operation.getCallbacks();

            for (var callbackEntry : callbacks.entrySet()) {
                var callbackName = callbackEntry.getKey();
                var callback = callbackEntry.getValue();

                if (callback == null) {
                    continue;
                }

                // Callbacks are maps of expressions to PathItems
                for (var expression : callback.entrySet()) {
                    var callbackExpression = expression.getKey();
                    var callbackPath = expression.getValue();

                    if (callbackPath == null) {
                        continue;
                    }

                    // Check all operations in the callback path
                    callbackPath
                            .readOperationsMap()
                            .forEach(
                                    (method, callbackOp) -> {
                                        if (callbackOp == null) {
                                            return;
                                        }

                                        // Validate request body schema
                                        validateRequestBody(
                                                path,
                                                callbackName,
                                                callbackExpression,
                                                method.name().toLowerCase(),
                                                callbackOp,
                                                violations);

                                        // Validate response schemas
                                        validateResponses(
                                                path,
                                                callbackName,
                                                callbackExpression,
                                                method.name().toLowerCase(),
                                                callbackOp,
                                                violations);
                                    });
                }
            }
        }

        private void validateRequestBody(
                String path,
                String callbackName,
                String expression,
                String method,
                Operation operation,
                List<Violation> violations) {
            var requestBody = operation.getRequestBody();
            if (requestBody == null || requestBody.getContent() == null) {
                return;
            }

            for (var mediaTypeEntry : requestBody.getContent().entrySet()) {
                var contentType = mediaTypeEntry.getKey();
                var mediaType = mediaTypeEntry.getValue();

                if (mediaType.getSchema() == null) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    String.format(
                                            "paths.%s.callbacks.%s['%s'].%s.requestBody.content['%s']",
                                            path, callbackName, expression, method, contentType),
                                    "Request body content without schema",
                                    "schema: {$ref: '#/components/schemas/CallbackPayload'}",
                                    "Add schema definition for callback request body. Define schema in components/schemas and reference it using $ref."));
                }
            }
        }

        private void validateResponses(
                String path,
                String callbackName,
                String expression,
                String method,
                Operation operation,
                List<Violation> violations) {
            if (operation.getResponses() == null) {
                return;
            }

            for (var responseEntry : operation.getResponses().entrySet()) {
                var statusCode = responseEntry.getKey();
                var response = responseEntry.getValue();

                if (response == null || response.getContent() == null) {
                    continue;
                }

                for (var mediaTypeEntry : response.getContent().entrySet()) {
                    var contentType = mediaTypeEntry.getKey();
                    var mediaType = mediaTypeEntry.getValue();

                    if (mediaType.getSchema() == null) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        String.format(
                                                "paths.%s.callbacks.%s['%s'].%s.responses['%s'].content['%s']",
                                                path,
                                                callbackName,
                                                expression,
                                                method,
                                                statusCode,
                                                contentType),
                                        "Response content without schema",
                                        "schema: {$ref: '#/components/schemas/CallbackResponse'}",
                                        "Add schema definition for callback response. Define schema in components/schemas and reference it using $ref."));
                    }
                }
            }
        }

        @Override
        public String name() {
            return "callbackSchemaValidation";
        }

        @Override
        public String description() {
            return "Callback request and response bodies SHOULD have schema definitions for type safety and documentation";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
