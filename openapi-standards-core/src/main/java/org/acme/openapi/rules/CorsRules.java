package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** CORS (Cross-Origin Resource Sharing) security validation rules. */
public final class CorsRules {

    private CorsRules() {}

    /**
     * Rule: MUST NOT use wildcard origin with credentials support.
     *
     * <p>Using Access-Control-Allow-Origin: * with Access-Control-Allow-Credentials: true is a
     * security vulnerability. When credentials are supported, origins must be explicitly specified.
     */
    public static final class NoWildcardOriginWithCredentialsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem == null) {
                            return;
                        }
                        checkOperation(path, "get", pathItem.getGet(), violations);
                        checkOperation(path, "post", pathItem.getPost(), violations);
                        checkOperation(path, "put", pathItem.getPut(), violations);
                        checkOperation(path, "patch", pathItem.getPatch(), violations);
                        checkOperation(path, "delete", pathItem.getDelete(), violations);
                        // Check OPTIONS for preflight
                        checkOperation(path, "options", pathItem.getOptions(), violations);
                    });

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation == null || operation.getResponses() == null) {
                return;
            }

            operation
                    .getResponses()
                    .forEach((statusCode, response) -> {
                        checkCorsHeaders(path, method, statusCode, response, violations);
                    });
        }

        private void checkCorsHeaders(
                String path,
                String method,
                String statusCode,
                ApiResponse response,
                List<Violation> violations) {
            if (response == null) {
                return;
            }
            var headers = response.getHeaders();

            if (headers == null) {
                return;
            }

            // Check for problematic CORS configuration
            var allowOrigin = headers.get("Access-Control-Allow-Origin");
            var allowCredentials = headers.get("Access-Control-Allow-Credentials");

            if (allowOrigin != null && allowCredentials != null) {
                // Check if origin is wildcard and credentials are enabled
                var originValue = getHeaderExample(allowOrigin);
                var credentialsValue = getHeaderExample(allowCredentials);

                if ("*".equals(originValue) && "true".equalsIgnoreCase(credentialsValue)) {
                    violations.add(
                            new Violation(
                                    "noWildcardOriginWithCredentials",
                                    "MUST NOT use wildcard origin (*) with credentials support",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".responses."
                                            + statusCode
                                            + ".headers",
                                    null,
                                    "Access-Control-Allow-Origin: * with"
                                            + " Access-Control-Allow-Credentials: true",
                                    "Use explicit origin or disable credentials",
                                    "When Access-Control-Allow-Credentials is true, specify explicit"
                                            + " origins instead of wildcard (*)"));
                }
            }
        }

        private String getHeaderExample(Header header) {
            if (header.getExample() != null) {
                return header.getExample().toString();
            }
            if (header.getSchema() != null && header.getSchema().getExample() != null) {
                return header.getSchema().getExample().toString();
            }
            if (header.getSchema() != null && header.getSchema().getDefault() != null) {
                return header.getSchema().getDefault().toString();
            }
            return null;
        }

        @Override
        public String name() {
            return "noWildcardOriginWithCredentials";
        }
    }
}
