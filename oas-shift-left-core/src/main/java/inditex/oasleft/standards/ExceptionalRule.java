package inditex.oasleft.standards;

import inditex.oasleft.rules.RequirementLevel;
import inditex.oasleft.rules.ValidationRule;
import inditex.oasleft.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Decorator for a registered validation rule that allows adding exceptions and justifications.
 *
 * <p>Enables a fluent API for opting out of specific rules for specific paths with a documented
 * reason.
 */
public final class ExceptionalRule {

    private final StandardsBuilder builder;
    private final ValidationContext context;
    private final ValidationRule rule;

    ExceptionalRule(StandardsBuilder builder, ValidationContext context, ValidationRule rule) {
        this.builder = Objects.requireNonNull(builder);
        this.context = Objects.requireNonNull(context);
        this.rule = Objects.requireNonNull(rule);
    }

    /**
     * Except specific paths from this rule.
     *
     * @param pathPatterns Path patterns to except (supports * wildcard)
     * @return this decorator for chaining
     */
    public ExceptionalRule except(String... pathPatterns) {
        for (var pattern : pathPatterns) {
            context.addException(rule, pattern);
        }
        return this;
    }

    /**
     * Provide a justification for why this rule is being excepted.
     *
     * @param justification Documented reason for the exception
     * @return this decorator for chaining
     */
    public ExceptionalRule withJustification(String justification) {
        context.setJustification(rule, justification);
        return this;
    }

    // Fluent delegators back to StandardsBuilder

    public StandardsBuilder checkResourceNaming() {
        return builder.checkResourceNaming();
    }

    public StandardsBuilder checkResourceNesting() {
        return builder.checkResourceNesting();
    }

    public StandardsBuilder checkSecurity() {
        return builder.checkSecurity();
    }

    public StandardsBuilder checkDocumentation() {
        return builder.checkDocumentation();
    }

    public ExceptionalRule checkVersioning() {
        return builder.checkVersioning();
    }

    public ExceptionalRule infoVersionUsesSemVer() {
        return builder.infoVersionUsesSemVer();
    }

    public void validate() {
        builder.validate();
    }

    public void validate(OpenAPI oldSpec) {
        builder.validate(oldSpec);
    }

    public void validateMustOnly() {
        builder.validateMustOnly();
    }

    public List<Violation> getViolations() {
        return builder.getViolations();
    }

    public List<Violation> getViolations(RequirementLevel level) {
        return builder.getViolations(level);
    }

    public ValidationScore score() {
        return builder.score();
    }

    public List<Violation> getViolations(OpenAPI oldSpec) {
        return builder.getViolations(oldSpec);
    }

    public boolean isValid() {
        return builder.isValid();
    }

    public boolean isValid(OpenAPI oldSpec) {
        return builder.isValid(oldSpec);
    }

    public StandardsBuilder detectBreakingChanges() {
        return builder.detectBreakingChanges();
    }

    public StandardsBuilder detectBreakingChangesAgainst(OpenAPI oldSpec) {
        return builder.detectBreakingChangesAgainst(oldSpec);
    }

    public StandardsBuilder detectBreakingChangesAgainst(String oldSpecPath) {
        return builder.detectBreakingChangesAgainst(oldSpecPath);
    }

    public StandardsBuilder detectBreakingChangesAgainstResource(String oldSpecResourcePath) {
        return builder.detectBreakingChangesAgainstResource(oldSpecResourcePath);
    }

    public StandardsBuilder checkCustom(Function<OpenAPI, List<Violation>> validator) {
        return builder.checkCustom(validator);
    }

    public StandardsBuilder checkCustom(
            String ruleName, Function<OpenAPI, List<Violation>> validator) {
        return builder.checkCustom(ruleName, validator);
    }

    public StandardsBuilder checkSchema() {
        return builder.checkSchema();
    }

    public StandardsBuilder checkQueryParameter() {
        return builder.checkQueryParameter();
    }

    public StandardsBuilder checkHttpMethods() {
        return builder.checkHttpMethods();
    }

    public StandardsBuilder checkStatusCodes() {
        return builder.checkStatusCodes();
    }

    public StandardsBuilder checkErrorFormat() {
        return builder.checkErrorFormat();
    }

    public StandardsBuilder checkPagination() {
        return builder.checkPagination();
    }

    public StandardsBuilder checkCaching() {
        return builder.checkCaching();
    }

    public StandardsBuilder checkSorting() {
        return builder.checkSorting();
    }

    public StandardsBuilder checkDeprecation() {
        return builder.checkDeprecation();
    }

    public StandardsBuilder checkContentNegotiation() {
        return builder.checkContentNegotiation();
    }

    public StandardsBuilder checkRateLimiting() {
        return builder.checkRateLimiting();
    }

    public StandardsBuilder checkCors() {
        return builder.checkCors();
    }

    public StandardsBuilder checkWebhook() {
        return builder.checkWebhook();
    }

    public StandardsBuilder checkCallback() {
        return builder.checkCallback();
    }

    public StandardsBuilder checkFiltering() {
        return builder.checkFiltering();
    }

    public StandardsBuilder checkHateoas() {
        return builder.checkHateoas();
    }

    public StandardsBuilder checkIdempotency() {
        return builder.checkIdempotency();
    }

    public StandardsBuilder checkBulkOperations() {
        return builder.checkBulkOperations();
    }
}
