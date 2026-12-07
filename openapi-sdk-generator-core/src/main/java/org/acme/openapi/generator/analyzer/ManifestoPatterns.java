package org.acme.openapi.generator.analyzer;

/**
 * Aggregated analysis results of manifesto compliance patterns detected in an OpenAPI
 * specification.
 *
 * <p>This record combines the results from all individual pattern detectors to provide a complete
 * picture of an API's manifesto compliance. Each field represents a specific aspect of the OpenAPI
 * Standards Manifesto.
 *
 * <p>Usage in code generation:
 *
 * <pre>{@code
 * ManifestoPatterns patterns = ManifestoAnalyzer.analyze(openAPI);
 * if (patterns.errorSchema().isManifestoCompliant()) {
 *     // Generate typed exception classes
 * }
 * if (patterns.paginationPattern().hasCursorSupport()) {
 *     // Generate cursor-based pagination helpers
 * }
 * }</pre>
 *
 * @param errorSchema Error response format compliance (Manifesto Section 4.1)
 * @param paginationPattern Pagination style detection (Manifesto Section 5.1)
 * @param versioningPattern API versioning approach (Manifesto Section 1.3)
 * @param authenticationPattern Authentication scheme usage (Manifesto Section 9.1)
 * @param rateLimitPattern Rate limiting header support (Manifesto Section 10.1)
 * @param etagPattern ETag and caching support (Manifesto Section 8.1)
 * @param uriConventions URI naming conventions (Manifesto Section 1.2)
 * @param resourceNamingPatterns Resource naming compliance (Manifesto Section 1.1)
 * @param documentationQuality Documentation completeness (Manifesto Section 13)
 * @see ManifestoAnalyzer
 */
public record ManifestoPatterns(
        ErrorSchema errorSchema,
        PaginationPattern paginationPattern,
        VersioningPattern versioningPattern,
        AuthenticationPattern authenticationPattern,
        RateLimitPattern rateLimitPattern,
        ETagPattern etagPattern,
        UriConventions uriConventions,
        ResourceNamingPatterns resourceNamingPatterns,
        DocumentationQuality documentationQuality) {

    /**
     * Returns true if the API follows the majority of manifesto patterns.
     *
     * <p>An API is considered manifesto-compliant if it meets at least 6 of 9 pattern criteria.
     *
     * @return true if manifesto-compliant, false otherwise
     */
    public boolean isManifestoCompliant() {
        int compliantPatterns = 0;
        if (errorSchema.isManifestoCompliant()) compliantPatterns++;
        if (paginationPattern.hasSupport()) compliantPatterns++;
        if (versioningPattern.hasVersioning()) compliantPatterns++;
        if (authenticationPattern.hasAuthentication()) compliantPatterns++;
        if (rateLimitPattern.hasSupport()) compliantPatterns++;
        if (etagPattern.hasSupport()) compliantPatterns++;
        if (uriConventions.isCompliant()) compliantPatterns++;
        if (resourceNamingPatterns.isCompliant()) compliantPatterns++;
        if (documentationQuality.meetsThreshold()) compliantPatterns++;

        return compliantPatterns >= 6;
    }

    /**
     * Returns a human-readable summary of manifesto compliance.
     *
     * @return compliance summary string
     */
    public String complianceSummary() {
        int total = 9;
        int compliant = 0;
        if (errorSchema.isManifestoCompliant()) compliant++;
        if (paginationPattern.hasSupport()) compliant++;
        if (versioningPattern.hasVersioning()) compliant++;
        if (authenticationPattern.hasAuthentication()) compliant++;
        if (rateLimitPattern.hasSupport()) compliant++;
        if (etagPattern.hasSupport()) compliant++;
        if (uriConventions.isCompliant()) compliant++;
        if (resourceNamingPatterns.isCompliant()) compliant++;
        if (documentationQuality.meetsThreshold()) compliant++;

        return String.format(
                "Manifesto Compliance: %d/%d patterns (%.0f%%)",
                compliant, total, (compliant * 100.0 / total));
    }
}
