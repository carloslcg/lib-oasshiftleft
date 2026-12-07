package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** HTTP caching standards validation rules for REST APIs. */
public final class CachingRules {

    private CachingRules() {}

    /**
     * Rule: GET operations SHOULD specify cacheability with Cache-Control headers.
     *
     * <p>GET operations should explicitly declare cache behavior to optimize performance and
     * prevent unexpected caching.
     */
    public static final class GetOperationsSpecifyCacheabilityRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getGet() != null) {
                                    checkCacheControl(path, "get", pathItem.getGet(), violations);
                                }
                            });

            return violations;
        }

        private void checkCacheControl(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getResponses() == null) {
                return;
            }

            var response200 = operation.getResponses().get("200");
            if (response200 == null) {
                return;
            }

            if (!hasCacheControlHeader(response200)) {
                violations.add(
                        new Violation(
                                "getOperationsSpecifyCacheability",
                                "GET operations SHOULD specify cacheability with Cache-Control"
                                        + " headers",
                                "paths." + path + "." + method + ".responses.200",
                                null,
                                "No Cache-Control header defined",
                                "Add Cache-Control header",
                                "Add Cache-Control header with appropriate directives (public,"
                                        + " private, max-age, no-cache)"));
            }
        }

        private boolean hasCacheControlHeader(ApiResponse response) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase("cache-control"));
        }

        @Override
        public String name() {
            return "getOperationsSpecifyCacheability";
        }
    }

    /**
     * Rule: Mutation operations MUST prevent caching with Cache-Control: no-cache.
     *
     * <p>POST, PUT, PATCH, and DELETE operations must include Cache-Control headers to prevent
     * clients from caching mutation responses.
     */
    public static final class MutableOperationsPreventCachingRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPost() != null) {
                                    checkNoCaching(path, "post", pathItem.getPost(), violations);
                                }
                                if (pathItem.getPut() != null) {
                                    checkNoCaching(path, "put", pathItem.getPut(), violations);
                                }
                                if (pathItem.getPatch() != null) {
                                    checkNoCaching(path, "patch", pathItem.getPatch(), violations);
                                }
                                if (pathItem.getDelete() != null) {
                                    checkNoCaching(
                                            path, "delete", pathItem.getDelete(), violations);
                                }
                            });

            return violations;
        }

        private void checkNoCaching(
                String path, String method, Operation operation, List<Violation> violations) {
            var successResponse = getSuccessResponse(operation);
            if (successResponse == null) {
                return;
            }

            if (!hasCacheControlHeader(successResponse)) {
                violations.add(
                        new Violation(
                                "mutableOperationsPreventCaching",
                                "Mutation operations MUST prevent caching",
                                "paths."
                                        + path
                                        + "."
                                        + method
                                        + ".responses."
                                        + getSuccessCode(operation),
                                null,
                                "No Cache-Control header",
                                "Cache-Control: no-cache",
                                "Add Cache-Control: no-cache or no-store header to prevent"
                                        + " caching"));
            }
        }

        private ApiResponse getSuccessResponse(Operation operation) {
            if (operation.getResponses() == null) {
                return null;
            }
            // Check common success codes
            for (var code : List.of("200", "201", "204")) {
                var response = operation.getResponses().get(code);
                if (response != null) {
                    return response;
                }
            }
            return null;
        }

        private String getSuccessCode(Operation operation) {
            if (operation.getResponses() == null) {
                return "2xx";
            }
            for (var code : List.of("200", "201", "204")) {
                if (operation.getResponses().containsKey(code)) {
                    return code;
                }
            }
            return "2xx";
        }

        private boolean hasCacheControlHeader(ApiResponse response) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase("cache-control"));
        }

        @Override
        public String name() {
            return "mutableOperationsPreventCaching";
        }
    }

    /**
     * Rule: GET operations SHOULD support conditional requests with ETag or Last-Modified.
     *
     * <p>Supporting ETags or Last-Modified headers enables efficient cache validation and reduces
     * bandwidth usage.
     */
    public static final class ConditionalRequestSupportRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getGet() != null) {
                                    checkConditionalSupport(path, pathItem.getGet(), violations);
                                }
                            });

            return violations;
        }

        private void checkConditionalSupport(
                String path, Operation operation, List<Violation> violations) {
            if (operation.getResponses() == null) {
                return;
            }

            var response200 = operation.getResponses().get("200");
            if (response200 == null) {
                return;
            }

            var hasETag = hasHeader(response200, "etag");
            var hasLastModified = hasHeader(response200, "last-modified");
            var has304Response = operation.getResponses().containsKey("304");

            if (!hasETag && !hasLastModified) {
                violations.add(
                        new Violation(
                                "conditionalRequestSupport",
                                "GET operations SHOULD support conditional requests",
                                "paths." + path + ".get.responses.200",
                                null,
                                "No ETag or Last-Modified header",
                                "Add ETag or Last-Modified header",
                                "Add ETag or Last-Modified header to enable conditional requests"
                                        + " and 304 responses"));
            } else if ((hasETag || hasLastModified) && !has304Response) {
                violations.add(
                        new Violation(
                                "conditionalRequestSupport",
                                "Operations with ETag/Last-Modified SHOULD document 304"
                                        + " responses",
                                "paths." + path + ".get.responses",
                                null,
                                "Missing 304 Not Modified response",
                                "Add 304 response",
                                "Document 304 Not Modified response for conditional requests"));
            }
        }

        private boolean hasHeader(ApiResponse response, String headerName) {
            if (response.getHeaders() == null) {
                return false;
            }
            return response.getHeaders().keySet().stream()
                    .anyMatch(h -> h.equalsIgnoreCase(headerName));
        }

        @Override
        public String name() {
            return "conditionalRequestSupport";
        }
    }

    /**
     * Rule: PUT/PATCH operations SHOULD support optimistic locking with If-Match.
     *
     * <p>Supporting If-Match headers prevents lost updates in concurrent modification scenarios.
     */
    public static final class OptimisticLockingSupportRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getPut() != null) {
                                    checkOptimisticLocking(
                                            path, "put", pathItem.getPut(), violations);
                                }
                                if (pathItem.getPatch() != null) {
                                    checkOptimisticLocking(
                                            path, "patch", pathItem.getPatch(), violations);
                                }
                            });

            return violations;
        }

        private void checkOptimisticLocking(
                String path, String method, Operation operation, List<Violation> violations) {
            var hasIfMatchParam = hasIfMatchParameter(operation);
            var has412Response =
                    operation.getResponses() != null && operation.getResponses().containsKey("412");

            if (!hasIfMatchParam && !has412Response) {
                violations.add(
                        new Violation(
                                "optimisticLockingSupport",
                                "PUT/PATCH operations SHOULD support optimistic locking",
                                "paths." + path + "." + method,
                                null,
                                "No If-Match parameter or 412 response",
                                "Add If-Match header parameter",
                                "Add If-Match header parameter and 412 Precondition Failed"
                                        + " response"));
            } else if (hasIfMatchParam && !has412Response) {
                violations.add(
                        new Violation(
                                "optimisticLockingSupport",
                                "Operations with If-Match SHOULD document 412 responses",
                                "paths." + path + "." + method + ".responses",
                                null,
                                "Missing 412 Precondition Failed response",
                                "Add 412 response",
                                "Document 412 Precondition Failed response for failed"
                                        + " preconditions"));
            }
        }

        private boolean hasIfMatchParameter(Operation operation) {
            if (operation.getParameters() == null) {
                return false;
            }
            return operation.getParameters().stream()
                    .anyMatch(
                            p ->
                                    p.getName() != null
                                            && p.getName().equalsIgnoreCase("if-match")
                                            && "header".equals(p.getIn()));
        }

        @Override
        public String name() {
            return "optimisticLockingSupport";
        }
    }
}
