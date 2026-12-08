package org.acme.openapi.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/** Tests for HATEOAS (Hypermedia) validation rules. */
class HateoasRulesTest {

    private static final String BASE_PATH = "src/test/resources/advanced/hateoas/";

    @Test
    void shouldPassWhenResponseIncludesLinkRelations() {
        // Valid: Response schema includes links property
        OpenApiStandards.from(BASE_PATH + "valid-with-links.yaml")
                .checkHateoas()
                .includesLinkRelations()
                .validate();
    }

    @Test
    void shouldFailWhenResponseMissingLinkRelations() {
        assertThatThrownBy(() ->
                        OpenApiStandards.from(BASE_PATH + "missing-links.yaml")
                                .checkHateoas()
                                .includesLinkRelations()
                                .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("includesLinkRelations")
                .hasMessageContaining("missing hypermedia links");
    }

    @Test
    void shouldPassWhenLinksFollowRFC8288Format() {
        // Valid: Link objects have 'rel' and 'href' properties
        OpenApiStandards.from(BASE_PATH + "valid-rfc8288-links.yaml")
                .checkHateoas()
                .linksFollowRFC8288()
                .validate();
    }

    @Test
    void shouldFailWhenLinksMissingRequiredProperties() {
        assertThatThrownBy(() ->
                        OpenApiStandards.from(BASE_PATH + "invalid-link-format.yaml")
                                .checkHateoas()
                                .linksFollowRFC8288()
                                .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("linksFollowRFC8288")
                .hasMessageContaining("missing required RFC 8288 properties");

        var arrayLinksSchema =
                new ObjectSchema()
                        .addProperty(
                                "_links",
                                new ArraySchema()
                                        .items(
                                                new Schema<>()
                                                        .$ref("#/components/schemas/BadLink")));
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("Order", arrayLinksSchema)
                                        .addSchemas("BadLink", new ObjectSchema()));
        assertThat(OpenApiStandards.from(spec).checkHateoas().linksFollowRFC8288().getViolations())
                .hasSize(1);
    }

    @Test
    void shouldPassWhenPaginationIncludesLinkRelations() {
        // Valid: Collection response includes pagination links
        OpenApiStandards.from(BASE_PATH + "valid-pagination-links.yaml")
                .checkHateoas()
                .paginationIncludesLinkRelations()
                .validate();
    }

    @Test
    void shouldFailWhenCollectionMissingPaginationLinks() {
        assertThatThrownBy(() ->
                        OpenApiStandards.from(BASE_PATH + "missing-pagination-links.yaml")
                                .checkHateoas()
                                .paginationIncludesLinkRelations()
                                .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("paginationIncludesLinkRelations")
                .hasMessageContaining("missing pagination links");
    }

    @Test
    void shouldPassWhenUsingHALFormat() {
        // Valid: Using HAL format with _links property
        OpenApiStandards.from(BASE_PATH + "valid-hal-format.yaml")
                .checkHateoas()
                .includesLinkRelations()
                .validate();
    }

    @Test
    void shouldPassAllHateoasRulesTogether() {
        // Valid: Complete HATEOAS implementation
        var standards = OpenApiStandards.from(BASE_PATH + "complete-hateoas.yaml");

        standards.checkHateoas().includesLinkRelations().validate();
        standards.checkHateoas().linksFollowRFC8288().validate();
        standards.checkHateoas().paginationIncludesLinkRelations().validate();
    }

    @Test
    void shouldProvideDetailedViolationInformation() {
        try {
            OpenApiStandards.from(BASE_PATH + "missing-links.yaml")
                    .checkHateoas()
                    .includesLinkRelations()
                    .validate();
        } catch (OpenApiValidationException e) {
            var violations = e.getViolations();
            assertThat(violations).isNotEmpty();

            var violation = violations.get(0);
            assertThat(violation.ruleName()).isEqualTo("includesLinkRelations");
            assertThat(violation.ruleDescription())
                    .contains("SHOULD include link relations for discoverability");
            assertThat(violation.location()).contains("paths");
            assertThat(violation.actualValue()).contains("missing hypermedia links");
            assertThat(violation.expectedValue()).contains("links");
            assertThat(violation.suggestion()).contains("Add a 'links' property");
        }
    }

    @Test
    void shouldAllowNonCollectionPathsWithoutPaginationLinks() {
        // Valid: Single resource endpoints don't need pagination links
        OpenApiStandards.from(BASE_PATH + "single-resource-no-pagination.yaml")
                .checkHateoas()
                .paginationIncludesLinkRelations()
                .validate();
    }
}
