package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import java.util.Map;

/**
 * Detects pagination patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 5.1 recommends pagination for collection resources. This detector identifies
 * two pagination approaches:
 *
 * <ul>
 *   <li><b>Offset-based</b>: Uses {@code limit/offset} or {@code page/pageSize} parameters
 *   <li><b>Cursor-based</b>: Uses {@code cursor} or {@code next_token} parameters
 * </ul>
 *
 * <p>The detector also checks for RFC 8288 Link headers for pagination navigation.
 *
 * <p>Example offset pagination:
 *
 * <pre>{@code
 * /users:
 *   get:
 *     parameters:
 *       - name: limit
 *         in: query
 *         schema: { type: integer, default: 20 }
 *       - name: offset
 *         in: query
 *         schema: { type: integer, default: 0 }
 *     responses:
 *       '200':
 *         headers:
 *           Link:
 *             schema: { type: string }
 * }</pre>
 *
 * <p>Example cursor pagination:
 *
 * <pre>{@code
 * /products:
 *   get:
 *     parameters:
 *       - name: cursor
 *         in: query
 *         schema: { type: string }
 *       - name: limit
 *         in: query
 *         schema: { type: integer }
 * }</pre>
 *
 * @see PaginationPattern
 */
public final class PaginationDetector {

    private static final String[] OFFSET_PARAMS = {"offset", "page", "skip"};
    private static final String[] LIMIT_PARAMS = {"limit", "pageSize", "page_size", "per_page"};
    private static final String[] CURSOR_PARAMS = {
        "cursor", "next_token", "nextToken", "page_token"
    };

    private PaginationDetector() {
        // Utility class
    }

    /**
     * Detects pagination patterns in the OpenAPI specification.
     *
     * <p>Scans all GET operations for pagination query parameters and Link headers.
     *
     * @param spec the OpenAPI specification to analyze
     * @return pagination pattern detection result
     */
    public static PaginationPattern detect(OpenAPI spec) {
        if (spec == null || spec.getPaths() == null) {
            return PaginationPattern.none();
        }

        boolean hasOffset = false;
        boolean hasCursor = false;
        boolean hasLinkHeaders = false;

        for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
            PathItem pathItem = pathEntry.getValue();

            // Only check GET operations (collection retrieval)
            if (pathItem.getGet() != null) {
                Operation operation = pathItem.getGet();

                // Check for pagination parameters
                if (operation.getParameters() != null) {
                    boolean hasOffsetParam =
                            hasAnyParameter(operation.getParameters(), OFFSET_PARAMS);
                    boolean hasLimitParam =
                            hasAnyParameter(operation.getParameters(), LIMIT_PARAMS);
                    boolean hasCursorParam =
                            hasAnyParameter(operation.getParameters(), CURSOR_PARAMS);

                    if (hasOffsetParam || (hasLimitParam && !hasCursorParam)) {
                        hasOffset = true;
                    }
                    if (hasCursorParam) {
                        hasCursor = true;
                    }
                }

                // Check for Link headers in 200 response
                if (operation.getResponses() != null) {
                    ApiResponse response = operation.getResponses().get("200");
                    if (response != null && response.getHeaders() != null) {
                        if (response.getHeaders().containsKey("Link")) {
                            hasLinkHeaders = true;
                        }
                    }
                }
            }
        }

        PaginationPattern.PaginationType type = determinePaginationType(hasOffset, hasCursor);
        return new PaginationPattern(type, hasLinkHeaders);
    }

    /**
     * Checks if any parameter name matches the given parameter names.
     *
     * @param parameters list of parameters to check
     * @param paramNames parameter names to look for
     * @return true if any parameter matches
     */
    private static boolean hasAnyParameter(List<Parameter> parameters, String[] paramNames) {
        for (Parameter param : parameters) {
            if (param.getName() != null && "query".equals(param.getIn())) {
                String paramName = param.getName().toLowerCase();
                for (String name : paramNames) {
                    if (paramName.equals(name)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Determines the pagination type based on detected parameters.
     *
     * @param hasOffset true if offset parameters detected
     * @param hasCursor true if cursor parameters detected
     * @return pagination type
     */
    private static PaginationPattern.PaginationType determinePaginationType(
            boolean hasOffset, boolean hasCursor) {
        if (hasOffset && hasCursor) {
            return PaginationPattern.PaginationType.BOTH;
        }
        if (hasCursor) {
            return PaginationPattern.PaginationType.CURSOR;
        }
        if (hasOffset) {
            return PaginationPattern.PaginationType.OFFSET;
        }
        return PaginationPattern.PaginationType.NONE;
    }
}
