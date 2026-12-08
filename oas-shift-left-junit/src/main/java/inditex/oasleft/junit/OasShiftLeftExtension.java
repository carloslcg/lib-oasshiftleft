package inditex.oasleft.junit;

import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.ExceptionalRule;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.StandardsBuilder;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * JUnit extension for automatic OpenAPI Shift-Left ({@code OAS<<}) validation driven by {@link
 * ValidateOas}.
 *
 * @see ValidateOas
 */
public class OasShiftLeftExtension implements BeforeAllCallback, BeforeEachCallback {

    @Override
    public void beforeAll(ExtensionContext context) {
        context.getTestClass()
                .filter(this::hasClassLevelValidationTarget)
                .map(testClass -> testClass.getAnnotation(ValidateOas.class))
                .filter(annotation -> !annotation.value().isEmpty())
                .ifPresent(annotation -> performValidation(annotation.value(), annotation));
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        context.getTestMethod()
                .map(testMethod -> testMethod.getAnnotation(ValidateOas.class))
                .ifPresent(methodAnnotation -> {
                    var classAnnotation =
                            context.getRequiredTestClass().getAnnotation(ValidateOas.class);
                    var location =
                            !methodAnnotation.value().isEmpty()
                                    ? methodAnnotation.value()
                                    : (classAnnotation != null ? classAnnotation.value() : "");
                    if (!location.isEmpty()) {
                        performValidation(location, methodAnnotation);
                    }
                });
    }

    private boolean hasClassLevelValidationTarget(Class<?> testClass) {
        return testClass.isAnnotationPresent(ValidateOas.class)
                && Arrays.stream(testClass.getDeclaredMethods())
                        .anyMatch(m ->
                                m.isAnnotationPresent(Test.class)
                                        && !m.isAnnotationPresent(ValidateOas.class));
    }

    private void performValidation(String location, ValidateOas standards) {
        var builder = loadSpec(location, standards.resolveReferences());
        configureValidationRules(builder, standards);
        builder.validate();
    }

    private StandardsBuilder loadSpec(String location, boolean resolveReferences) {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return OasShiftLeft.fromUrl(location, resolveReferences);
        } else if (location.startsWith("/")) {
            return OasShiftLeft.fromResource(location, resolveReferences);
        } else {
            return OasShiftLeft.from(location, resolveReferences);
        }
    }

    private void configureValidationRules(StandardsBuilder builder, ValidateOas standards) {
        var hasExplicitCategories =
                standards.all()
                        || standards.structural()
                        || standards.operational()
                        || standards.security()
                        || standards.documentation()
                        || standards.advanced();

        if (!hasExplicitCategories) {
            if (standards.convention() != ApiConvention.NONE) {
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

        if (standards.structural() || standards.all()) {
            applyStructuralRules(builder, standards);
        }

        if (standards.operational() || standards.all()) {
            applyOperationalRules(builder, standards);
        }

        if (standards.security() || standards.all()) {
            applySecurityRules(builder, standards);
        }

        if (standards.documentation() || standards.all()) {
            applyDocumentationRules(builder, standards);
        }

        if (standards.advanced()) {
            applyAdvancedRules(builder, standards);
        }
    }

    private void applyStructuralRules(StandardsBuilder builder, ValidateOas standards) {
        withExceptions(builder.checkResourceNaming().collectionsMustUsePluralNouns(), standards);
        withExceptions(builder.checkResourceNaming().pathSegmentsMustUseKebabCase(), standards);
        withExceptions(builder.checkResourceNesting().maximumDepth(3), standards);
        withExceptions(builder.checkVersioning(), standards);
        withExceptions(builder.checkSchema().noInlineSchemas(), standards);
        withExceptions(builder.checkSchema().allSchemasNamed(), standards);
        withExceptions(builder.checkQueryParameter().queryParametersHaveSchema(), standards);
    }

    private void applyOperationalRules(StandardsBuilder builder, ValidateOas standards) {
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

    private void applySecurityRules(StandardsBuilder builder, ValidateOas standards) {
        withExceptions(builder.checkSecurity().productionServersMustUseHttps(), standards);
        withExceptions(builder.checkSecurity().noBasicAuthOverHttp(), standards);
        withExceptions(builder.checkSecurity().noSensitiveDataInUrls(), standards);
        withExceptions(builder.checkSecurity().allEndpointsRequireAuthByDefault(), standards);
        withExceptions(builder.checkCors().noWildcardOriginWithCredentials(), standards);
    }

    private void applyDocumentationRules(StandardsBuilder builder, ValidateOas standards) {
        withExceptions(builder.checkDocumentation().infoObjectComplete(), standards);
        withExceptions(builder.checkDocumentation().allOperationsHaveDescriptions(), standards);
        withExceptions(builder.checkDocumentation().allOperationsHaveOperationId(), standards);
        withExceptions(
                builder.checkDocumentation().allSchemaPropertiesHaveDescriptions(), standards);
    }

    private void applyAdvancedRules(StandardsBuilder builder, ValidateOas standards) {
        withExceptions(builder.checkWebhook().webhookSecurityValidation(), standards);
        withExceptions(builder.checkCallback().callbackSchemaValidation(), standards);
        withExceptions(builder.checkHateoas().includesLinkRelations(), standards);
        withExceptions(builder.checkHateoas().linksFollowRFC8288(), standards);
        withExceptions(
                builder.checkIdempotency().mutationOperationsIncludeIdempotencyKey(), standards);
        withExceptions(builder.checkBulkOperations().bulkRequestsHaveLimits(), standards);
    }

    private void withExceptions(ExceptionalRule rule, ValidateOas standards) {
        if (standards.except().length > 0) {
            rule.except(standards.except());
            if (!standards.justification().isEmpty()) {
                rule.withJustification(standards.justification());
            }
        }
    }
}
