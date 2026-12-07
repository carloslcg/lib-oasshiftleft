package org.acme.openapi.standards.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@code OPENAPI-STANDARDS-MANIFESTO.md} and {@code docs/RULES.md} stay synchronized
 * with all 81 implemented validation rules and modern OpenAPI 3.1 / RFC / Inditex conventions.
 */
class ManifestoDocumentComplianceTest {

    private static final List<String> ALL_RULE_METHODS =
            List.of(
                    // Structural (23)
                    "collectionsMustUsePluralNouns",
                    "pathSegmentsMustUseKebabCase",
                    "pathParametersUseCamelCase",
                    "maximumDepth",
                    "checkVersioning",
                    "infoVersionUsesSemVer",
                    "detectBreakingChanges",
                    "noInlineSchemas",
                    "allSchemasNamed",
                    "schemaPropertiesUseCamelCase",
                    "schemasAvoidDtoSuffix",
                    "stringsHaveMaxLength",
                    "numbersHaveMinMax",
                    "arraysHaveMaxItems",
                    "noEmptySchemas",
                    "allParametersHaveSchema",
                    "responsesHaveSchema",
                    "objectsDefineAdditionalProperties",
                    "queryParametersFollowNamingConvention",
                    "queryParametersUseCamelCase",
                    "queryParametersHaveSchema",
                    "filteringParametersAreTyped",
                    "reservedParameterNamesFollowConvention",
                    // Operational (26)
                    "getMustBeSafeAndIdempotent",
                    "getCannotHaveRequestBody",
                    "postCreationReturns201WithLocation",
                    "putMustReplaceEntireResource",
                    "patchMustBePartialUpdate",
                    "deleteMustBeIdempotent",
                    "successResponsesMustUse2xx",
                    "onlyStandardHttpStatusCodes",
                    "statusCodesMatchHttpMethod",
                    "rateLimitMustIncludeRetryAfter",
                    "serviceUnavailableMustIncludeRetryAfter",
                    "allErrorResponsesUseStandardSchema",
                    "validationErrorsIncludeFieldDetails",
                    "allEndpointsSupportJson",
                    "collectionsSupportPagination",
                    "limitHasMaximumValue",
                    "cursorPaginationIncludesNextCursor",
                    "offsetPaginationIncludesTotal",
                    "usesSortParameter",
                    "getOperationsSpecifyCacheability",
                    "mutableOperationsPreventCaching",
                    "conditionalRequestSupport",
                    "optimisticLockingSupport",
                    "deprecatedOperationsMustHaveSunsetHeader",
                    "deprecationHeaderIncluded",
                    "deprecatedOperationsShouldProvideAlternative",
                    // Security & Rate Limiting (12)
                    "allEndpointsRequireAuthByDefault",
                    "noEmptyGlobalSecurity",
                    "productionServersMustUseHttps",
                    "noBasicAuthOverHttp",
                    "noSensitiveDataInUrls",
                    "noInsecureOAuth2Flows",
                    "noLegacyAuthSchemes",
                    "onlyIanaAuthSchemes",
                    "oauth2ScopesAreDeclared",
                    "includesRateLimitHeaders",
                    "uses429OnExceeded",
                    "noWildcardOriginWithCredentials",
                    // Documentation (8)
                    "infoObjectComplete",
                    "allOperationsHaveDescriptions",
                    "allOperationsHaveOperationId",
                    "allOperationsIncludeExamples",
                    "allSchemaPropertiesHaveDescriptions",
                    "allParametersIncludeExamples",
                    "allSchemaPropertiesIncludeExamples",
                    "allFilterParametersDocumented",
                    // Advanced REST (12)
                    "webhookSecurityValidation",
                    "callbackSchemaValidation",
                    "includesLinkRelations",
                    "linksFollowRFC8288",
                    "paginationIncludesLinkRelations",
                    "mutationOperationsIncludeIdempotencyKey",
                    "idempotentOperationsDocumented",
                    "postCreationSupportsIdempotency",
                    "bulkOperationsSupported",
                    "bulkRequestsHaveLimits",
                    "bulkResponsesIncludeItemResults",
                    "bulkOperationsSupportPartialSuccess");

    private static Path resolveRepoFile(String relativePath) {
        var cwd = Path.of("").toAbsolutePath();
        var candidate = cwd.resolve(relativePath);
        if (Files.exists(candidate)) {
            return candidate;
        }
        return cwd.getParent().resolve(relativePath);
    }

    @Test
    void manifestoAndRulesCatalog_shouldDocumentAll81ImplementedRulesWithRuleIds()
            throws IOException {
        var manifesto = Files.readString(resolveRepoFile("OPENAPI-STANDARDS-MANIFESTO.md"));
        var rulesDoc = Files.readString(resolveRepoFile("docs/RULES.md"));

        assertThat(ALL_RULE_METHODS).hasSize(81);

        for (var ruleMethod : ALL_RULE_METHODS) {
            assertThat(manifesto)
                    .as("Manifesto should document rule method: %s", ruleMethod)
                    .contains(ruleMethod);
            assertThat(rulesDoc)
                    .as("docs/RULES.md should document rule method: %s", ruleMethod)
                    .contains(ruleMethod);
        }

        // Verify stable Rule ID prefixes are present in both documents
        for (var prefix : List.of("STR-001", "OPS-001", "SEC-001", "DOC-001", "ADV-001")) {
            assertThat(manifesto).contains(prefix);
            assertThat(rulesDoc).contains(prefix);
        }
    }

    @Test
    void manifesto_shouldUseModernRfcsOpenApi31AndActualApiNames() throws IOException {
        var manifesto = Files.readString(resolveRepoFile("OPENAPI-STANDARDS-MANIFESTO.md"));

        // Modernized RFCs
        assertThat(manifesto)
                .contains("RFC 9110")
                .contains("RFC 9457")
                .contains("RFC 8594")
                .contains("RFC 8288")
                .doesNotContain("nullable: true");

        // Actual API names instead of fictional legacy classes/methods
        assertThat(manifesto)
                .contains("validateMustOnly()")
                .contains("ViolationFormatter.formatJson")
                .contains("ApiConvention.INDITEX")
                .contains("useInditexConvention()")
                .contains("ValidationScore")
                .contains("@OpenApiSpec")
                .contains("@ValidateStandards")
                .doesNotContain("ResourceNamingRule.")
                .doesNotContain("HttpMethodRule.")
                .doesNotContain("StatusCodeRule.")
                .doesNotContain("ErrorFormatRule.")
                .doesNotContain(".checkSchemas()")
                .doesNotContain(".exceptPath(");
    }
}
