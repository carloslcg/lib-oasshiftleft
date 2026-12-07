package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ErrorSchemaDetector")
class ErrorSchemaDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return notFound when spec is null")
    void shouldReturnNotFoundWhenSpecIsNull() {
        ErrorSchema result = ErrorSchemaDetector.detect(null);

        assertThat(result.isManifestoCompliant()).isFalse();
        assertThat(result.errorSchemaName()).isEmpty();
        assertThat(result.hasFieldErrors()).isFalse();
    }

    @Test
    @DisplayName("should return notFound when components are null")
    void shouldReturnNotFoundWhenComponentsAreNull() {
        OpenAPI spec = new OpenAPI();

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return notFound when schemas are empty")
    void shouldReturnNotFoundWhenSchemasAreEmpty() {
        OpenAPI spec = new OpenAPI().components(new Components());

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isFalse();
    }

    @Test
    @DisplayName("should detect standard Error schema with required fields")
    void shouldDetectStandardErrorSchema() {
        OpenAPI spec = createSpecWithErrorSchema("Error", true, false);

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isTrue();
        assertThat(result.errorSchemaName()).hasValue("Error");
        assertThat(result.hasFieldErrors()).isFalse();
    }

    @Test
    @DisplayName("should detect ErrorResponse schema")
    void shouldDetectErrorResponseSchema() {
        OpenAPI spec = createSpecWithErrorSchema("ErrorResponse", true, false);

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isTrue();
        assertThat(result.errorSchemaName()).hasValue("ErrorResponse");
    }

    @Test
    @DisplayName("should detect ApiError schema")
    void shouldDetectApiErrorSchema() {
        OpenAPI spec = createSpecWithErrorSchema("ApiError", true, false);

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isTrue();
        assertThat(result.errorSchemaName()).hasValue("ApiError");
    }

    @Test
    @DisplayName("should detect field errors property")
    void shouldDetectFieldErrorsProperty() {
        OpenAPI spec = createSpecWithErrorSchema("Error", true, true);

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isTrue();
        assertThat(result.hasFieldErrors()).isTrue();
    }

    @Test
    @DisplayName("should return notFound when code property is missing")
    void shouldReturnNotFoundWhenCodePropertyIsMissing() {
        ObjectSchema errorSchema = new ObjectSchema();
        errorSchema.addProperty("message", new StringSchema());

        OpenAPI spec = new OpenAPI().components(new Components().addSchemas("Error", errorSchema));

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return notFound when message property is missing")
    void shouldReturnNotFoundWhenMessagePropertyIsMissing() {
        ObjectSchema errorSchema = new ObjectSchema();
        errorSchema.addProperty("code", new StringSchema());

        OpenAPI spec = new OpenAPI().components(new Components().addSchemas("Error", errorSchema));

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return notFound when code is not a string")
    void shouldReturnNotFoundWhenCodeIsNotString() {
        ObjectSchema errorSchema = new ObjectSchema();
        Schema<?> codeSchema = new Schema<>();
        codeSchema.setType("integer");
        errorSchema.addProperty("code", codeSchema);
        errorSchema.addProperty("message", new StringSchema());

        OpenAPI spec = new OpenAPI().components(new Components().addSchemas("Error", errorSchema));

        ErrorSchema result = ErrorSchemaDetector.detect(spec);

        assertThat(result.isManifestoCompliant()).isFalse();
    }

    @Test
    @DisplayName("should use factory method notFound correctly")
    void shouldUseFactoryMethodNotFound() {
        ErrorSchema result = ErrorSchema.notFound();

        assertThat(result.isManifestoCompliant()).isFalse();
        assertThat(result.errorSchemaName()).isEmpty();
        assertThat(result.hasFieldErrors()).isFalse();
    }

    @Test
    @DisplayName("should use factory method compliant correctly")
    void shouldUseFactoryMethodCompliant() {
        ErrorSchema result = ErrorSchema.compliant("Error", true);

        assertThat(result.isManifestoCompliant()).isTrue();
        assertThat(result.errorSchemaName()).hasValue("Error");
        assertThat(result.hasFieldErrors()).isTrue();
    }

    // Helper methods

    private OpenAPI createSpecWithErrorSchema(
            String schemaName, boolean hasRequiredFields, boolean hasFieldErrors) {
        ObjectSchema errorSchema = new ObjectSchema();

        if (hasRequiredFields) {
            errorSchema.addProperty("code", new StringSchema());
            errorSchema.addProperty("message", new StringSchema());
        }

        if (hasFieldErrors) {
            ArraySchema errorsArray = new ArraySchema();
            ObjectSchema fieldError = new ObjectSchema();
            fieldError.addProperty("field", new StringSchema());
            fieldError.addProperty("message", new StringSchema());
            errorsArray.setItems(fieldError);
            errorSchema.addProperty("errors", errorsArray);
        }

        return new OpenAPI().components(new Components().addSchemas(schemaName, errorSchema));
    }
}
