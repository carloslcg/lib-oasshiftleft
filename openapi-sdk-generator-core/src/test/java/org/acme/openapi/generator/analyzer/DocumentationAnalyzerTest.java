package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DocumentationAnalyzer")
class DocumentationAnalyzerTest implements WithAssertions {

    @Test
    @DisplayName("should return poor when spec is null")
    void shouldReturnPoorWhenSpecIsNull() {
        DocumentationQuality result = DocumentationAnalyzer.analyze(null);

        assertThat(result.hasCompleteInfo()).isFalse();
        assertThat(result.descriptionCompleteness()).isZero();
        assertThat(result.operationIdCompleteness()).isZero();
        assertThat(result.exampleCompleteness()).isZero();
        assertThat(result.meetsThreshold()).isFalse();
        assertThat(result.overallScore()).isZero();
    }

    @Test
    @DisplayName("should detect complete info object")
    void shouldDetectCompleteInfo() {
        OpenAPI spec = createSpecWithCompleteInfo();

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.hasCompleteInfo()).isTrue();
    }

    @Test
    @DisplayName("should detect incomplete info object")
    void shouldDetectIncompleteInfo() {
        OpenAPI spec = new OpenAPI();
        spec.setInfo(new Info().title("Test API").version("1.0.0")); // Missing description and
        // contact

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.hasCompleteInfo()).isFalse();
    }

    @Test
    @DisplayName("should calculate description completeness")
    void shouldCalculateDescriptionCompleteness() {
        OpenAPI spec = createSpecWithOperations(true, false);

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.descriptionCompleteness()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("should calculate operationId completeness")
    void shouldCalculateOperationIdCompleteness() {
        OpenAPI spec = createSpecWithOperations(false, true);

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.operationIdCompleteness()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("should calculate example completeness")
    void shouldCalculateExampleCompleteness() {
        OpenAPI spec = createSpecWithSchemas(true);

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.exampleCompleteness()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("should detect documentation meeting quality threshold")
    void shouldDetectQualityThresholdMet() {
        OpenAPI spec = createFullyDocumentedSpec();

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.meetsThreshold()).isTrue();
        assertThat(result.overallScore()).isGreaterThanOrEqualTo(0.8);
        assertThat(result.qualityRating()).isIn("Excellent", "Good");
    }

    @Test
    @DisplayName("should detect documentation not meeting quality threshold")
    void shouldDetectQualityThresholdNotMet() {
        OpenAPI spec = new OpenAPI();
        spec.setInfo(new Info().title("Test").version("1.0")); // Minimal info

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        assertThat(result.meetsThreshold()).isFalse();
        assertThat(result.overallScore()).isLessThan(0.8);
    }

    @Test
    @DisplayName("should return quality ratings correctly")
    void shouldReturnQualityRatings() {
        assertThat(DocumentationQuality.poor().qualityRating()).isEqualTo("Needs Improvement");

        // Fair: averageScore = (1.0 + 0.7 + 0.7 + 0.7) / 4 = 0.775 -> Fair (>= 0.6, < 0.8)
        DocumentationQuality fair = new DocumentationQuality(true, 0.7, 0.7, 0.7, false);
        assertThat(fair.qualityRating()).isEqualTo("Fair");

        DocumentationQuality good = new DocumentationQuality(true, 0.8, 0.8, 0.8, true);
        assertThat(good.qualityRating()).isEqualTo("Good");

        DocumentationQuality excellent = new DocumentationQuality(true, 1.0, 1.0, 1.0, true);
        assertThat(excellent.qualityRating()).isEqualTo("Excellent");
    }

    @Test
    @DisplayName("should handle specs with no operations")
    void shouldHandleNoOperations() {
        OpenAPI spec = createSpecWithCompleteInfo();
        // No paths added

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        // No operations means 100% completeness for operations
        assertThat(result.descriptionCompleteness()).isEqualTo(1.0);
        assertThat(result.operationIdCompleteness()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("should handle specs with no schemas")
    void shouldHandleNoSchemas() {
        OpenAPI spec = createSpecWithCompleteInfo();
        // No components/schemas added

        DocumentationQuality result = DocumentationAnalyzer.analyze(spec);

        // No schemas means 100% completeness for examples
        assertThat(result.exampleCompleteness()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("should use factory method poor correctly")
    void shouldUseFactoryMethodPoor() {
        DocumentationQuality result = DocumentationQuality.poor();

        assertThat(result.hasCompleteInfo()).isFalse();
        assertThat(result.descriptionCompleteness()).isZero();
        assertThat(result.operationIdCompleteness()).isZero();
        assertThat(result.exampleCompleteness()).isZero();
        assertThat(result.meetsThreshold()).isFalse();
    }

    // Helper methods

    private OpenAPI createSpecWithCompleteInfo() {
        Contact contact = new Contact().name("API Support").email("support@example.com");

        Info info =
                new Info()
                        .title("Test API")
                        .version("1.0.0")
                        .description("A test API")
                        .contact(contact);

        return new OpenAPI().info(info);
    }

    private OpenAPI createSpecWithOperations(boolean withDescription, boolean withOperationId) {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        Operation getOp = new Operation();
        if (withDescription) {
            getOp.setDescription("Get operation");
        }
        if (withOperationId) {
            getOp.setOperationId("getOperation");
        }

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/test", pathItem);
        return spec;
    }

    private OpenAPI createSpecWithSchemas(boolean withExamples) {
        OpenAPI spec = new OpenAPI().components(new Components());

        Schema<?> schema = new Schema<>();
        schema.setType("object");
        if (withExamples) {
            schema.setExample("{ \"test\": \"value\" }");
        }

        spec.getComponents().addSchemas("TestSchema", schema);
        return spec;
    }

    private OpenAPI createFullyDocumentedSpec() {
        OpenAPI spec = createSpecWithCompleteInfo();
        spec.setPaths(new Paths());

        Operation getOp = new Operation();
        getOp.setDescription("Get all users");
        getOp.setOperationId("getUsers");

        PathItem pathItem = new PathItem();
        pathItem.setGet(getOp);

        spec.getPaths().addPathItem("/users", pathItem);

        // Add schema with example
        spec.setComponents(new Components());
        Schema<?> schema = new Schema<>();
        schema.setType("object");
        schema.setExample("{ \"id\": 1, \"name\": \"John\" }");
        spec.getComponents().addSchemas("User", schema);

        return spec;
    }
}
