package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detects resource naming patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 1.1 requires plural nouns for collection resources. This detector
 * identifies:
 *
 * <ul>
 *   <li><b>Plural collection names</b>: /users, /products, /orders (compliant)
 *   <li><b>Singular collection names</b>: /user, /product, /order (non-compliant)
 * </ul>
 *
 * <p>The detector uses a heuristic to identify collections vs. single resources: paths without
 * trailing path parameters are assumed to be collections.
 *
 * <p>Example manifesto-compliant paths:
 *
 * <pre>{@code
 * /users          → Collection (should be plural)
 * /users/{id}     → Single resource
 * /products       → Collection (should be plural)
 * /products/{id}  → Single resource
 * }</pre>
 *
 * @see ResourceNamingPatterns
 */
public final class ResourceNamingDetector {

    // Common plural patterns
    private static final Set<String> KNOWN_PLURALS =
            new HashSet<>(
                    Arrays.asList(
                            "users",
                            "products",
                            "orders",
                            "items",
                            "profiles",
                            "accounts",
                            "categories",
                            "payments",
                            "invoices",
                            "customers",
                            "employees"));

    // Common irregular plurals
    private static final Set<String> IRREGULAR_PLURALS =
            new HashSet<>(
                    Arrays.asList(
                            "people", "children", "data", "information", "criteria", "analyses"));

    private ResourceNamingDetector() {
        // Utility class
    }

    /**
     * Detects resource naming patterns in the OpenAPI specification.
     *
     * <p>Analyzes collection paths to verify they use plural nouns.
     *
     * @param spec the OpenAPI specification to analyze
     * @return resource naming analysis result
     */
    public static ResourceNamingPatterns detect(OpenAPI spec) {
        if (spec == null || spec.getPaths() == null || spec.getPaths().isEmpty()) {
            return ResourceNamingPatterns.compliant();
        }

        List<String> nonCompliantPaths = new ArrayList<>();

        for (String path : spec.getPaths().keySet()) {
            if (isCollectionPath(path)) {
                String resourceName = extractResourceName(path);
                if (!isPluralNoun(resourceName)) {
                    nonCompliantPaths.add(path);
                }
            }
        }

        boolean isCompliant = nonCompliantPaths.isEmpty();
        return new ResourceNamingPatterns(isCompliant, nonCompliantPaths);
    }

    /**
     * Determines if a path represents a collection resource.
     *
     * <p>Collections are paths that don't end with a path parameter.
     *
     * @param path the API path to check
     * @return true if path represents a collection
     */
    private static boolean isCollectionPath(String path) {
        // Collection paths don't end with path parameters
        return !path.endsWith("}");
    }

    /**
     * Extracts the resource name from a path.
     *
     * @param path the API path
     * @return the resource name (last segment)
     */
    private static String extractResourceName(String path) {
        String[] segments = path.split("/");
        // Get the last non-empty segment
        for (int i = segments.length - 1; i >= 0; i--) {
            if (!segments[i].isEmpty() && !segments[i].startsWith("{")) {
                return segments[i];
            }
        }
        return "";
    }

    /**
     * Checks if a resource name is a plural noun.
     *
     * <p>Uses heuristics: known plurals, irregular plurals, and ends with 's'.
     *
     * @param resourceName the resource name to check
     * @return true if likely plural
     */
    private static boolean isPluralNoun(String resourceName) {
        if (resourceName.isEmpty()) {
            return true; // Empty is considered compliant
        }

        String lowercase = resourceName.toLowerCase();

        // Check known plurals
        if (KNOWN_PLURALS.contains(lowercase)) {
            return true;
        }

        // Check irregular plurals
        if (IRREGULAR_PLURALS.contains(lowercase)) {
            return true;
        }

        // Handle kebab-case: check last word
        if (lowercase.contains("-")) {
            String[] parts = lowercase.split("-");
            String lastWord = parts[parts.length - 1];
            return isPluralNoun(lastWord);
        }

        // Handle snake_case: check last word
        if (lowercase.contains("_")) {
            String[] parts = lowercase.split("_");
            String lastWord = parts[parts.length - 1];
            return isPluralNoun(lastWord);
        }

        // Simple heuristic: ends with 's' (works for most regular plurals)
        return lowercase.endsWith("s");
    }
}
