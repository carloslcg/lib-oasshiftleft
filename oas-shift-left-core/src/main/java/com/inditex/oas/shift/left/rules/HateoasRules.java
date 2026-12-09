package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;

/** HATEOAS (Hypermedia) validation rules. */
public final class HateoasRules {

    private HateoasRules() {}

    /** Resources with relationships SHOULD include link relations for discoverability. */
    public static class IncludesLinkRelationsRule implements ValidationRule {

        @Override
        public String name() {
            return "includesLinkRelations";
        }

        @Override
        public String description() {
            return "Resources with relationships SHOULD include link relations for discoverability";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new ArrayList<Violation>();
            if (openApi.getPaths() == null) {
                return violations;
            }

            // Check response schemas for link properties (both inline and $ref schemas)
            openApi.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem == null) {
                            return;
                        }
                        pathItem.readOperations()
                                .forEach(operation -> {
                                    if (operation.getResponses() == null) return;

                                    operation
                                            .getResponses()
                                            .forEach((code, response) -> {
                                                if (!code.startsWith("2")) return;

                                                checkResponseForLinks(
                                                        openApi,
                                                        path,
                                                        operation.getOperationId(),
                                                        code,
                                                        response,
                                                        violations);
                                            });
                                });
                    });

            return violations;
        }

        private void checkResponseForLinks(
                OpenAPI openApi,
                String path,
                String operationId,
                String code,
                ApiResponse response,
                List<Violation> violations) {
            if (response == null || response.getContent() == null) return;

            var jsonContent = response.getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) return;

            var schema = jsonContent.getSchema();
            var resolvedSchema = resolveSchema(openApi, schema);
            if (resolvedSchema == null) return;

            // Check for object schemas with properties (either ObjectSchema instances or inline
            // schemas)
            var properties = resolvedSchema.getProperties();
            if (properties != null
                    && !properties.isEmpty()) { // Has properties, so it's an object schema
                if (!properties.containsKey("links") && !properties.containsKey("_links")) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    String.format(
                                            "paths.%s.%s.responses.%s",
                                            path,
                                            operationId != null ? operationId : "unknown",
                                            code),
                                    "Response schema missing hypermedia links",
                                    "Schema with 'links' or '_links' property",
                                    "Add a 'links' property to response schema with link relations (self, related, etc.)"));
                }
            }
        }
    }

    /** Link relations SHOULD follow RFC 8288 format and semantics. */
    public static class LinksFollowRFC8288Rule implements ValidationRule {

        @Override
        public String name() {
            return "linksFollowRFC8288";
        }

        @Override
        public String description() {
            return "Link relations SHOULD follow RFC 8288 format and semantics";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new ArrayList<Violation>();

            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return violations;
            }

            // Check schemas for link objects
            openApi.getComponents()
                    .getSchemas()
                    .forEach((schemaName, schema) -> {
                        if (schema == null || schema.getProperties() == null) {
                            return;
                        }
                        var properties = schema.getProperties();
                        var linksSchema = (Schema<?>) properties.get("links");
                        if (linksSchema == null) {
                            linksSchema = (Schema<?>) properties.get("_links");
                        }

                        if (linksSchema != null) {
                            checkLinkFormat(schemaName, linksSchema, openApi, violations);
                        }
                    });

            return violations;
        }

        private void checkLinkFormat(
                String schemaName,
                Schema<?> linksSchema,
                OpenAPI openApi,
                List<Violation> violations) {
            var resolvedLinksSchema = resolveSchema(openApi, linksSchema);
            if (resolvedLinksSchema == null) {
                return;
            }

            // Links should be object or array of objects
            if (resolvedLinksSchema.getProperties() != null) {
                resolvedLinksSchema
                        .getProperties()
                        .forEach((rel, linkSchema) ->
                                checkLinkObjectProperties(
                                        schemaName,
                                        rel,
                                        resolveSchema(openApi, linkSchema),
                                        violations));
            } else if (resolvedLinksSchema.getItems() != null) {
                checkLinkObjectProperties(
                        schemaName,
                        "item",
                        resolveSchema(openApi, resolvedLinksSchema.getItems()),
                        violations);
            }
        }

        private void checkLinkObjectProperties(
                String schemaName, String rel, Schema<?> linkObject, List<Violation> violations) {
            if (linkObject == null) {
                return;
            }
            var properties = linkObject.getProperties();

            if (properties == null
                    || (!properties.containsKey("rel") && !properties.containsKey("href"))) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("components.schemas.%s.links.%s", schemaName, rel),
                                "Link object missing required RFC 8288 properties",
                                "Link object with 'rel' and 'href' properties",
                                "Add 'rel' (relation type) and 'href' (URL) properties to link objects following RFC 8288"));
            }
        }
    }

    /** Collection responses SHOULD include pagination link relations. */
    public static class PaginationIncludesLinkRelationsRule implements ValidationRule {

        @Override
        public String name() {
            return "paginationIncludesLinkRelations";
        }

        @Override
        public String description() {
            return "Collection responses SHOULD include pagination link relations (next, prev, first, last)";
        }

        @Override
        public List<Violation> validate(OpenAPI openApi) {
            var violations = new ArrayList<Violation>();
            if (openApi.getPaths() == null) {
                return violations;
            }

            openApi.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem == null) {
                            return;
                        }
                        // Check collection endpoints (plural paths without path params)
                        if (!path.contains("{") && isCollectionPath(path)) {
                            var getOp = pathItem.getGet();
                            if (getOp != null && getOp.getResponses() != null) {
                                var successResponse = getOp.getResponses().get("200");
                                if (successResponse != null
                                        && successResponse.getContent() != null) {
                                    var jsonContent =
                                            successResponse.getContent().get("application/json");
                                    if (jsonContent != null && jsonContent.getSchema() != null) {
                                        checkForPaginationLinks(
                                                path, jsonContent.getSchema(), openApi, violations);
                                    }
                                }
                            }
                        }
                    });

            return violations;
        }

        private boolean isCollectionPath(String path) {
            var segments = path.split("/");
            if (segments.length == 0) return false;
            var lastSegment = segments[segments.length - 1];
            return lastSegment.length() > 1 && lastSegment.endsWith("s");
        }

        private void checkForPaginationLinks(
                String path, Schema<?> schema, OpenAPI openApi, List<Violation> violations) {
            var resolvedSchema = resolveSchema(openApi, schema);
            if (resolvedSchema == null || resolvedSchema.getProperties() == null) {
                return;
            }

            var properties = resolvedSchema.getProperties();
            if (!properties.containsKey("links") && !properties.containsKey("_links")) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                String.format("paths.%s.get.responses.200", path),
                                "Collection response missing pagination links",
                                "Links object with pagination relations (next, prev, first, last)",
                                "Add pagination links to collection responses for better discoverability"));
            }
        }
    }

    private static Schema<?> resolveSchema(OpenAPI openApi, Schema<?> schema) {
        if (schema == null) {
            return null;
        }
        var ref = schema.get$ref();
        var prefix = "#/components/schemas/";
        if (ref != null && ref.startsWith(prefix)) {
            var refName = ref.substring(prefix.length());
            if (openApi.getComponents() != null && openApi.getComponents().getSchemas() != null) {
                var resolved = openApi.getComponents().getSchemas().get(refName);
                return resolved != null ? resolved : schema;
            }
        }
        return schema;
    }
}
