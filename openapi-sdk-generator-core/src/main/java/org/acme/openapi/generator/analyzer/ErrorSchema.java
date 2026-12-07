package org.acme.openapi.generator.analyzer;

import java.util.Optional;

/**
 * Error response format analysis result.
 *
 * <p>Manifesto Section 4.1 requires a standard error schema with:
 *
 * <ul>
 *   <li>Error code (machine-readable identifier)
 *   <li>Error message (human-readable description)
 *   <li>Optional field-level errors for validation failures (422 responses)
 * </ul>
 *
 * <p>Example compliant error schema:
 *
 * <pre>{@code
 * Error:
 *   type: object
 *   required: [code, message]
 *   properties:
 *     code:
 *       type: string
 *       description: Machine-readable error code
 *     message:
 *       type: string
 *       description: Human-readable error message
 *     errors:
 *       type: array
 *       description: Field-level validation errors
 *       items:
 *         type: object
 *         properties:
 *           field: { type: string }
 *           message: { type: string }
 * }</pre>
 *
 * @param isManifestoCompliant true if a standard Error schema exists with required fields
 * @param errorSchemaName name of the error schema in components/schemas (e.g., "Error",
 *     "ErrorResponse")
 * @param hasFieldErrors true if the schema supports field-level validation errors
 * @see <a href="https://opensource.zalando.com/restful-api-guidelines/">Zalando RESTful API
 *     Guidelines</a>
 */
public record ErrorSchema(
        boolean isManifestoCompliant, Optional<String> errorSchemaName, boolean hasFieldErrors) {

    /**
     * Creates an ErrorSchema for APIs without a standard error schema.
     *
     * @return non-compliant ErrorSchema
     */
    public static ErrorSchema notFound() {
        return new ErrorSchema(false, Optional.empty(), false);
    }

    /**
     * Creates an ErrorSchema for a compliant error response format.
     *
     * @param schemaName name of the error schema
     * @param hasFieldErrors true if field-level errors are supported
     * @return compliant ErrorSchema
     */
    public static ErrorSchema compliant(String schemaName, boolean hasFieldErrors) {
        return new ErrorSchema(true, Optional.of(schemaName), hasFieldErrors);
    }
}
