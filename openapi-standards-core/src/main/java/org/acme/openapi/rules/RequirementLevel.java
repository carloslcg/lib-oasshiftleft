package org.acme.openapi.rules;

/** Requirement level per RFC 2119. */
public enum RequirementLevel {
    /** Absolute requirement, no exceptions */
    MUST,

    /** Strong guidance; exceptions require documented justification */
    SHOULD,

    /** Truly optional; implementers choose freely */
    MAY
}
