package com.inditex.oas.shift.left.standards;

/**
 * Built-in API design convention profiles.
 *
 * <p>{@link #INDITEX} is the default convention profile, applying the full Inditex OpenAPI REST and
 * OWASP security ruleset.
 */
public enum ApiConvention {
    /** Full Inditex OpenAPI REST, OWASP input-bounding, OAuth2, and documentation convention. */
    INDITEX,
    /** General OpenAPI Standards Manifesto baseline convention. */
    MANIFESTO,
    /** No preset convention rules; only explicitly enabled categories/rules are applied. */
    NONE
}
