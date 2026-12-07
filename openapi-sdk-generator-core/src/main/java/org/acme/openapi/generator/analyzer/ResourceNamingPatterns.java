package org.acme.openapi.generator.analyzer;

import java.util.List;

/**
 * Resource naming pattern analysis result.
 *
 * <p>Manifesto Section 1.1 requires plural nouns for collection resources:
 *
 * <ul>
 *   <li>Correct: /users, /products, /orders
 *   <li>Incorrect: /user, /product, /order
 * </ul>
 *
 * @param isCompliant true if all collection paths use plural nouns
 * @param nonCompliantPaths list of collection paths not using plural nouns
 */
public record ResourceNamingPatterns(boolean isCompliant, List<String> nonCompliantPaths) {

    /**
     * Returns the number of non-compliant paths.
     *
     * @return count of non-compliant paths
     */
    public int nonCompliantCount() {
        return nonCompliantPaths.size();
    }

    /**
     * Creates ResourceNamingPatterns for fully compliant resources.
     *
     * @return compliant pattern
     */
    public static ResourceNamingPatterns compliant() {
        return new ResourceNamingPatterns(true, List.of());
    }
}
