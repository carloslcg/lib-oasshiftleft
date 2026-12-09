package com.inditex.oas.shift.left.standards.documentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;

/**
 * Tests for documentation quality validation rules.
 *
 * <p>Validates that APIs are properly documented with complete metadata, operation descriptions,
 * operation IDs for SDK generation, request/response examples, and schema property descriptions.
 *
 * @see com.inditex.oas.shift.left.rules.DocumentationRules
 * @see com.inditex.oas.shift.left.checkers.DocumentationChecker
 */
class DocumentationStandardsTest {

    // Rule: infoObjectComplete

    @Test
    void infoObjectComplete_withMissingContact_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                                        .checkDocumentation()
                                        .infoObjectComplete()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("infoObjectComplete");

        assertThat(
                        OasShiftLeft.from(new OpenAPI())
                                .checkDocumentation()
                                .infoObjectComplete()
                                .getViolations())
                .hasSize(1);
        assertThat(
                        OasShiftLeft.from(
                                        new OpenAPI()
                                                .info(
                                                        new Info()
                                                                .title(" ")
                                                                .version(" ")
                                                                .description(" ")
                                                                .contact(new Contact())))
                                .checkDocumentation()
                                .infoObjectComplete()
                                .getViolations())
                .hasSize(4);
    }

    @Test
    void infoObjectComplete_withCompleteInfo_shouldPass() {
        // APIs with complete info object should pass
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkDocumentation()
                .infoObjectComplete()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allOperationsHaveDescriptions

    @Test
    void allOperationsHaveDescriptions_withMissingDescription_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                                        .checkDocumentation()
                                        .allOperationsHaveDescriptions()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allOperationsHaveDescriptions");
    }

    @Test
    void allOperationsHaveDescriptions_withDescriptions_shouldPass() {
        // Operations with descriptions should pass
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkDocumentation()
                .allOperationsHaveDescriptions()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allOperationsHaveOperationId

    @Test
    void allOperationsHaveOperationId_withMissingOperationId_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                                        .checkDocumentation()
                                        .allOperationsHaveOperationId()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allOperationsHaveOperationId");
    }

    @Test
    void allOperationsHaveOperationId_withOperationIds_shouldPass() {
        // Operations with operationId should pass
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkDocumentation()
                .allOperationsHaveOperationId()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allOperationsIncludeExamples

    @Test
    void allOperationsIncludeExamples_withoutExamples_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                                        .checkDocumentation()
                                        .allOperationsIncludeExamples()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allOperationsIncludeExamples");
    }

    @Test
    void allOperationsIncludeExamples_withExamples_shouldPass() {
        // Even without examples in fixture, this is a SHOULD rule with simplified check
        // The implementation only checks if responses have content, not actual examples
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkDocumentation()
                .allOperationsIncludeExamples()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allSchemaPropertiesHaveDescriptions

    @Test
    void allSchemaPropertiesHaveDescriptions_withUndocumentedProperties_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                                        .checkDocumentation()
                                        .allSchemaPropertiesHaveDescriptions()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allSchemaPropertiesHaveDescriptions");
    }

    @Test
    void allSchemaPropertiesHaveDescriptions_withDescriptions_shouldPass() {
        // Schema properties with descriptions should pass
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkDocumentation()
                .allSchemaPropertiesHaveDescriptions()
                .validate();

        // No exception thrown = test passes
    }
}
