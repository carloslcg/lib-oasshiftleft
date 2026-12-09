package com.inditex.oas.shift.left.standards.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import io.swagger.v3.oas.models.OpenAPI;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@code docs/RULES.md} and {@code docs/GUIDE.md} stay synchronized with all 90
 * implemented validation rules, live {@code ApiConvention} profile sizes, and modern OpenAPI / RFC
 * / Inditex conventions.
 */
class ManifestoDocumentComplianceTest {

    private static final Pattern RULE_ROW_PATTERN =
            Pattern.compile(
                    "^\\|\\s*`([A-Z]+-\\d+)`\\s*\\|[^|]+\\|[^|]+\\|[^|]+\\|[^|]+\\|([^|]+)\\|");

    private static final List<String> ALL_RULE_METHODS =
            List.of(
                    // Structural (29)
                    "collectionsMustUsePluralNouns",
                    "pathSegmentsMustUseKebabCase",
                    "pathParametersUseCamelCase",
                    "maximumDepth",
                    "pathsMustIncludeVersion",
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
                    "collectionResponsesWrapDataArray",
                    "booleanPropertiesUseIsPrefix",
                    "datePropertiesUseDateSuffix",
                    "enumValuesUseUpperCase",
                    "discriminatorsDefineMapping",
                    "queryParametersAreOptionalWithDefaults",
                    // Operational (27)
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
                    "operationsDefineMandatoryErrorResponses",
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
                    // Documentation (10)
                    "infoObjectComplete",
                    "allOperationsHaveDescriptions",
                    "allOperationsHaveOperationId",
                    "allOperationsIncludeExamples",
                    "allSchemaPropertiesHaveDescriptions",
                    "allParametersIncludeExamples",
                    "allSchemaPropertiesIncludeExamples",
                    "allFilterParametersDocumented",
                    "operationIdsFollowCanonicalNaming",
                    "tagsAreDeclaredAndPascalCase",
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
        var dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            var candidate = dir.resolve(relativePath);
            if (Files.exists(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        return Path.of(relativePath);
    }

    @Test
    void rulesCatalog_shouldDocumentAll90ImplementedRulesAndMatchLiveProfileCounts()
            throws IOException {
        var rulesDoc = Files.readString(resolveRepoFile("docs/RULES.md"));

        assertThat(ALL_RULE_METHODS).hasSize(90);

        for (var ruleMethod : ALL_RULE_METHODS) {
            assertThat(rulesDoc)
                    .as("docs/RULES.md should document rule method: %s", ruleMethod)
                    .contains(ruleMethod);
        }

        for (var prefix : List.of("STR-001", "OPS-001", "SEC-001", "DOC-001", "ADV-001")) {
            assertThat(rulesDoc).contains(prefix);
        }

        var totalRows = 0;
        var inditexRows = 0;
        var manifestoRows = 0;
        for (var line : rulesDoc.lines().toList()) {
            var matcher = RULE_ROW_PATTERN.matcher(line);
            if (matcher.find()) {
                totalRows++;
                var profiles = matcher.group(2);
                if (profiles.contains("`INDITEX`")) {
                    inditexRows++;
                }
                if (profiles.contains("`MANIFESTO`")) {
                    manifestoRows++;
                }
            }
        }

        var liveInditexCount =
                OasShiftLeft.from(new OpenAPI()).useInditexConvention().score().totalRules();
        var liveManifestoCount =
                OasShiftLeft.from(new OpenAPI()).useManifestoConvention().score().totalRules();

        assertThat(totalRows).isEqualTo(90);
        assertThat(inditexRows).isEqualTo(liveInditexCount);
        assertThat(manifestoRows).isEqualTo(liveManifestoCount);
    }

    @Test
    void rulesAndGuide_shouldUseModernRfcsOpenApi31AndActualApiNames() throws IOException {
        var rulesDoc = Files.readString(resolveRepoFile("docs/RULES.md"));
        var guideDoc = Files.readString(resolveRepoFile("docs/GUIDE.md"));

        assertThat(rulesDoc)
                .contains("RFC 9110")
                .contains("RFC 9457")
                .contains("RFC 8594")
                .contains("RFC 8288")
                .contains("ApiConvention.INDITEX")
                .contains("useInditexConvention()")
                .contains("ValidationScore")
                .contains("@ValidateOas")
                .doesNotContain("nullable: true")
                .doesNotContain("ResourceNamingRule.")
                .doesNotContain("HttpMethodRule.")
                .doesNotContain("StatusCodeRule.")
                .doesNotContain("ErrorFormatRule.")
                .doesNotContain(".checkSchemas()")
                .doesNotContain(".exceptPath(");

        assertThat(guideDoc)
                .contains("validateMustOnly()")
                .contains("ViolationFormatter.formatJson")
                .contains("@ValidateOas");
    }
}
