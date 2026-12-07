package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import java.util.Map;

/**
 * Analyzes documentation completeness in OpenAPI specifications.
 *
 * <p>Manifesto Section 13 requires comprehensive API documentation. This analyzer evaluates:
 *
 * <ul>
 *   <li><b>Info object completeness</b>: title, version, description, contact information
 *   <li><b>Operation descriptions</b>: All operations should have descriptions
 *   <li><b>Operation IDs</b>: All operations should have operationId for SDK generation
 *   <li><b>Examples</b>: Schemas should include examples for testing and documentation
 * </ul>
 *
 * <p>The analyzer calculates completeness percentages and determines if the API meets the 80%
 * quality threshold recommended by the manifesto.
 *
 * <p>Example manifesto-compliant documentation:
 *
 * <pre>{@code
 * info:
 *   title: User Management API
 *   version: 1.0.0
 *   description: RESTful API for managing users
 *   contact:
 *     name: API Support
 *     email: support@example.com
 *
 * paths:
 *   /users:
 *     get:
 *       operationId: listUsers
 *       description: Retrieve a paginated list of users
 *       responses:
 *         '200':
 *           content:
 *             application/json:
 *               schema:
 *                 $ref: '#/components/schemas/UserList'
 *               example:
 *                 users: [...]
 * }</pre>
 *
 * @see DocumentationQuality
 */
public final class DocumentationAnalyzer {

    private static final double QUALITY_THRESHOLD = 0.8;

    private DocumentationAnalyzer() {
        // Utility class
    }

    /**
     * Analyzes documentation quality in the OpenAPI specification.
     *
     * <p>Evaluates info completeness, operation descriptions, operationIds, and examples.
     *
     * @param spec the OpenAPI specification to analyze
     * @return documentation quality analysis result
     */
    public static DocumentationQuality analyze(OpenAPI spec) {
        if (spec == null) {
            return DocumentationQuality.poor();
        }

        boolean hasCompleteInfo = hasCompleteInfoObject(spec.getInfo());
        double descriptionCompleteness = calculateDescriptionCompleteness(spec);
        double operationIdCompleteness = calculateOperationIdCompleteness(spec);
        double exampleCompleteness = calculateExampleCompleteness(spec);

        // Calculate overall score
        double overallScore =
                (hasCompleteInfo ? 1.0 : 0.0)
                        + descriptionCompleteness
                        + operationIdCompleteness
                        + exampleCompleteness;
        overallScore /= 4.0;

        boolean meetsThreshold = overallScore >= QUALITY_THRESHOLD;

        return new DocumentationQuality(
                hasCompleteInfo,
                descriptionCompleteness,
                operationIdCompleteness,
                exampleCompleteness,
                meetsThreshold);
    }

    /**
     * Checks if the info object has all required fields.
     *
     * @param info the info object
     * @return true if complete
     */
    private static boolean hasCompleteInfoObject(Info info) {
        if (info == null) {
            return false;
        }

        boolean hasTitle = info.getTitle() != null && !info.getTitle().isBlank();
        boolean hasVersion = info.getVersion() != null && !info.getVersion().isBlank();
        boolean hasDescription = info.getDescription() != null && !info.getDescription().isBlank();
        boolean hasContact = hasCompleteContact(info.getContact());

        return hasTitle && hasVersion && hasDescription && hasContact;
    }

    /**
     * Checks if the contact information is complete.
     *
     * @param contact the contact object
     * @return true if complete
     */
    private static boolean hasCompleteContact(Contact contact) {
        if (contact == null) {
            return false;
        }

        boolean hasName = contact.getName() != null && !contact.getName().isBlank();
        boolean hasEmail = contact.getEmail() != null && !contact.getEmail().isBlank();

        return hasName && hasEmail;
    }

    /**
     * Calculates the percentage of operations with descriptions.
     *
     * @param spec the OpenAPI specification
     * @return completeness percentage (0.0-1.0)
     */
    private static double calculateDescriptionCompleteness(OpenAPI spec) {
        if (spec.getPaths() == null || spec.getPaths().isEmpty()) {
            return 1.0; // No operations, consider complete
        }

        int totalOperations = 0;
        int operationsWithDescription = 0;

        for (PathItem pathItem : spec.getPaths().values()) {
            for (Operation operation : getAllOperations(pathItem)) {
                if (operation != null) {
                    totalOperations++;
                    if (operation.getDescription() != null
                            && !operation.getDescription().isBlank()) {
                        operationsWithDescription++;
                    }
                }
            }
        }

        return totalOperations > 0 ? (double) operationsWithDescription / totalOperations : 1.0;
    }

    /**
     * Calculates the percentage of operations with operationId.
     *
     * @param spec the OpenAPI specification
     * @return completeness percentage (0.0-1.0)
     */
    private static double calculateOperationIdCompleteness(OpenAPI spec) {
        if (spec.getPaths() == null || spec.getPaths().isEmpty()) {
            return 1.0; // No operations, consider complete
        }

        int totalOperations = 0;
        int operationsWithId = 0;

        for (PathItem pathItem : spec.getPaths().values()) {
            for (Operation operation : getAllOperations(pathItem)) {
                if (operation != null) {
                    totalOperations++;
                    if (operation.getOperationId() != null
                            && !operation.getOperationId().isBlank()) {
                        operationsWithId++;
                    }
                }
            }
        }

        return totalOperations > 0 ? (double) operationsWithId / totalOperations : 1.0;
    }

    /**
     * Calculates the percentage of schemas with examples.
     *
     * @param spec the OpenAPI specification
     * @return completeness percentage (0.0-1.0)
     */
    private static double calculateExampleCompleteness(OpenAPI spec) {
        if (spec.getComponents() == null
                || spec.getComponents().getSchemas() == null
                || spec.getComponents().getSchemas().isEmpty()) {
            return 1.0; // No schemas, consider complete
        }

        Map<String, Schema> schemas = spec.getComponents().getSchemas();
        int totalSchemas = schemas.size();
        int schemasWithExamples = 0;

        for (Schema<?> schema : schemas.values()) {
            if (schema.getExample() != null || schema.getExamples() != null) {
                schemasWithExamples++;
            }
        }

        return (double) schemasWithExamples / totalSchemas;
    }

    /**
     * Gets all non-null operations from a path item.
     *
     * @param pathItem the path item
     * @return array of operations
     */
    private static Operation[] getAllOperations(PathItem pathItem) {
        return new Operation[] {
            pathItem.getGet(),
            pathItem.getPost(),
            pathItem.getPut(),
            pathItem.getDelete(),
            pathItem.getPatch(),
            pathItem.getOptions(),
            pathItem.getHead(),
            pathItem.getTrace()
        };
    }
}
