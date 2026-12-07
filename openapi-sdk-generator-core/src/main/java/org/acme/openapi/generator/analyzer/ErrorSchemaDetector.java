package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.util.Map;

/**
 * Detects standard error response schemas in OpenAPI specifications.
 *
 * <p>Manifesto Section 4.1 requires a consistent error format across all error responses (4xx,
 * 5xx). The standard error schema must include:
 *
 * <ul>
 *   <li><b>code</b> (required): Machine-readable error identifier (e.g., "INVALID_EMAIL")
 *   <li><b>message</b> (required): Human-readable error description
 *   <li><b>errors</b> (optional): Array of field-level validation errors for 422 responses
 * </ul>
 *
 * <p>This detector scans components/schemas for schemas named "Error", "ErrorResponse", "ApiError",
 * or similar variations, and validates their structure.
 *
 * <p>Example compliant schema:
 *
 * <pre>{@code
 * components:
 *   schemas:
 *     Error:
 *       type: object
 *       required: [code, message]
 *       properties:
 *         code:
 *           type: string
 *           example: VALIDATION_ERROR
 *         message:
 *           type: string
 *           example: The request contains invalid data
 *         errors:
 *           type: array
 *           items:
 *             type: object
 *             properties:
 *               field: { type: string }
 *               message: { type: string }
 * }</pre>
 *
 * @see ErrorSchema
 */
public final class ErrorSchemaDetector {

    private static final String[] ERROR_SCHEMA_NAMES = {
        "Error", "ErrorResponse", "ApiError", "ProblemDetails", "ErrorDetail"
    };

    private ErrorSchemaDetector() {
        // Utility class
    }

    /**
     * Detects standard error schema in the OpenAPI specification.
     *
     * <p>Returns {@link ErrorSchema#notFound()} if:
     *
     * <ul>
     *   <li>No components/schemas section exists
     *   <li>No error schema with standard name is found
     *   <li>Found schema doesn't have required 'code' and 'message' properties
     * </ul>
     *
     * @param spec the OpenAPI specification to analyze
     * @return error schema detection result
     */
    public static ErrorSchema detect(OpenAPI spec) {
        if (spec == null || spec.getComponents() == null) {
            return ErrorSchema.notFound();
        }

        Map<String, Schema> schemas = spec.getComponents().getSchemas();
        if (schemas == null || schemas.isEmpty()) {
            return ErrorSchema.notFound();
        }

        // Search for error schemas by name
        for (String errorName : ERROR_SCHEMA_NAMES) {
            Schema<?> errorSchema = schemas.get(errorName);
            if (errorSchema != null && isValidErrorSchema(errorSchema)) {
                boolean hasFieldErrors = hasFieldErrorsProperty(errorSchema);
                return ErrorSchema.compliant(errorName, hasFieldErrors);
            }
        }

        return ErrorSchema.notFound();
    }

    /**
     * Validates that a schema has the required error format structure.
     *
     * <p>A valid error schema must:
     *
     * <ul>
     *   <li>Be an object type
     *   <li>Have a 'code' property (string)
     *   <li>Have a 'message' property (string)
     * </ul>
     *
     * @param schema the schema to validate
     * @return true if schema has required error properties
     */
    private static boolean isValidErrorSchema(Schema<?> schema) {
        if (schema == null || schema.getProperties() == null) {
            return false;
        }

        Map<String, Schema> properties = schema.getProperties();

        // Check for 'code' property
        Schema<?> codeProperty = properties.get("code");
        if (codeProperty == null || !"string".equals(codeProperty.getType())) {
            return false;
        }

        // Check for 'message' property
        Schema<?> messageProperty = properties.get("message");
        if (messageProperty == null || !"string".equals(messageProperty.getType())) {
            return false;
        }

        return true;
    }

    /**
     * Checks if the error schema includes field-level validation errors.
     *
     * <p>Field-level errors are typically an array property named "errors", "fieldErrors",
     * "validationErrors", or "details".
     *
     * @param schema the error schema to check
     * @return true if field-level errors property exists
     */
    private static boolean hasFieldErrorsProperty(Schema<?> schema) {
        if (schema.getProperties() == null) {
            return false;
        }

        Map<String, Schema> properties = schema.getProperties();

        // Check common field error property names
        for (String fieldErrorName :
                new String[] {"errors", "fieldErrors", "validationErrors", "details"}) {
            Schema<?> property = properties.get(fieldErrorName);
            if (property != null && "array".equals(property.getType())) {
                return true;
            }
        }

        return false;
    }
}
