package com.inditex.oas.shift.left.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/** Tests for bulk/batch operation validation rules. */
class BulkOperationsRulesTest {

    private static final String BASE_PATH = "src/test/resources/advanced/bulk-operations/";

    @Test
    void shouldPassWhenBulkOperationsSupported() {
        // Valid: Collection endpoint with bulk POST accepting array
        OasShiftLeft.from(BASE_PATH + "valid-bulk-operations.yaml")
                .checkBulkOperations()
                .bulkOperationsSupported()
                .validate();
    }

    @Test
    void shouldFailWhenCollectionMissingBulkSupport() {
        assertThatThrownBy(() ->
                        OasShiftLeft.from(BASE_PATH + "missing-bulk-support.yaml")
                                .checkBulkOperations()
                                .bulkOperationsSupported()
                                .validate())
                .isInstanceOf(OasValidationException.class)
                .hasMessageContaining("bulkOperationsSupported")
                .hasMessageContaining("missing bulk operation support");
    }

    @Test
    void shouldPassWhenBulkRequestsHaveLimits() {
        // Valid: Bulk operation with maxItems and 413 response
        OasShiftLeft.from(BASE_PATH + "valid-bulk-with-limits.yaml")
                .checkBulkOperations()
                .bulkRequestsHaveLimits()
                .validate();
    }

    @Test
    void shouldFailWhenBulkRequestsMissingLimits() {
        assertThatThrownBy(() ->
                        OasShiftLeft.from(BASE_PATH + "missing-bulk-limits.yaml")
                                .checkBulkOperations()
                                .bulkRequestsHaveLimits()
                                .validate())
                .isInstanceOf(OasValidationException.class)
                .hasMessageContaining("bulkRequestsHaveLimits")
                .hasMessageContaining("missing size limits or 413 response");
    }

    @Test
    void shouldPassWhenBulkResponsesIncludeItemResults() {
        // Valid: Bulk response with per-item results
        OasShiftLeft.from(BASE_PATH + "valid-bulk-item-results.yaml")
                .checkBulkOperations()
                .bulkResponsesIncludeItemResults()
                .validate();
    }

    @Test
    void shouldFailWhenBulkResponsesMissingItemResults() {
        assertThatThrownBy(() ->
                        OasShiftLeft.from(BASE_PATH + "missing-item-results.yaml")
                                .checkBulkOperations()
                                .bulkResponsesIncludeItemResults()
                                .validate())
                .isInstanceOf(OasValidationException.class)
                .hasMessageContaining("bulkResponsesIncludeItemResults")
                .hasMessageContaining("missing item-level results");
    }

    @Test
    void shouldPassWhenBulkOperationsSupportPartialSuccess() {
        // Valid: Bulk operation with 207 Multi-Status response
        OasShiftLeft.from(BASE_PATH + "valid-partial-success.yaml")
                .checkBulkOperations()
                .bulkOperationsSupportPartialSuccess()
                .validate();
    }

    @Test
    void shouldFailWhenBulkOperationsMissingPartialSuccessSupport() {
        assertThatThrownBy(() ->
                        OasShiftLeft.from(BASE_PATH + "missing-partial-success-support.yaml")
                                .checkBulkOperations()
                                .bulkOperationsSupportPartialSuccess()
                                .validate())
                .isInstanceOf(OasValidationException.class)
                .hasMessageContaining("bulkOperationsSupportPartialSuccess")
                .hasMessageContaining("missing 207 Multi-Status response");
    }

    @Test
    void shouldPassAllBulkOperationsRulesTogether() {
        // Valid: Complete bulk operations implementation
        var standards = OasShiftLeft.from(BASE_PATH + "complete-bulk-operations.yaml");

        standards.checkBulkOperations().bulkOperationsSupported().validate();
        standards.checkBulkOperations().bulkRequestsHaveLimits().validate();
        standards.checkBulkOperations().bulkResponsesIncludeItemResults().validate();
        standards.checkBulkOperations().bulkOperationsSupportPartialSuccess().validate();
    }

    @Test
    void shouldProvideDetailedViolationInformation() {
        try {
            OasShiftLeft.from(BASE_PATH + "missing-bulk-support.yaml")
                    .checkBulkOperations()
                    .bulkOperationsSupported()
                    .validate();
        } catch (OasValidationException e) {
            var violations = e.getViolations();
            assertThat(violations).isNotEmpty();

            var violation = violations.get(0);
            assertThat(violation.ruleName()).isEqualTo("bulkOperationsSupported");
            assertThat(violation.ruleDescription())
                    .contains("APIs SHOULD provide bulk operation endpoints");
            assertThat(violation.location()).contains("paths");
            assertThat(violation.actualValue()).contains("missing bulk operation support");
            assertThat(violation.expectedValue())
                    .contains("POST accepting array for bulk create, or PATCH for bulk update");
            assertThat(violation.suggestion()).contains("Add bulk operation support");
        }
    }

    @Test
    void shouldAcceptPatchForBulkUpdate() {
        // Valid: Using PATCH for bulk update
        OasShiftLeft.from(BASE_PATH + "bulk-patch-update.yaml")
                .checkBulkOperations()
                .bulkOperationsSupported()
                .validate();
    }
}
