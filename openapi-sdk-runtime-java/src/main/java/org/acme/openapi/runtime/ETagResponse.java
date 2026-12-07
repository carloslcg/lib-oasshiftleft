package org.acme.openapi.runtime;

import java.util.Optional;

/**
 * Response wrapper that includes ETag information for optimistic locking.
 *
 * <p>Manifesto Section 8.1 specifies ETag support for conditional requests:
 *
 * <ul>
 *   <li><b>ETag</b>: Entity tag returned in response headers
 *   <li><b>If-Match</b>: Use ETag in conditional PUT/PATCH/DELETE requests
 *   <li><b>If-None-Match</b>: Use ETag in conditional GET requests (caching)
 *   <li><b>304 Not Modified</b>: Response when content hasn't changed
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * UsersApi api = new UsersApi();
 *
 * // Get resource with ETag
 * ETagResponse<User> response = api.getUserWithETag(userId, null);
 * User user = response.getData();
 * String etag = response.getETag().orElse(null);
 *
 * // Later, check if resource changed
 * ETagResponse<User> newResponse = api.getUserWithETag(userId, etag);
 * if (newResponse.getData() == null) {
 *   // 304 Not Modified - use cached data
 *   user = user; // cached version still valid
 * } else {
 *   // Resource changed
 *   user = newResponse.getData();
 *   etag = newResponse.getETag().orElse(null);
 * }
 * }</pre>
 *
 * @param <T> the type of data in the response
 * @param data the response data
 * @param etag the ETag value from response headers
 */
public record ETagResponse<T>(T data, Optional<String> etag) {

    /**
     * Creates an ETagResponse with data and ETag.
     *
     * @param data the response data
     * @param etag the ETag value
     * @param <T> the type of data
     * @return new ETagResponse
     */
    public static <T> ETagResponse<T> of(T data, String etag) {
        return new ETagResponse<>(data, Optional.ofNullable(etag));
    }

    /**
     * Creates an ETagResponse with data but no ETag.
     *
     * @param data the response data
     * @param <T> the type of data
     * @return new ETagResponse without ETag
     */
    public static <T> ETagResponse<T> withoutETag(T data) {
        return new ETagResponse<>(data, Optional.empty());
    }

    /**
     * Gets the ETag value if present.
     *
     * @return ETag string, or empty if not present
     */
    public Optional<String> getETag() {
        return etag;
    }

    /**
     * Gets the response data.
     *
     * @return the data
     */
    public T getData() {
        return data;
    }

    /**
     * Checks if an ETag is present.
     *
     * @return true if ETag is available
     */
    public boolean hasETag() {
        return etag.isPresent();
    }

    /**
     * Checks if the response represents "Not Modified" (304).
     *
     * <p>When a conditional GET request is made with If-None-Match matching the current ETag, the
     * server returns 304 Not Modified with no body.
     *
     * @return true if data is null (indicating 304 response)
     */
    public boolean isNotModified() {
        return data == null;
    }
}
