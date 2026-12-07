package org.acme.openapi.generator;

import org.acme.openapi.generator.analyzer.ManifestoAnalyzer;
import org.acme.openapi.generator.analyzer.ManifestoPatterns;
import org.openapitools.codegen.CodegenModel;
import org.openapitools.codegen.SupportingFile;
import org.openapitools.codegen.languages.AbstractJavaCodegen;
import org.openapitools.codegen.model.ModelsMap;

/**
 * Manifesto-aware Java SDK generator.
 *
 * <p>Extends OpenAPI Generator's {@link AbstractJavaCodegen} to add manifesto compliance features.
 */
public class ManifestoJavaGenerator extends AbstractJavaCodegen {

    private ManifestoPatterns manifestoPatterns;

    public ManifestoJavaGenerator() {
        super();
        initializeGeneratorMetadata();
        configureJava25Settings();
        configureTemplates();
        additionalProperties.put("hasAsync", true);
    }

    private void initializeGeneratorMetadata() {
        outputFolder = "generated-code/manifesto-java";
        modelTemplateFiles.put("model.mustache", ".java");
        apiTemplateFiles.put("api.mustache", ".java");
    }

    private void configureJava25Settings() {
        sourceFolder = "src/main/java";
        testFolder = "src/test/java";
    }

    private void configureTemplates() {
        embeddedTemplateDir = templateDir = "manifesto-java";
    }

    @Override
    public String getName() {
        return "manifesto-java";
    }

    @Override
    public String getHelp() {
        return "Generates a Java SDK with manifesto-compliant features (error handling, rate "
                + "limiting, ETags, pagination)";
    }

    @Override
    public void processOpts() {
        super.processOpts();
        analyzeManifestoPatterns();
        registerSupportingFiles();
    }

    private void analyzeManifestoPatterns() {
        manifestoPatterns = ManifestoAnalyzer.analyze(openAPI);

        additionalProperties.put("manifestoPatterns", manifestoPatterns);
        additionalProperties.put(
                "hasErrorSchema", manifestoPatterns.errorSchema().isManifestoCompliant());
        additionalProperties.put(
                "hasPagination", manifestoPatterns.paginationPattern().hasSupport());
        additionalProperties.put(
                "hasVersioning", manifestoPatterns.versioningPattern().hasVersioning());
        additionalProperties.put(
                "hasAuthentication", manifestoPatterns.authenticationPattern().hasAuthentication());
        additionalProperties.put(
                "hasRateLimiting", manifestoPatterns.rateLimitPattern().hasSupport());
        additionalProperties.put("hasETagSupport", manifestoPatterns.etagPattern().hasSupport());
        additionalProperties.put(
                "uriConventionsConsistent", manifestoPatterns.uriConventions().isConsistent());
        additionalProperties.put(
                "resourceNamingCompliant",
                manifestoPatterns.resourceNamingPatterns().isCompliant());
        additionalProperties.put(
                "documentationQualityMeetsThreshold",
                manifestoPatterns.documentationQuality().meetsThreshold());
        additionalProperties.put("isManifestoCompliant", manifestoPatterns.isManifestoCompliant());
    }

    private void registerSupportingFiles() {
        String packagePath = (sourceFolder + '/' + invokerPackage).replace(".", "/");

        supportingFiles.add(
                new SupportingFile("ApiClient.mustache", packagePath, "ApiClient.java"));
        supportingFiles.add(
                new SupportingFile("Configuration.mustache", packagePath, "Configuration.java"));
        supportingFiles.add(new SupportingFile("Pair.mustache", packagePath, "Pair.java"));
        supportingFiles.add(
                new SupportingFile("StringUtil.mustache", packagePath, "StringUtil.java"));
        supportingFiles.add(
                new SupportingFile(
                        "RFC3339DateFormat.mustache", packagePath, "RFC3339DateFormat.java"));
        supportingFiles.add(
                new SupportingFile(
                        "ServerConfiguration.mustache", packagePath, "ServerConfiguration.java"));
        supportingFiles.add(
                new SupportingFile("ServerVariable.mustache", packagePath, "ServerVariable.java"));
        supportingFiles.add(
                new SupportingFile(
                        "JavaTimeFormatter.mustache", packagePath, "JavaTimeFormatter.java"));

        String authPath = packagePath + "/auth";
        supportingFiles.add(
                new SupportingFile(
                        "auth/Authentication.mustache", authPath, "Authentication.java"));
        supportingFiles.add(
                new SupportingFile("auth/ApiKeyAuth.mustache", authPath, "ApiKeyAuth.java"));

        supportingFiles.add(
                new SupportingFile("apiException.mustache", packagePath, "ApiException.java"));
    }

    @Override
    public ModelsMap postProcessModels(ModelsMap modelsContext) {
        ModelsMap processedModelsContext = super.postProcessModels(modelsContext);

        if (manifestoPatterns != null && manifestoPatterns.errorSchema().isManifestoCompliant()) {
            markErrorSchemaModels(processedModelsContext);
        }

        return processedModelsContext;
    }

    private void markErrorSchemaModels(ModelsMap modelsContext) {
        manifestoPatterns
                .errorSchema()
                .errorSchemaName()
                .ifPresent(
                        errorSchemaName -> {
                            var models = modelsContext.getModels();
                            if (models == null) {
                                return;
                            }

                            for (var modelMap : models) {
                                CodegenModel model = modelMap.getModel();
                                if (model != null
                                        && errorSchemaName.equalsIgnoreCase(model.classname)) {
                                    model.vendorExtensions.put("x-is-error-schema", true);
                                    modelMap.put("isErrorSchema", true);
                                }
                            }
                        });
    }
}
