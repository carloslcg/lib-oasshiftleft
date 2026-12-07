package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("UriConventionDetector")
class UriConventionDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return unknown when spec is null")
    void shouldReturnUnknownWhenSpecIsNull() {
        UriConventions result = UriConventionDetector.detect(null);

        assertThat(result.dominantConvention()).isEqualTo(UriConventions.NamingConvention.UNKNOWN);
        assertThat(result.isConsistent()).isFalse();
        assertThat(result.isCompliant()).isFalse();
    }

    @Test
    @DisplayName("should return unknown when paths are null")
    void shouldReturnUnknownWhenPathsAreNull() {
        OpenAPI spec = new OpenAPI();

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention()).isEqualTo(UriConventions.NamingConvention.UNKNOWN);
    }

    @Test
    @DisplayName("should detect kebab-case convention")
    void shouldDetectKebabCase() {
        OpenAPI spec = createSpecWithPaths("/users", "/user-profiles", "/order-items");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.KEBAB_CASE);
        assertThat(result.isConsistent()).isTrue();
        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should detect camelCase convention")
    void shouldDetectCamelCase() {
        OpenAPI spec = createSpecWithPaths("/userProfiles", "/orderItems", "/paymentMethods");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.CAMEL_CASE);
        assertThat(result.isConsistent()).isTrue();
        assertThat(result.isCompliant()).isFalse();
    }

    @Test
    @DisplayName("should detect snake_case convention")
    void shouldDetectSnakeCase() {
        OpenAPI spec = createSpecWithPaths("/user_profiles", "/order_items", "/payment_methods");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.SNAKE_CASE);
        assertThat(result.isConsistent()).isTrue();
        assertThat(result.isCompliant()).isFalse();
    }

    @Test
    @DisplayName("should detect inconsistent conventions")
    void shouldDetectInconsistentConventions() {
        OpenAPI spec = createSpecWithPaths("/users", "/user-profiles", "/userProfiles");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.isConsistent()).isFalse();
    }

    @Test
    @DisplayName("should skip path parameters in analysis")
    void shouldSkipPathParameters() {
        OpenAPI spec = createSpecWithPaths("/users/{id}", "/user-profiles/{profileId}");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.KEBAB_CASE);
        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should treat single lowercase words as kebab-case")
    void shouldTreatSingleWordsAsKebabCase() {
        OpenAPI spec = createSpecWithPaths("/users", "/orders", "/products");

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.KEBAB_CASE);
        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should detect dominant convention with mixed usage")
    void shouldDetectDominantConventionWithMixed() {
        OpenAPI spec =
                createSpecWithPaths(
                        "/users",
                        "/user-profiles",
                        "/order-items",
                        "/payment-methods",
                        "/userSettings" // One outlier
                        );

        UriConventions result = UriConventionDetector.detect(spec);

        assertThat(result.dominantConvention())
                .isEqualTo(UriConventions.NamingConvention.KEBAB_CASE);
        assertThat(result.isConsistent()).isFalse(); // Mixed conventions
    }

    @Test
    @DisplayName("should use factory method unknown correctly")
    void shouldUseFactoryMethodUnknown() {
        UriConventions result = UriConventions.unknown();

        assertThat(result.dominantConvention()).isEqualTo(UriConventions.NamingConvention.UNKNOWN);
        assertThat(result.isConsistent()).isFalse();
        assertThat(result.isCompliant()).isFalse();
    }

    // Helper method

    private OpenAPI createSpecWithPaths(String... paths) {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        for (String path : paths) {
            spec.getPaths().addPathItem(path, new PathItem());
        }

        return spec;
    }
}
