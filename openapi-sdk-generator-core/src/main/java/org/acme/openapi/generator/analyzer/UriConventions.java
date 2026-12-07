package org.acme.openapi.generator.analyzer;

/**
 * URI naming convention analysis result.
 *
 * <p>Manifesto Section 1.2 recommends kebab-case for URL path segments:
 *
 * <ul>
 *   <li>Preferred: /user-profiles, /order-items
 *   <li>Not recommended: /userProfiles (camelCase), /user_profiles (snake_case)
 * </ul>
 *
 * @param dominantConvention the most commonly used naming convention
 * @param isConsistent true if all paths use the same convention
 * @param isCompliant true if dominant convention is kebab-case
 */
public record UriConventions(
        NamingConvention dominantConvention, boolean isConsistent, boolean isCompliant) {

    /** Naming convention enumeration. */
    public enum NamingConvention {
        /** kebab-case (manifesto-compliant) */
        KEBAB_CASE,
        /** camelCase */
        CAMEL_CASE,
        /** snake_case */
        SNAKE_CASE,
        /** Mixed or unknown */
        UNKNOWN
    }

    /**
     * Creates UriConventions for an empty or unknown specification.
     *
     * @return unknown conventions
     */
    public static UriConventions unknown() {
        return new UriConventions(NamingConvention.UNKNOWN, false, false);
    }
}
