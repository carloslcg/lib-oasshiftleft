package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;

/**
 * Orchestrates manifesto compliance analysis across all pattern detectors.
 *
 * <p>This is the main entry point for analyzing an OpenAPI specification for manifesto-compliant
 * patterns. It coordinates execution of all individual detectors and aggregates results into a
 * single {@link ManifestoPatterns} object.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * OpenAPI spec = new OpenAPIParser()
 *     .readLocation("api.yaml", null, null)
 *     .getOpenAPI();
 *
 * ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);
 *
 * if (patterns.isManifestoCompliant()) {
 *     System.out.println("API follows manifesto patterns!");
 * }
 * }</pre>
 *
 * <p>Integration with code generation:
 *
 * <pre>{@code
 * public class ManifestoJavaGenerator extends AbstractJavaCodegen {
 *     @Override
 *     public void processOpts() {
 *         super.processOpts();
 *
 *         ManifestoPatterns patterns = ManifestoAnalyzer.analyze(openAPI);
 *         additionalProperties.put("manifestoPatterns", patterns);
 *     }
 * }
 * }</pre>
 *
 * @see ManifestoPatterns
 */
public final class ManifestoAnalyzer {

    private ManifestoAnalyzer() {
        // Utility class - no instantiation
    }

    /**
     * Analyzes an OpenAPI specification for manifesto compliance patterns.
     *
     * <p>This method orchestrates all pattern detectors and aggregates their results. Each detector
     * examines a specific aspect of the OpenAPI specification as defined in the OpenAPI Standards
     * Manifesto.
     *
     * <p>Detectors run independently and handle null/empty specifications gracefully, returning
     * non-compliant patterns rather than throwing exceptions.
     *
     * @param spec the OpenAPI specification to analyze
     * @return aggregated manifesto pattern analysis results
     * @throws NullPointerException if spec is null
     */
    public static ManifestoPatterns analyze(OpenAPI spec) {
        if (spec == null) {
            throw new NullPointerException("OpenAPI specification cannot be null");
        }

        return new ManifestoPatterns(
                ErrorSchemaDetector.detect(spec),
                PaginationDetector.detect(spec),
                VersioningDetector.detect(spec),
                AuthenticationDetector.detect(spec),
                RateLimitDetector.detect(spec),
                ETagDetector.detect(spec),
                UriConventionDetector.detect(spec),
                ResourceNamingDetector.detect(spec),
                DocumentationAnalyzer.analyze(spec));
    }

    /**
     * Performs a quick analysis to determine if an API is manifesto-compliant.
     *
     * <p>This is a convenience method equivalent to:
     *
     * <pre>{@code
     * ManifestoAnalyzer.analyze(spec).isManifestoCompliant()
     * }</pre>
     *
     * @param spec the OpenAPI specification to analyze
     * @return true if the API meets manifesto compliance threshold (6/9 patterns)
     */
    public static boolean isManifestoCompliant(OpenAPI spec) {
        return analyze(spec).isManifestoCompliant();
    }
}
