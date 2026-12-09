package com.inditex.oas.shift.left.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for content negotiation and media type validation rules.
 *
 * <p>Validates that APIs follow content negotiation best practices: JSON support for all endpoints,
 * proper content type headers, and media type standards.
 *
 * @see com.inditex.oas.shift.left.rules.ContentNegotiationRules
 * @see com.inditex.oas.shift.left.checkers.ContentNegotiationChecker
 */
class ContentNegotiationRulesTest {

    // Rule: allEndpointsSupportJson

    @Test
    void allEndpointsSupportJson_withoutJson_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource(
                                                "/fixtures/content-negotiation-violations.yaml")
                                        .checkContentNegotiation()
                                        .allEndpointsSupportJson()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allEndpointsSupportJson");
    }

    @Test
    void allEndpointsSupportJson_withJson_shouldPass() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/content-negotiation-valid.yaml")
                                .checkContentNegotiation()
                                .allEndpointsSupportJson()
                                .validate());
    }

    @Test
    void allEndpointsSupportJson_shouldDetectXmlOnlyEndpoint() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource(
                                                "/fixtures/content-negotiation-violations.yaml")
                                        .checkContentNegotiation()
                                        .allEndpointsSupportJson()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("/v1/xml-only"));
    }

    @Test
    void allEndpointsSupportJson_shouldDetectTextOnlyEndpoint() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource(
                                                "/fixtures/content-negotiation-violations.yaml")
                                        .checkContentNegotiation()
                                        .allEndpointsSupportJson()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("/v1/text-only"));
    }

    @Test
    void allEndpointsSupportJson_shouldDetectMultipleNonJsonTypes() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource(
                                                "/fixtures/content-negotiation-violations.yaml")
                                        .checkContentNegotiation()
                                        .allEndpointsSupportJson()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("/v1/no-json"));
    }

    @Test
    void allEndpointsSupportJson_shouldAllowJsonWithAdditionalFormats() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/content-negotiation-valid.yaml")
                                .checkContentNegotiation()
                                .allEndpointsSupportJson()
                                .validate());
    }

    @Test
    void allEndpointsSupportJson_shouldAllow204NoContent() {
        // 204 No Content responses don't need content types
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/content-negotiation-valid.yaml")
                                .checkContentNegotiation()
                                .allEndpointsSupportJson()
                                .validate());
    }

    // Violation Details

    @Test
    void contentNegotiationRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource(
                                                "/fixtures/content-negotiation-violations.yaml")
                                        .checkContentNegotiation()
                                        .allEndpointsSupportJson()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(violation -> {
                    assertThat(violation.ruleName()).isNotBlank();
                    assertThat(violation.ruleDescription()).isNotBlank();
                    assertThat(violation.location()).startsWith("paths.");
                    assertThat(violation.suggestion()).isNotBlank();
                });
    }
}
