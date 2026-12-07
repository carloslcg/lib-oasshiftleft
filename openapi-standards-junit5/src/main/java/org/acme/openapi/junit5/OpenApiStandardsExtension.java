package org.acme.openapi.junit5;

import java.util.Optional;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.standards.StandardsBuilder;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * JUnit5 extension for automatic OpenAPI standards validation.
 *
 * <p>This extension automatically validates OpenAPI specifications against configured standards
 * when tests are executed.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * @OpenApiSpec("/petstore-api.yaml")
 * @ValidateStandards(structural = true, security = true)
 * class PetstoreApiStandardsTest {
 *
 *     @Test
 *     void apiMeetsStandards() {
 *         // Validation happens automatically before this test runs
 *     }
 * }
 * }</pre>
 *
 * <p>The extension executes validation:
 *
 * <ul>
 *   <li>Before all tests (if annotation is on class)
 *   <li>Before each test (if annotation is on method)
 * </ul>
 *
 * <p>Validation failures throw {@link org.acme.openapi.violations.OpenApiValidationException},
 * causing the test to fail with detailed violation information.
 *
 * @see OpenApiSpec
 * @see ValidateStandards
 */
public class OpenApiStandardsExtension implements BeforeAllCallback, BeforeEachCallback {

    /**
     * Execute validation before all tests in the class.
     *
     * <p>Triggered when {@link OpenApiSpec} and {@link ValidateStandards} annotations are on the
     * test class.
     *
     * @param context JUnit extension context
     */
    @Override
    public void beforeAll(ExtensionContext context) {
        getAnnotationsFromClass(context).ifPresent(this::performValidation);
    }

    /**
     * Execute validation before each test method.
     *
     * <p>Triggered when {@link OpenApiSpec} and {@link ValidateStandards} annotations are on the
     * test method.
     *
     * @param context JUnit extension context
     */
    @Override
    public void beforeEach(ExtensionContext context) {
        getAnnotationsFromMethod(context).ifPresent(this::performValidation);
    }

    /**
     * Perform OpenAPI standards validation.
     *
     * @param config validation configuration from annotations
     */
    private void performValidation(ValidationConfig config) {
        var builder = loadSpec(config.spec());

        // Apply validation rules based on configuration
        configureValidationRules(builder, config);

        // Execute validation (throws exception if violations found)
        builder.validate();
    }

    /**
     * Load OpenAPI specification from configured location.
     *
     * @param spec OpenApiSpec annotation
     * @return StandardsBuilder for fluent validation
     */
    private StandardsBuilder loadSpec(OpenApiSpec spec) {
        var location = spec.value();

        // Detect location type and load accordingly
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return OpenApiStandards.fromUrl(location);
        } else if (location.startsWith("/")) {
            return OpenApiStandards.fromResource(location);
        } else {
            return OpenApiStandards.from(location);
        }
    }

    /**
     * Configure validation rules based on {@link ValidateStandards} annotation.
     *
     * @param builder standards builder
     * @param config validation configuration
     */
    private void configureValidationRules(StandardsBuilder builder, ValidationConfig config) {
        var standards = config.standards();

        // If 'all' is set, enable all categories
        if (standards.all()) {
            applyStructuralRules(builder, standards);
            applyOperationalRules(builder, standards);
            applySecurityRules(builder, standards);
            applyDocumentationRules(builder, standards);
            return;
        }

        // Otherwise, apply only enabled categories
        if (standards.structural()) {
            applyStructuralRules(builder, standards);
        }

        if (standards.operational()) {
            applyOperationalRules(builder, standards);
        }

        if (standards.security()) {
            applySecurityRules(builder, standards);
        }

        if (standards.documentation()) {
            applyDocumentationRules(builder, standards);
        }
    }

    /**
     * Apply structural validation rules.
     *
     * @param builder standards builder
     * @param standards validation configuration
     */
    private void applyStructuralRules(StandardsBuilder builder, ValidateStandards standards) {
        builder.checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .checkResourceNaming()
                .pathSegmentsMustUseKebabCase();

        builder.checkVersioning();

        builder.checkSchema().allSchemasNamed();

        applyExceptions(builder, standards);
    }

    /**
     * Apply operational validation rules.
     *
     * @param builder standards builder
     * @param standards validation configuration
     */
    private void applyOperationalRules(StandardsBuilder builder, ValidateStandards standards) {
        builder.checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .checkHttpMethods()
                .getCannotHaveRequestBody()
                .checkHttpMethods()
                .postCreationReturns201WithLocation()
                .checkHttpMethods()
                .deleteMustBeIdempotent()
                .checkHttpMethods()
                .putMustReplaceEntireResource()
                .checkHttpMethods()
                .patchMustBePartialUpdate();

        builder.checkErrorFormat().validationErrorsIncludeFieldDetails();

        builder.checkPagination().collectionsSupportPagination();

        applyExceptions(builder, standards);
    }

    /**
     * Apply security validation rules.
     *
     * @param builder standards builder
     * @param standards validation configuration
     */
    private void applySecurityRules(StandardsBuilder builder, ValidateStandards standards) {
        builder.checkSecurity()
                .productionServersMustUseHttps()
                .checkSecurity()
                .noSensitiveDataInUrls();

        // Apply exceptions if specified
        if (standards.except().length > 0) {
            var exceptionalRule =
                    builder.checkSecurity()
                            .allEndpointsRequireAuthByDefault()
                            .except(standards.except());

            if (!standards.justification().isEmpty()) {
                exceptionalRule.withJustification(standards.justification());
            }
        } else {
            builder.checkSecurity().allEndpointsRequireAuthByDefault();
        }
    }

    /**
     * Apply documentation validation rules.
     *
     * @param builder standards builder
     * @param standards validation configuration
     */
    private void applyDocumentationRules(StandardsBuilder builder, ValidateStandards standards) {
        builder.checkDocumentation()
                .infoObjectComplete()
                .checkDocumentation()
                .allOperationsHaveDescriptions()
                .checkDocumentation()
                .allOperationsHaveOperationId()
                .checkDocumentation()
                .allSchemaPropertiesHaveDescriptions();

        applyExceptions(builder, standards);
    }

    /**
     * Apply exception patterns to builder.
     *
     * @param builder standards builder
     * @param standards validation configuration
     */
    private void applyExceptions(StandardsBuilder builder, ValidateStandards standards) {
        // Exceptions are applied per-rule basis in rule-specific methods
        // This method is a placeholder for future exception handling logic
    }

    /**
     * Get annotations from test class.
     *
     * @param context JUnit extension context
     * @return validation configuration if annotations present
     */
    private Optional<ValidationConfig> getAnnotationsFromClass(ExtensionContext context) {
        return context.getTestClass()
                .flatMap(
                        testClass -> {
                            var spec = testClass.getAnnotation(OpenApiSpec.class);
                            var standards = testClass.getAnnotation(ValidateStandards.class);

                            if (spec != null && standards != null) {
                                return Optional.of(new ValidationConfig(spec, standards));
                            }
                            return Optional.empty();
                        });
    }

    /**
     * Get annotations from test method.
     *
     * @param context JUnit extension context
     * @return validation configuration if annotations present
     */
    private Optional<ValidationConfig> getAnnotationsFromMethod(ExtensionContext context) {
        return context.getTestMethod()
                .flatMap(
                        testMethod -> {
                            var spec = testMethod.getAnnotation(OpenApiSpec.class);
                            var standards = testMethod.getAnnotation(ValidateStandards.class);

                            if (spec != null && standards != null) {
                                return Optional.of(new ValidationConfig(spec, standards));
                            }
                            return Optional.empty();
                        });
    }

    /**
     * Internal record holding validation configuration.
     *
     * @param spec OpenAPI spec annotation
     * @param standards validation standards annotation
     */
    private record ValidationConfig(OpenApiSpec spec, ValidateStandards standards) {}
}
