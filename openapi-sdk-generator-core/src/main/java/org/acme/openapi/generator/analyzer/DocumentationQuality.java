package org.acme.openapi.generator.analyzer;

/**
 * Documentation completeness analysis result.
 *
 * <p>Manifesto Section 13 requires comprehensive documentation:
 *
 * <ul>
 *   <li>Complete info object (title, version, description, contact)
 *   <li>Operation descriptions for all endpoints
 *   <li>operationId for all operations
 *   <li>Request/response examples
 *   <li>Schema property descriptions
 * </ul>
 *
 * @param hasCompleteInfo true if info object has all required fields
 * @param descriptionCompleteness percentage of operations with descriptions (0.0-1.0)
 * @param operationIdCompleteness percentage of operations with operationId (0.0-1.0)
 * @param exampleCompleteness percentage of schemas with examples (0.0-1.0)
 * @param meetsThreshold true if overall quality meets 80% threshold
 */
public record DocumentationQuality(
        boolean hasCompleteInfo,
        double descriptionCompleteness,
        double operationIdCompleteness,
        double exampleCompleteness,
        boolean meetsThreshold) {

    /**
     * Calculates overall documentation quality score (0.0-1.0).
     *
     * @return average of all completeness metrics
     */
    public double overallScore() {
        int count = 4;
        double sum = descriptionCompleteness + operationIdCompleteness + exampleCompleteness;
        if (hasCompleteInfo) sum += 1.0;
        return sum / count;
    }

    /**
     * Returns a human-readable quality rating.
     *
     * @return quality rating string
     */
    public String qualityRating() {
        double score = overallScore();
        if (score >= 0.9) return "Excellent";
        if (score >= 0.8) return "Good";
        if (score >= 0.6) return "Fair";
        return "Needs Improvement";
    }

    /**
     * Creates DocumentationQuality for minimal documentation.
     *
     * @return poor quality documentation
     */
    public static DocumentationQuality poor() {
        return new DocumentationQuality(false, 0.0, 0.0, 0.0, false);
    }
}
