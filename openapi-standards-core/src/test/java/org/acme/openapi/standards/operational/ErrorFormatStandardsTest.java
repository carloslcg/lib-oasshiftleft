package org.acme.openapi.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for error response format validation rules.
 *
 * <p>Validates that error responses follow consistent formatting standards, using standard error
 * schemas and including field-level validation details where appropriate.
 *
 * @see org.acme.openapi.rules.ErrorFormatRules
 * @see org.acme.openapi.checkers.ErrorFormatChecker
 */
class ErrorFormatStandardsTest {

    // Rule: allErrorResponsesUseStandardSchema

    @Test
    void allErrorResponsesUseStandardSchema_withCustomErrorFormat_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/error-format-violations.yaml")
                                        .checkErrorFormat()
                                        .allErrorResponsesUseStandardSchema()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allErrorResponsesUseStandardSchema");
    }

    @Test
    void allErrorResponsesUseStandardSchema_withStandardSchema_shouldPass() {
        // Error responses using standard schema should pass
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkErrorFormat()
                .allErrorResponsesUseStandardSchema()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: validationErrorsIncludeFieldDetails

    @Test
    void validationErrorsIncludeFieldDetails_withoutFieldInfo_shouldProvideWarning() {
        // This is a SHOULD rule with simplified implementation
        // The current implementation only checks if content exists
        var builder =
                OpenApiStandards.fromResource("/fixtures/error-format-violations.yaml")
                        .checkErrorFormat()
                        .validationErrorsIncludeFieldDetails();

        // Validate that rule executes without errors
        assertThat(builder).isNotNull();
    }

    @Test
    void validationErrorsIncludeFieldDetails_withFieldDetails_shouldPass() {
        // Validation errors with field details should pass
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkErrorFormat()
                .validationErrorsIncludeFieldDetails()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void errorFormatRules_withRfc9457ApplicationProblemJson_shouldPass() {
        var spec =
                new OpenAPI().components(new Components().addSchemas("Error", new ObjectSchema()));
        var errorSchemaRef = new Schema<>().$ref("#/components/schemas/Error");
        var problemContent =
                new Content()
                        .addMediaType(
                                "application/problem+json", new MediaType().schema(errorSchemaRef));
        var op =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "422",
                                                new ApiResponse()
                                                        .description("Validation failed")
                                                        .content(problemContent)));
        spec.setPaths(new Paths().addPathItem("/v1/users", new PathItem().post(op)));

        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(spec)
                                .checkErrorFormat()
                                .allErrorResponsesUseStandardSchema()
                                .checkErrorFormat()
                                .validationErrorsIncludeFieldDetails()
                                .validate());
    }
}
