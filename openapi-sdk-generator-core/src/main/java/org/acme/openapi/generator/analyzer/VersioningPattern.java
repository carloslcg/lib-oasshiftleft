package org.acme.openapi.generator.analyzer;

import java.util.Optional;

/**
 * API versioning pattern detection result.
 *
 * <p>Manifesto Section 1.3 recommends versioning in the URL path (e.g., /v1, /v2) for clarity and
 * simplicity.
 *
 * <p>Example:
 *
 * <pre>{@code
 * servers:
 *   - url: https://api.example.com/v1
 *     description: Production v1
 * }</pre>
 *
 * @param hasVersioning true if versioning is detected
 * @param versionLocation where the version is specified (URL_PATH, HEADER, or NONE)
 * @param version the detected version string (e.g., "v1", "v2")
 */
public record VersioningPattern(
        boolean hasVersioning, VersionLocation versionLocation, Optional<String> version) {

    /** Version specification location. */
    public enum VersionLocation {
        /** No versioning detected */
        NONE,
        /** Version in URL path (e.g., /v1/users) */
        URL_PATH,
        /** Version in custom header (e.g., X-API-Version: 1) */
        HEADER
    }

    /**
     * Returns true if URL path versioning is used (manifesto-compliant).
     *
     * @return true if version in URL path
     */
    public boolean usesUrlPathVersioning() {
        return versionLocation == VersionLocation.URL_PATH;
    }

    /**
     * Creates a VersioningPattern for APIs without versioning.
     *
     * @return no versioning pattern
     */
    public static VersioningPattern none() {
        return new VersioningPattern(false, VersionLocation.NONE, Optional.empty());
    }

    /**
     * Creates a VersioningPattern for URL path versioning.
     *
     * @param version the version string (e.g., "v1")
     * @return URL path versioning pattern
     */
    public static VersioningPattern urlPath(String version) {
        return new VersioningPattern(true, VersionLocation.URL_PATH, Optional.of(version));
    }
}
