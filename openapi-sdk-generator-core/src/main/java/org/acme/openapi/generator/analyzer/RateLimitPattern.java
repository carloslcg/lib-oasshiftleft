package org.acme.openapi.generator.analyzer;

/**
 * Rate limiting pattern detection result.
 *
 * <p>Manifesto Section 10.1 recommends standard rate limit headers:
 *
 * <ul>
 *   <li>X-RateLimit-Limit: Maximum requests per window
 *   <li>X-RateLimit-Remaining: Remaining requests in current window
 *   <li>X-RateLimit-Reset: Unix timestamp when the limit resets
 *   <li>Retry-After: Seconds to wait before retrying (on 429 responses)
 * </ul>
 *
 * <p>Example OpenAPI specification:
 *
 * <pre>{@code
 * responses:
 *   '200':
 *     headers:
 *       X-RateLimit-Limit:
 *         schema: { type: integer }
 *       X-RateLimit-Remaining:
 *         schema: { type: integer }
 *   '429':
 *     description: Too Many Requests
 *     headers:
 *       Retry-After:
 *         schema: { type: integer }
 * }</pre>
 *
 * @param hasSupport true if rate limit headers are detected
 * @param hasStandardHeaders true if X-RateLimit-* headers are used
 * @param has429Response true if 429 Too Many Requests status is documented
 */
public record RateLimitPattern(
        boolean hasSupport, boolean hasStandardHeaders, boolean has429Response) {

    /**
     * Returns true if fully manifesto-compliant (standard headers + 429 response).
     *
     * @return true if fully compliant
     */
    public boolean isFullyCompliant() {
        return hasStandardHeaders && has429Response;
    }

    /**
     * Creates a RateLimitPattern for APIs without rate limiting.
     *
     * @return no rate limiting pattern
     */
    public static RateLimitPattern none() {
        return new RateLimitPattern(false, false, false);
    }
}
