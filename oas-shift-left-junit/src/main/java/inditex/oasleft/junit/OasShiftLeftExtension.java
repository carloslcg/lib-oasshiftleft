package inditex.oasleft.junit;

import inditex.oasleft.standards.ApiConvention;
import inditex.oasleft.standards.ExceptionalRule;
import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.standards.StandardsBuilder;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;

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
                .ifPresent(annotation -> performValidation(ResolvedConfig.from(annotation, null)));
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        context.getTestMethod()
                .map(testMethod -> testMethod.getAnnotation(ValidateOas.class))
                .ifPresent(methodAnnotation -> {
                    var classAnnotation =
                            context.getRequiredTestClass().getAnnotation(ValidateOas.class);
                    performValidation(ResolvedConfig.from(methodAnnotation, classAnnotation));
                });
    }

    private boolean hasClassLevelValidationTarget(Class<?> testClass) {
        if (!testClass.isAnnotationPresent(ValidateOas.class)) {
            return false;
        }
        return ReflectionSupport.findMethods(
                        testClass, this::isPlainJUnitTestMethod, HierarchyTraversalMode.TOP_DOWN)
                .stream()
                .findAny()
                .isPresent();
    }

    private boolean isPlainJUnitTestMethod(Method method) {
        if (method.isAnnotationPresent(ValidateOas.class)) {
            return false;
        }
        return AnnotationSupport.isAnnotated(method, Test.class)
                || AnnotationSupport.isAnnotated(method, TestTemplate.class)
                || AnnotationSupport.isAnnotated(method, TestFactory.class);
    }

    void performValidation(ResolvedConfig config) {
        var builder = loadSpec(config.location(), config.resolveReferences());
        configureValidationRules(builder, config);
        builder.validate();
    }

    StandardsBuilder loadSpec(String location, boolean resolveReferences) {
        if (location.isEmpty()) {
            return OasShiftLeft.fromDefault(resolveReferences);
        }
        if (location.startsWith("classpath:")) {
            var resource = location.substring("classpath:".length());
            return OasShiftLeft.fromResource(
                    resource.startsWith("/") ? resource : "/" + resource, resolveReferences);
        }
        if (location.startsWith("file:")) {
            return OasShiftLeft.from(location.substring("file:".length()), resolveReferences);
        }
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return OasShiftLeft.fromUrl(location, resolveReferences);
        }
        if (Files.isRegularFile(Path.of(location))) {
            return OasShiftLeft.from(location, resolveReferences);
        }
        return OasShiftLeft.fromResource(
                location.startsWith("/") ? location : "/" + location, resolveReferences);
    }

    private void configureValidationRules(StandardsBuilder builder, ResolvedConfig config) {
        var standards = config.standards();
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
                if (config.except().length > 0) {
                    builder.except(config.except());
                    if (!config.justification().isEmpty()) {
                        builder.withJustification(config.justification());
                    }
                }
            }
            return;
        }

        if (standards.structural() || standards.all()) {
            applyStructuralRules(builder, config);
        }

        if (standards.operational() || standards.all()) {
            applyOperationalRules(builder, config);
        }

        if (standards.security() || standards.all()) {
            applySecurityRules(builder, config);
        }

        if (standards.documentation() || standards.all()) {
            applyDocumentationRules(builder, config);
        }

        if (standards.advanced()) {
            applyAdvancedRules(builder, config);
        }
    }

    private void applyStructuralRules(StandardsBuilder builder, ResolvedConfig config) {
        withExceptions(builder.checkResourceNaming().collectionsMustUsePluralNouns(), config);
        withExceptions(builder.checkResourceNaming().pathSegmentsMustUseKebabCase(), config);
        withExceptions(builder.checkResourceNesting().maximumDepth(3), config);
        withExceptions(builder.checkVersioning(), config);
        withExceptions(builder.checkSchema().noInlineSchemas(), config);
        withExceptions(builder.checkSchema().allSchemasNamed(), config);
        withExceptions(builder.checkQueryParameter().queryParametersHaveSchema(), config);
    }

    private void applyOperationalRules(StandardsBuilder builder, ResolvedConfig config) {
        withExceptions(builder.checkHttpMethods().getMustBeSafeAndIdempotent(), config);
        withExceptions(builder.checkHttpMethods().getCannotHaveRequestBody(), config);
        withExceptions(builder.checkHttpMethods().postCreationReturns201WithLocation(), config);
        withExceptions(builder.checkHttpMethods().deleteMustBeIdempotent(), config);
        withExceptions(builder.checkHttpMethods().putMustReplaceEntireResource(), config);
        withExceptions(builder.checkHttpMethods().patchMustBePartialUpdate(), config);
        withExceptions(builder.checkStatusCodes().successResponsesMustUse2xx(), config);
        withExceptions(builder.checkStatusCodes().rateLimitMustIncludeRetryAfter(), config);
        withExceptions(
                builder.checkStatusCodes().serviceUnavailableMustIncludeRetryAfter(), config);
        withExceptions(builder.checkErrorFormat().validationErrorsIncludeFieldDetails(), config);
        withExceptions(builder.checkPagination().collectionsSupportPagination(), config);
        withExceptions(builder.checkContentNegotiation().allEndpointsSupportJson(), config);
    }

    private void applySecurityRules(StandardsBuilder builder, ResolvedConfig config) {
        withExceptions(builder.checkSecurity().productionServersMustUseHttps(), config);
        withExceptions(builder.checkSecurity().noBasicAuthOverHttp(), config);
        withExceptions(builder.checkSecurity().noSensitiveDataInUrls(), config);
        withExceptions(builder.checkSecurity().allEndpointsRequireAuthByDefault(), config);
        withExceptions(builder.checkCors().noWildcardOriginWithCredentials(), config);
    }

    private void applyDocumentationRules(StandardsBuilder builder, ResolvedConfig config) {
        withExceptions(builder.checkDocumentation().infoObjectComplete(), config);
        withExceptions(builder.checkDocumentation().allOperationsHaveDescriptions(), config);
        withExceptions(builder.checkDocumentation().allOperationsHaveOperationId(), config);
        withExceptions(builder.checkDocumentation().allSchemaPropertiesHaveDescriptions(), config);
    }

    private void applyAdvancedRules(StandardsBuilder builder, ResolvedConfig config) {
        withExceptions(builder.checkWebhook().webhookSecurityValidation(), config);
        withExceptions(builder.checkCallback().callbackSchemaValidation(), config);
        withExceptions(builder.checkHateoas().includesLinkRelations(), config);
        withExceptions(builder.checkHateoas().linksFollowRFC8288(), config);
        withExceptions(
                builder.checkIdempotency().mutationOperationsIncludeIdempotencyKey(), config);
        withExceptions(builder.checkBulkOperations().bulkRequestsHaveLimits(), config);
    }

    private void withExceptions(ExceptionalRule rule, ResolvedConfig config) {
        if (config.except().length > 0) {
            rule.except(config.except());
            if (!config.justification().isEmpty()) {
                rule.withJustification(config.justification());
            }
        }
    }

    record ResolvedConfig(
            String location,
            boolean resolveReferences,
            String[] except,
            String justification,
            ValidateOas standards) {

        static ResolvedConfig from(ValidateOas primary, ValidateOas fallback) {
            var location =
                    !primary.value().isEmpty()
                            ? primary.value()
                            : (fallback != null ? fallback.value() : "");
            var resolveReferences =
                    primary.resolveReferences()
                            && (fallback == null || fallback.resolveReferences());
            var mergedExcept = new LinkedHashSet<String>();
            if (fallback != null) {
                mergedExcept.addAll(List.of(fallback.except()));
            }
            mergedExcept.addAll(List.of(primary.except()));
            var justification =
                    !primary.justification().isEmpty()
                            ? primary.justification()
                            : (fallback != null ? fallback.justification() : "");
            return new ResolvedConfig(
                    location,
                    resolveReferences,
                    mergedExcept.toArray(String[]::new),
                    justification,
                    primary);
        }
    }
}
