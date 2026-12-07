package org.acme.openapi.generator.analyzer;

/**
 * Pagination pattern detection result.
 *
 * <p>Manifesto Section 5.1 recommends two pagination approaches:
 *
 * <ul>
 *   <li><b>Offset-based</b>: limit/offset or page/pageSize query parameters
 *   <li><b>Cursor-based</b>: cursor or next_token query parameters with opaque tokens
 * </ul>
 *
 * <p>Cursor-based pagination is preferred for large datasets as it handles concurrent modifications
 * better.
 *
 * @param type pagination approach used (NONE, OFFSET, CURSOR, or BOTH)
 * @param hasLinkHeaders true if Link header (RFC 8288) is used for navigation
 * @see <a href="https://www.rfc-editor.org/rfc/rfc8288">RFC 8288 - Web Linking</a>
 */
public record PaginationPattern(PaginationType type, boolean hasLinkHeaders) {

    /** Pagination approach enumeration. */
    public enum PaginationType {
        /** No pagination detected */
        NONE,
        /** Offset-based pagination (limit/offset or page/pageSize) */
        OFFSET,
        /** Cursor-based pagination (cursor or next_token) */
        CURSOR,
        /** Both offset and cursor pagination supported */
        BOTH
    }

    /**
     * Returns true if any pagination pattern is detected.
     *
     * @return true if pagination is supported
     */
    public boolean hasSupport() {
        return type != PaginationType.NONE;
    }

    /**
     * Returns true if cursor-based pagination is supported.
     *
     * @return true if cursor pagination detected
     */
    public boolean hasCursorSupport() {
        return type == PaginationType.CURSOR || type == PaginationType.BOTH;
    }

    /**
     * Returns true if offset-based pagination is supported.
     *
     * @return true if offset pagination detected
     */
    public boolean hasOffsetSupport() {
        return type == PaginationType.OFFSET || type == PaginationType.BOTH;
    }

    /**
     * Creates a PaginationPattern for APIs without pagination.
     *
     * @return no pagination pattern
     */
    public static PaginationPattern none() {
        return new PaginationPattern(PaginationType.NONE, false);
    }
}
