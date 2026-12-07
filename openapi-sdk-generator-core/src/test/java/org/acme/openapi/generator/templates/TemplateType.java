package org.acme.openapi.generator.templates;

/**
 * Enumeration of template types used in SDK generation. Each type corresponds to a specific
 * Mustache template file and output folder.
 */
public enum TemplateType {
    /** API client class template */
    API_CLIENT("api", "apiClient.mustache"),

    /** Model/POJO template */
    MODEL("model", "model.mustache"),

    /** Java record POJO template */
    POJO("model", "pojo.mustache"),

    /** Error record template */
    ERROR_RECORD("model", "errorRecord.mustache"),

    /** API test template */
    API_TEST("test", "api_test.mustache"),

    /** Model documentation template */
    MODEL_DOC("docs", "model_doc.mustache"),

    /** API documentation template */
    API_DOC("docs", "api_doc.mustache");

    private final String outputFolder;
    private final String templateFile;

    TemplateType(String outputFolder, String templateFile) {
        this.outputFolder = outputFolder;
        this.templateFile = templateFile;
    }

    /**
     * Get the output folder for this template type.
     *
     * @return the output folder path
     */
    public String getOutputFolder() {
        return outputFolder;
    }

    /**
     * Get the template file name for this template type.
     *
     * @return the template file name
     */
    public String getTemplateFile() {
        return templateFile;
    }

    /**
     * Get the full template path (resources/manifesto-java/{templateFile}).
     *
     * @return the full template path
     */
    public String getTemplatePath() {
        return "manifesto-java/" + templateFile;
    }
}
