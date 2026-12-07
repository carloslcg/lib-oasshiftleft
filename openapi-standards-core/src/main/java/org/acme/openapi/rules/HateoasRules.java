package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** HATEOAS (Hypermedia) validation rules. */
public final class HateoasRules {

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

            // Check response schemas for link properties (both inline and $ref schemas)
            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                pathItem.readOperations()
                                        .forEach(
                                                operation -> {
                                                    if (operation.getResponses() == null) return;

                                                    operation
                                                            .getResponses()
                                                            .forEach(
                                                                    (code, response) -> {
                                                                        if (!code.startsWith("2"))
                                                                            return;

                                                                        checkResponseForLinks(
                                                                                openApi,
                                                                                path,
                                                                                operation
                                                                                        .getOperationId(),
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
            if (response.getContent() == null) return;

            var jsonContent = response.getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) return;

            var schema = jsonContent.getSchema();
            var resolvedSchema = resolveSchema(openApi, schema);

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

        private Schema<?> resolveSchema(OpenAPI openApi, Schema<?> schema) {
            if (schema.get$ref() != null) {
                var refName = schema.get$ref().substring("#/components/schemas/".length());
                if (openApi.getComponents() != null
                        && openApi.getComponents().getSchemas() != null) {
                    return openApi.getComponents().getSchemas().get(refName);
                }
            }
            return schema;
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
                    .forEach(
                            (schemaName, schema) -> {
                                if (schema instanceof ObjectSchema objectSchema) {
                                    var properties = objectSchema.getProperties();
                                    if (properties == null) return;

                                    // Check for links or _links property
                                    var linksSchema = properties.get("links");
                                    if (linksSchema == null) {
                                        linksSchema = properties.get("_links");
                                    }

                                    if (linksSchema != null) {
                                        checkLinkFormat(
                                                schemaName, linksSchema, openApi, violations);
                                    }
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

            // Links should be object or array of objects
            if (resolvedLinksSchema instanceof ObjectSchema linksObject) {
                var linkProperties = linksObject.getProperties();
                if (linkProperties != null) {
                    linkProperties.forEach(
                            (rel, linkSchema) -> {
                                var resolvedLink = resolveSchema(openApi, linkSchema);
                                if (resolvedLink instanceof ObjectSchema linkObject) {
                                    checkLinkObjectProperties(
                                            schemaName, rel, linkObject, violations);
                                }
                            });
                }
            } else if (resolvedLinksSchema instanceof ArraySchema arraySchema) {
                var itemSchema = arraySchema.getItems();
                if (itemSchema != null) {
                    var resolvedItem = resolveSchema(openApi, itemSchema);
                    if (resolvedItem instanceof ObjectSchema linkObject) {
                        checkLinkObjectProperties(schemaName, "item", linkObject, violations);
                    }
                }
            }
        }

        private void checkLinkObjectProperties(
                String schemaName,
                String rel,
                ObjectSchema linkObject,
                List<Violation> violations) {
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

        private Schema<?> resolveSchema(OpenAPI openApi, Schema<?> schema) {
            if (schema.get$ref() != null) {
                var refName = schema.get$ref().substring("#/components/schemas/".length());
                if (openApi.getComponents() != null
                        && openApi.getComponents().getSchemas() != null) {
                    return openApi.getComponents().getSchemas().get(refName);
                }
            }
            return schema;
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

            openApi.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                // Check collection endpoints (plural paths without path params)
                                if (!path.contains("{") && isCollectionPath(path)) {
                                    var getOp = pathItem.getGet();
                                    if (getOp != null && getOp.getResponses() != null) {
                                        var successResponse = getOp.getResponses().get("200");
                                        if (successResponse != null
                                                && successResponse.getContent() != null) {
                                            var jsonContent =
                                                    successResponse
                                                            .getContent()
                                                            .get("application/json");
                                            if (jsonContent != null
                                                    && jsonContent.getSchema() != null) {
                                                checkForPaginationLinks(
                                                        path,
                                                        jsonContent.getSchema(),
                                                        openApi,
                                                        violations);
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

            if (resolvedSchema instanceof ObjectSchema objectSchema) {
                var properties = objectSchema.getProperties();
                if (properties != null) {
                    var linksSchema = properties.get("links");
                    if (linksSchema == null) {
                        linksSchema = properties.get("_links");
                    }

                    if (linksSchema == null) {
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
        }

        private Schema<?> resolveSchema(OpenAPI openApi, Schema<?> schema) {
            if (schema.get$ref() != null) {
                var refName = schema.get$ref().substring("#/components/schemas/".length());
                if (openApi.getComponents() != null
                        && openApi.getComponents().getSchemas() != null) {
                    return openApi.getComponents().getSchemas().get(refName);
                }
            }
            return schema;
        }
    }
}
