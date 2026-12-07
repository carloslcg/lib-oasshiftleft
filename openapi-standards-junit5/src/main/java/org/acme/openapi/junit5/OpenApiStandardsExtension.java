package org.acme.openapi.junit5;

import java.util.Optional;
import org.acme.openapi.standards.ApiConvention;
import org.acme.openapi.standards.ExceptionalRule;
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
        var resolveReferences = spec.resolveReferences();

        if (location.startsWith("http://") || location.startsWith("https://")) {
            return OpenApiStandards.fromUrl(location, resolveReferences);
        } else if (location.startsWith("/")) {
            return OpenApiStandards.fromResource(location, resolveReferences);
        } else {
            return OpenApiStandards.from(location, resolveReferences);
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

        var hasExplicitCategories =
                standards.all()
                        || standards.structural()
                        || standards.operational()
                        || standards.security()
                        || standards.documentation()
                        || standards.advanced();

        if (!hasExplicitCategories) {
            if (standards.convention() != null && standards.convention() != ApiConvention.NONE) {
                builder.withConvention(standards.convention());
                if (standards.except().length > 0) {
                    builder.except(standards.except());
                    if (!standards.justification().isEmpty()) {
                        builder.withJustification(standards.justification());
                    }
                }
            }
            return;
        }

        if (standards.all()) {
            applyStructuralRules(builder, standards);
            applyOperationalRules(builder, standards);
            applySecurityRules(builder, standards);
            applyDocumentationRules(builder, standards);
            if (standards.advanced()) {
                applyAdvancedRules(builder, standards);
            }
            return;
        }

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

        if (standards.advanced()) {
            applyAdvancedRules(builder, standards);
        }
    }

    private void applyStructuralRules(StandardsBuilder builder, ValidateStandards standards) {
        withExceptions(builder.checkResourceNaming().collectionsMustUsePluralNouns(), standards);
        withExceptions(builder.checkResourceNaming().pathSegmentsMustUseKebabCase(), standards);
        withExceptions(builder.checkResourceNesting().maximumDepth(3), standards);
        withExceptions(builder.checkVersioning(), standards);
        withExceptions(builder.checkSchema().noInlineSchemas(), standards);
        withExceptions(builder.checkSchema().allSchemasNamed(), standards);
        withExceptions(builder.checkQueryParameter().queryParametersHaveSchema(), standards);
    }

    private void applyOperationalRules(StandardsBuilder builder, ValidateStandards standards) {
        withExceptions(builder.checkHttpMethods().getMustBeSafeAndIdempotent(), standards);
        withExceptions(builder.checkHttpMethods().getCannotHaveRequestBody(), standards);
        withExceptions(builder.checkHttpMethods().postCreationReturns201WithLocation(), standards);
        withExceptions(builder.checkHttpMethods().deleteMustBeIdempotent(), standards);
        withExceptions(builder.checkHttpMethods().putMustReplaceEntireResource(), standards);
        withExceptions(builder.checkHttpMethods().patchMustBePartialUpdate(), standards);
        withExceptions(builder.checkStatusCodes().successResponsesMustUse2xx(), standards);
        withExceptions(builder.checkStatusCodes().rateLimitMustIncludeRetryAfter(), standards);
        withExceptions(
                builder.checkStatusCodes().serviceUnavailableMustIncludeRetryAfter(), standards);
        withExceptions(builder.checkErrorFormat().validationErrorsIncludeFieldDetails(), standards);
        withExceptions(builder.checkPagination().collectionsSupportPagination(), standards);
        withExceptions(builder.checkContentNegotiation().allEndpointsSupportJson(), standards);
    }

    private void applySecurityRules(StandardsBuilder builder, ValidateStandards standards) {
        withExceptions(builder.checkSecurity().productionServersMustUseHttps(), standards);
        withExceptions(builder.checkSecurity().noBasicAuthOverHttp(), standards);
        withExceptions(builder.checkSecurity().noSensitiveDataInUrls(), standards);
        withExceptions(builder.checkSecurity().allEndpointsRequireAuthByDefault(), standards);
        withExceptions(builder.checkCors().noWildcardOriginWithCredentials(), standards);
    }

    private void applyDocumentationRules(StandardsBuilder builder, ValidateStandards standards) {
        withExceptions(builder.checkDocumentation().infoObjectComplete(), standards);
        withExceptions(builder.checkDocumentation().allOperationsHaveDescriptions(), standards);
        withExceptions(builder.checkDocumentation().allOperationsHaveOperationId(), standards);
        withExceptions(
                builder.checkDocumentation().allSchemaPropertiesHaveDescriptions(), standards);
    }

    private void applyAdvancedRules(StandardsBuilder builder, ValidateStandards standards) {
        withExceptions(builder.checkWebhook().webhookSecurityValidation(), standards);
        withExceptions(builder.checkCallback().callbackSchemaValidation(), standards);
        withExceptions(builder.checkHateoas().includesLinkRelations(), standards);
        withExceptions(builder.checkHateoas().linksFollowRFC8288(), standards);
        withExceptions(
                builder.checkIdempotency().mutationOperationsIncludeIdempotencyKey(), standards);
        withExceptions(builder.checkBulkOperations().bulkRequestsHaveLimits(), standards);
    }

    private void withExceptions(ExceptionalRule rule, ValidateStandards standards) {
        if (standards.except().length > 0) {
            rule.except(standards.except());
            if (!standards.justification().isEmpty()) {
                rule.withJustification(standards.justification());
            }
        }
    }

    private Optional<ValidationConfig> getAnnotationsFromClass(ExtensionContext context) {
        return context.getTestClass()
                .flatMap(testClass -> {
                    var spec = testClass.getAnnotation(OpenApiSpec.class);
                    var standards = testClass.getAnnotation(ValidateStandards.class);

                    if (spec != null && standards != null) {
                        return Optional.of(new ValidationConfig(spec, standards));
                    }
                    return Optional.empty();
                });
    }

    private Optional<ValidationConfig> getAnnotationsFromMethod(ExtensionContext context) {
        return context.getTestMethod()
                .flatMap(testMethod -> {
                    var methodSpec = testMethod.getAnnotation(OpenApiSpec.class);
                    var methodStandards = testMethod.getAnnotation(ValidateStandards.class);

                    if (methodSpec == null && methodStandards == null) {
                        return Optional.empty();
                    }

                    var testClass = context.getTestClass().orElse(null);
                    var resolvedSpec =
                            methodSpec != null
                                    ? methodSpec
                                    : (testClass != null
                                            ? testClass.getAnnotation(OpenApiSpec.class)
                                            : null);
                    var resolvedStandards =
                            methodStandards != null
                                    ? methodStandards
                                    : (testClass != null
                                            ? testClass.getAnnotation(ValidateStandards.class)
                                            : null);

                    if (resolvedSpec != null && resolvedStandards != null) {
                        return Optional.of(new ValidationConfig(resolvedSpec, resolvedStandards));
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
