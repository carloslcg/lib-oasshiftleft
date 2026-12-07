package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Detects URI naming convention patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 1.2 recommends kebab-case for URL path segments for readability and
 * consistency. This detector identifies:
 *
 * <ul>
 *   <li><b>kebab-case</b>: /user-profiles, /order-items (manifesto-compliant)
 *   <li><b>camelCase</b>: /userProfiles, /orderItems
 *   <li><b>snake_case</b>: /user_profiles, /order_items
 * </ul>
 *
 * <p>The detector analyzes all path segments to determine the dominant convention and whether it's
 * used consistently.
 *
 * <p>Example manifesto-compliant paths:
 *
 * <pre>{@code
 * /users
 * /user-profiles
 * /order-items
 * /payment-methods
 * }</pre>
 *
 * @see UriConventions
 */
public final class UriConventionDetector {

    private static final Pattern KEBAB_CASE_PATTERN = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
    private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("^[a-z][a-zA-Z0-9]*$");
    private static final Pattern SNAKE_CASE_PATTERN = Pattern.compile("^[a-z0-9]+(_[a-z0-9]+)+$");

    private UriConventionDetector() {
        // Utility class
    }

    /**
     * Detects URI naming conventions in the OpenAPI specification.
     *
     * <p>Analyzes all path segments to determine dominant convention and consistency.
     *
     * @param spec the OpenAPI specification to analyze
     * @return URI convention analysis result
     */
    public static UriConventions detect(OpenAPI spec) {
        if (spec == null || spec.getPaths() == null || spec.getPaths().isEmpty()) {
            return UriConventions.unknown();
        }

        Map<UriConventions.NamingConvention, Integer> conventionCounts = new HashMap<>();
        conventionCounts.put(UriConventions.NamingConvention.KEBAB_CASE, 0);
        conventionCounts.put(UriConventions.NamingConvention.CAMEL_CASE, 0);
        conventionCounts.put(UriConventions.NamingConvention.SNAKE_CASE, 0);

        for (String path : spec.getPaths().keySet()) {
            analyzePathSegments(path, conventionCounts);
        }

        UriConventions.NamingConvention dominant = determineDominantConvention(conventionCounts);
        boolean isConsistent = isConsistentConvention(conventionCounts);
        boolean isCompliant = dominant == UriConventions.NamingConvention.KEBAB_CASE;

        return new UriConventions(dominant, isConsistent, isCompliant);
    }

    /**
     * Analyzes individual path segments and updates convention counts.
     *
     * @param path the API path to analyze
     * @param conventionCounts map tracking convention occurrences
     */
    private static void analyzePathSegments(
            String path, Map<UriConventions.NamingConvention, Integer> conventionCounts) {
        String[] segments = path.split("/");

        for (String segment : segments) {
            // Skip empty segments and path parameters (e.g., {id})
            if (segment.isEmpty() || segment.startsWith("{")) {
                continue;
            }

            UriConventions.NamingConvention convention = detectSegmentConvention(segment);
            if (convention != UriConventions.NamingConvention.UNKNOWN) {
                conventionCounts.put(convention, conventionCounts.get(convention) + 1);
            }
        }
    }

    /**
     * Detects the naming convention of a single path segment.
     *
     * @param segment the path segment to analyze
     * @return detected naming convention
     */
    private static UriConventions.NamingConvention detectSegmentConvention(String segment) {
        // Check for snake_case first (must have underscores)
        if (SNAKE_CASE_PATTERN.matcher(segment).matches()) {
            return UriConventions.NamingConvention.SNAKE_CASE;
        }

        // Check for camelCase (must have at least one uppercase letter)
        if (CAMEL_CASE_PATTERN.matcher(segment).matches()) {
            boolean hasUpperCase = false;
            for (int i = 0; i < segment.length(); i++) {
                if (Character.isUpperCase(segment.charAt(i))) {
                    hasUpperCase = true;
                    break;
                }
            }
            if (hasUpperCase) {
                return UriConventions.NamingConvention.CAMEL_CASE;
            }
        }

        // Check for kebab-case or single lowercase words
        if (KEBAB_CASE_PATTERN.matcher(segment).matches()) {
            return UriConventions.NamingConvention.KEBAB_CASE;
        }

        return UriConventions.NamingConvention.UNKNOWN;
    }

    /**
     * Determines the most frequently used naming convention.
     *
     * @param conventionCounts map of convention occurrence counts
     * @return dominant naming convention
     */
    private static UriConventions.NamingConvention determineDominantConvention(
            Map<UriConventions.NamingConvention, Integer> conventionCounts) {
        int maxCount = 0;
        UriConventions.NamingConvention dominant = UriConventions.NamingConvention.UNKNOWN;

        for (Map.Entry<UriConventions.NamingConvention, Integer> entry :
                conventionCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                dominant = entry.getKey();
            }
        }

        return maxCount > 0 ? dominant : UriConventions.NamingConvention.UNKNOWN;
    }

    /**
     * Checks if all path segments use the same naming convention.
     *
     * @param conventionCounts map of convention occurrence counts
     * @return true if consistent
     */
    private static boolean isConsistentConvention(
            Map<UriConventions.NamingConvention, Integer> conventionCounts) {
        int nonZeroCount = 0;

        for (Integer count : conventionCounts.values()) {
            if (count > 0) {
                nonZeroCount++;
            }
        }

        return nonZeroCount <= 1;
    }
}
