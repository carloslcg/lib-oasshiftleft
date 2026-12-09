package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Validation rules for HTTP status code usage. */
public final class StatusCodeRules {

    private StatusCodeRules() {}

    /** Rule: Operations MUST define at least one 2xx success status code (Manifesto §3.1). */
    public static final class SuccessResponsesMustUse2xxRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (!has2xxResponse(operation)) {
                        var defined =
                                operation.getResponses() != null
                                        ? String.join(", ", operation.getResponses().keySet())
                                        : "none";
                        violations.add(
                                new Violation(
                                        name(),
                                        "Operations MUST define an appropriate 2xx success status"
                                                + " code",
                                        "paths." + path + "." + method + ".responses",
                                        "Defined responses: " + defined,
                                        "At least one 2xx status code (e.g., 200, 201, 202, 204)",
                                        "Add an appropriate 2xx response status code for this"
                                                + " operation"));
                    }
                }
            }

            return violations;
        }

        private boolean has2xxResponse(Operation operation) {
            if (operation.getResponses() == null || operation.getResponses().isEmpty()) {
                return false;
            }
            return operation.getResponses().keySet().stream()
                    .anyMatch(code -> code.startsWith("2") && code.length() == 3);
        }

        @Override
        public String name() {
            return "successResponsesMustUse2xx";
        }

        @Override
        public String description() {
            return "Validates that operations define at least one 2xx success status code";
        }
    }

    /** Rule: Rate limiting MUST use 429 Too Many Requests status code with Retry-After header. */
    public static final class RateLimitMustIncludeRetryAfterRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (isMissingRetryAfter(operation, "429")) {
                        violations.add(createViolation(path, method));
                    }
                }
            }

            return violations;
        }

        private Violation createViolation(String path, String method) {
            return new Violation(
                    name(),
                    "429 Too Many Requests responses MUST include Retry-After header",
                    "paths." + path + "." + method + ".responses.429",
                    "429 response missing Retry-After header",
                    "429 response with Retry-After header",
                    "Add Retry-After header to 429 response (seconds or HTTP-date)");
        }

        @Override
        public String name() {
            return "rateLimitMustIncludeRetryAfter";
        }

        @Override
        public String description() {
            return "Validates that 429 responses include Retry-After header for rate limiting";
        }
    }

    /** Rule: 503 Service Unavailable responses SHOULD include Retry-After header. */
    public static final class ServiceUnavailableMustIncludeRetryAfterRule
            implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (isMissingRetryAfter(operation, "503")) {
                        violations.add(createViolation(path, method));
                    }
                }
            }

            return violations;
        }

        private Violation createViolation(String path, String method) {
            return new Violation(
                    name(),
                    "503 Service Unavailable responses SHOULD include Retry-After header",
                    "paths." + path + "." + method + ".responses.503",
                    "503 response missing Retry-After header",
                    "503 response with Retry-After header",
                    "Add Retry-After header to 503 response for planned maintenance periods");
        }

        @Override
        public String name() {
            return "serviceUnavailableMustIncludeRetryAfter";
        }

        @Override
        public String description() {
            return "Validates that 503 responses include Retry-After header for maintenance";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Operations MUST use standard IANA HTTP status codes (Inditex
     * standard-http-status-codes).
     */
    public static final class OnlyStandardHttpStatusCodesRule implements ValidationRule {

        private static final Set<String> IANA_STATUS_CODES =
                Set.of(
                        "100", "101", "102", "103", "200", "201", "202", "203", "204", "205", "206",
                        "207", "208", "226", "300", "301", "302", "303", "304", "305", "307", "308",
                        "400", "401", "402", "403", "404", "405", "406", "407", "408", "409", "410",
                        "411", "412", "413", "414", "415", "416", "417", "418", "421", "422", "423",
                        "424", "425", "426", "428", "429", "431", "451", "500", "501", "502", "503",
                        "504", "505", "506", "507", "508", "510", "511", "default");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();
                    if (operation.getResponses() == null) {
                        continue;
                    }
                    for (var code : operation.getResponses().keySet()) {
                        if (!IANA_STATUS_CODES.contains(code)) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            "paths." + path + "." + method + ".responses." + code,
                                            code,
                                            "Standard IANA HTTP status code (e.g., 200, 201, 400, 404, 500)",
                                            "Replace non-standard status code '"
                                                    + code
                                                    + "' with a standard IANA HTTP status code"));
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "onlyStandardHttpStatusCodes";
        }

        @Override
        public String description() {
            return "Operations MUST use standard IANA HTTP status codes";
        }
    }

    /**
     * Rule: HTTP status codes MUST be appropriate for the HTTP verb (Inditex
     * well-understood-http-status-codes).
     */
    public static final class StatusCodesMatchHttpMethodRule implements ValidationRule {

        private static final Map<String, Set<String>> DISALLOWED_SUCCESS_CODES_BY_METHOD =
                Map.of(
                        "get", Set.of("201", "202", "204"),
                        "delete", Set.of("201"),
                        "put", Set.of("201"),
                        "patch", Set.of("201"));

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();
                    if (operation.getResponses() == null) {
                        continue;
                    }
                    var disallowed =
                            DISALLOWED_SUCCESS_CODES_BY_METHOD.getOrDefault(method, Set.of());
                    for (var code : operation.getResponses().keySet()) {
                        if (disallowed.contains(code)) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            "paths." + path + "." + method + ".responses." + code,
                                            method.toUpperCase() + " returning " + code,
                                            "Status code appropriate for " + method.toUpperCase(),
                                            "Do not use status code "
                                                    + code
                                                    + " on "
                                                    + method.toUpperCase()
                                                    + " operations"));
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "statusCodesMatchHttpMethod";
        }

        @Override
        public String description() {
            return "HTTP response status codes MUST match HTTP verb semantics";
        }
    }

    private static boolean isMissingRetryAfter(Operation operation, String statusCode) {
        if (operation.getResponses() == null || !operation.getResponses().containsKey(statusCode)) {
            return false;
        }
        var headers = operation.getResponses().get(statusCode).getHeaders();
        return headers == null
                || headers.keySet().stream().noneMatch("retry-after"::equalsIgnoreCase);
    }

    /**
     * Rule: Operations SHOULD declare mandatory error status codes based on context ({@code 400}
     * when parameters/body exist, {@code 401} and {@code 403} when secured, {@code 404} when path
     * parameters exist).
     */
    public static final class OperationsDefineMandatoryErrorResponsesRule
            implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            var hasGlobalSecurity =
                    spec.getSecurity() != null
                            && !spec.getSecurity().isEmpty()
                            && !spec.getSecurity().stream().allMatch(Map::isEmpty);

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();
                if (pathItem == null) {
                    continue;
                }
                var pathHasPathParam =
                        path.contains("{")
                                || (pathItem.getParameters() != null
                                        && pathItem.getParameters().stream()
                                                .anyMatch(p -> "path".equals(p.getIn())));
                var pathHasAnyParam =
                        pathHasPathParam
                                || (pathItem.getParameters() != null
                                        && !pathItem.getParameters().isEmpty());

                for (var opEntry : PathItems.operations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var op = opEntry.getValue();
                    var responses = op.getResponses();
                    if (responses == null) {
                        continue;
                    }
                    var location = "paths." + path + "." + method + ".responses";
                    var opHasParams =
                            pathHasAnyParam
                                    || (op.getParameters() != null
                                            && !op.getParameters().isEmpty());
                    var opHasBody = op.getRequestBody() != null;
                    if ((opHasParams || opHasBody) && !responses.containsKey("400")) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        location,
                                        "Missing 400 response",
                                        "400 Bad Request response",
                                        "Add 400 response for operation with parameters or requestBody"));
                    }

                    var opHasPathParam =
                            pathHasPathParam
                                    || (op.getParameters() != null
                                            && op.getParameters().stream()
                                                    .anyMatch(p -> "path".equals(p.getIn())));
                    if (opHasPathParam && !responses.containsKey("404")) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        location,
                                        "Missing 404 response",
                                        "404 Not Found response",
                                        "Add 404 response for operation with path parameters"));
                    }

                    var opSecured =
                            op.getSecurity() != null
                                    ? (!op.getSecurity().isEmpty()
                                            && !op.getSecurity().stream().allMatch(Map::isEmpty))
                                    : hasGlobalSecurity;
                    if (opSecured) {
                        if (!responses.containsKey("401")) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            location,
                                            "Missing 401 response",
                                            "401 Unauthorized response",
                                            "Add 401 response for secured operation"));
                        }
                        if (!responses.containsKey("403")) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            location,
                                            "Missing 403 response",
                                            "403 Forbidden response",
                                            "Add 403 response for secured operation"));
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "operationsDefineMandatoryErrorResponses";
        }

        @Override
        public String description() {
            return "Operations SHOULD define mandatory error responses (400, 401, 403, 404) matching their inputs and security";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
