package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import java.util.Map;

/**
 * Detects ETag and caching patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 8.1 recommends ETags for optimistic locking and caching. This detector
 * identifies:
 *
 * <ul>
 *   <li><b>ETag headers on GET</b>: For cache validation
 *   <li><b>Conditional request headers</b>: If-Match, If-None-Match parameters
 *   <li><b>304 Not Modified responses</b>: For unchanged resources
 *   <li><b>412 Precondition Failed</b>: For failed conditional updates
 * </ul>
 *
 * <p>Example manifesto-compliant ETag usage:
 *
 * <pre>{@code
 * /users/{id}:
 *   get:
 *     responses:
 *       '200':
 *         headers:
 *           ETag:
 *             schema: { type: string }
 *       '304':
 *         description: Not Modified
 *   put:
 *     parameters:
 *       - name: If-Match
 *         in: header
 *         schema: { type: string }
 *     responses:
 *       '412':
 *         description: Precondition Failed
 * }</pre>
 *
 * @see ETagPattern
 */
public final class ETagDetector {

    private static final String ETAG_HEADER = "ETag";
    private static final String IF_MATCH_HEADER = "If-Match";
    private static final String IF_NONE_MATCH_HEADER = "If-None-Match";
    private static final String NOT_MODIFIED = "304";

    private ETagDetector() {
        // Utility class
    }

    /**
     * Detects ETag and caching patterns in the OpenAPI specification.
     *
     * <p>Scans all operations for ETag headers, conditional request parameters, and 304 responses.
     *
     * @param spec the OpenAPI specification to analyze
     * @return ETag pattern detection result
     */
    public static ETagPattern detect(OpenAPI spec) {
        if (spec == null || spec.getPaths() == null) {
            return ETagPattern.none();
        }

        boolean hasETagOnGet = false;
        boolean hasConditionalRequests = false;
        boolean has304Response = false;

        for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
            PathItem pathItem = pathEntry.getValue();

            // Check GET operations for ETag headers and 304 responses
            if (pathItem.getGet() != null) {
                Operation getOp = pathItem.getGet();

                if (getOp.getResponses() != null) {
                    // Check for ETag header in 200 response
                    ApiResponse successResponse = getOp.getResponses().get("200");
                    if (successResponse != null
                            && successResponse.getHeaders() != null
                            && successResponse.getHeaders().containsKey(ETAG_HEADER)) {
                        hasETagOnGet = true;
                    }

                    // Check for 304 Not Modified response
                    if (getOp.getResponses().containsKey(NOT_MODIFIED)) {
                        has304Response = true;
                    }
                }
            }

            // Check PUT, PATCH, DELETE for conditional request headers
            Operation[] mutatingOps =
                    new Operation[] {pathItem.getPut(), pathItem.getPatch(), pathItem.getDelete()};

            for (Operation op : mutatingOps) {
                if (op != null && hasConditionalHeaders(op)) {
                    hasConditionalRequests = true;
                }
            }
        }

        boolean hasSupport = hasETagOnGet || hasConditionalRequests;
        return new ETagPattern(hasSupport, hasETagOnGet, hasConditionalRequests, has304Response);
    }

    /**
     * Checks if operation has conditional request headers (If-Match or If-None-Match).
     *
     * @param operation the operation to check
     * @return true if conditional headers exist
     */
    private static boolean hasConditionalHeaders(Operation operation) {
        List<Parameter> parameters = operation.getParameters();
        if (parameters == null || parameters.isEmpty()) {
            return false;
        }

        for (Parameter param : parameters) {
            if (param.getName() != null
                    && "header".equals(param.getIn())
                    && (IF_MATCH_HEADER.equals(param.getName())
                            || IF_NONE_MATCH_HEADER.equals(param.getName()))) {
                return true;
            }
        }
        return false;
    }
}
