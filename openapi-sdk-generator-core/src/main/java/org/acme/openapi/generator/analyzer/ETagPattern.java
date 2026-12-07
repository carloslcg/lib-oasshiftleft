package org.acme.openapi.generator.analyzer;

/**
 * ETag and caching pattern detection result.
 *
 * <p>Manifesto Section 8.1 recommends ETags for optimistic locking and caching:
 *
 * <ul>
 *   <li>ETag header on GET responses for cache validation
 *   <li>If-Match header on PUT/PATCH/DELETE for optimistic locking
 *   <li>If-None-Match header on GET for conditional requests
 *   <li>304 Not Modified response for unchanged resources
 * </ul>
 *
 * <p>Example OpenAPI specification:
 *
 * <pre>{@code
 * paths:
 *   /users/{id}:
 *     get:
 *       responses:
 *         '200':
 *           headers:
 *             ETag:
 *               schema: { type: string }
 *         '304':
 *           description: Not Modified
 *     put:
 *       parameters:
 *         - name: If-Match
 *           in: header
 *           schema: { type: string }
 *       responses:
 *         '412':
 *           description: Precondition Failed
 * }</pre>
 *
 * @param hasSupport true if ETag headers are detected
 * @param hasETagOnGet true if ETag header is returned on GET responses
 * @param hasConditionalRequests true if If-Match/If-None-Match parameters exist
 * @param has304Response true if 304 Not Modified response is documented
 */
public record ETagPattern(
        boolean hasSupport,
        boolean hasETagOnGet,
        boolean hasConditionalRequests,
        boolean has304Response) {

    /**
     * Returns true if fully manifesto-compliant (ETags + conditional requests + 304).
     *
     * @return true if fully compliant
     */
    public boolean isFullyCompliant() {
        return hasETagOnGet && hasConditionalRequests && has304Response;
    }

    /**
     * Creates an ETagPattern for APIs without ETag support.
     *
     * @return no ETag pattern
     */
    public static ETagPattern none() {
        return new ETagPattern(false, false, false, false);
    }
}
