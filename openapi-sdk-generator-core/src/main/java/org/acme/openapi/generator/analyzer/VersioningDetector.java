package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects API versioning patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 1.3 recommends URL path versioning (e.g., /v1, /v2) for clarity and
 * simplicity. This detector identifies versioning in:
 *
 * <ul>
 *   <li><b>URL path</b>: Server URL contains version (preferred, e.g., https://api.example.com/v1)
 *   <li><b>Header</b>: Custom header like X-API-Version (detected from parameter definitions)
 * </ul>
 *
 * <p>Example manifesto-compliant versioning:
 *
 * <pre>{@code
 * openapi: 3.0.0
 * servers:
 *   - url: https://api.example.com/v1
 *     description: Production API v1
 *   - url: https://api.example.com/v2
 *     description: Production API v2
 * }</pre>
 *
 * @see VersioningPattern
 */
public final class VersioningDetector {

    // Pattern to match version in URL path: /v1, /v2, /v1.0, /version1, etc.
    private static final Pattern VERSION_PATTERN =
            Pattern.compile("/(v|version)?\\d+(\\.\\d+)?(/|$)", Pattern.CASE_INSENSITIVE);

    private VersioningDetector() {
        // Utility class
    }

    /**
     * Detects API versioning patterns in the OpenAPI specification.
     *
     * <p>Checks server URLs for version indicators. Returns the first detected version.
     *
     * @param spec the OpenAPI specification to analyze
     * @return versioning pattern detection result
     */
    public static VersioningPattern detect(OpenAPI spec) {
        if (spec == null || spec.getServers() == null || spec.getServers().isEmpty()) {
            return VersioningPattern.none();
        }

        List<Server> servers = spec.getServers();

        // Check each server URL for version pattern
        for (Server server : servers) {
            if (server.getUrl() != null) {
                String version = extractVersionFromUrl(server.getUrl());
                if (version != null) {
                    return VersioningPattern.urlPath(version);
                }
            }
        }

        return VersioningPattern.none();
    }

    /**
     * Extracts version string from a URL.
     *
     * <p>Examples:
     *
     * <ul>
     *   <li>https://api.example.com/v1 → "v1"
     *   <li>https://api.example.com/v2.1 → "v2.1"
     *   <li>https://api.example.com/version3 → "version3"
     *   <li>https://api.example.com/api → null
     * </ul>
     *
     * @param url the URL to analyze
     * @return extracted version string or null if no version found
     */
    private static String extractVersionFromUrl(String url) {
        Matcher matcher = VERSION_PATTERN.matcher(url);
        if (matcher.find()) {
            String match = matcher.group(0);
            // Remove leading and trailing slashes
            return match.replaceAll("^/|/$", "");
        }
        return null;
    }
}
