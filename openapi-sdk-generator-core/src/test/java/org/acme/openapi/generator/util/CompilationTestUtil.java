package org.acme.openapi.generator.util;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Utility for compiling generated Java source code in tests.
 *
 * <p>Uses the Java Compiler API ({@link javax.tools.JavaCompiler}) to compile generated SDK code
 * and verify it's syntactically correct and has no type errors.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * Path generatedSourceDir = Paths.get("target/generated-sources");
 * CompilationResult result = CompilationTestUtil.compile(generatedSourceDir);
 *
 * assertThat(result.success())
 *     .as("Generated code should compile without errors")
 *     .isTrue();
 *
 * if (!result.success()) {
 *     System.err.println("Compilation errors:");
 *     result.diagnostics().forEach(System.err::println);
 * }
 * }</pre>
 *
 * @see javax.tools.JavaCompiler
 * @see CompilationResult
 */
public class CompilationTestUtil {

    /**
     * Compiles all Java source files in the given directory and its subdirectories.
     *
     * <p>This method:
     *
     * <ol>
     *   <li>Recursively finds all .java files in the source directory
     *   <li>Compiles them using the Java Compiler API
     *   <li>Returns compilation result with success status and diagnostics
     * </ol>
     *
     * @param sourceDirectory directory containing Java source files to compile
     * @return compilation result with success status and diagnostic messages
     * @throws IOException if reading source files fails
     * @throws IllegalStateException if Java compiler is not available
     */
    public static CompilationResult compile(Path sourceDirectory) throws IOException {
        // Get Java compiler from current JDK
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException(
                    "Java compiler not available. Make sure you're running with a JDK, not"
                            + " JRE.");
        }

        // Collect compilation diagnostics (errors, warnings)
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();

        // Get standard file manager
        try (StandardJavaFileManager fileManager =
                compiler.getStandardFileManager(diagnostics, null, null)) {

            // Find all Java source files recursively
            List<Path> javaFiles = findJavaFiles(sourceDirectory);

            if (javaFiles.isEmpty()) {
                return new CompilationResult(
                        false,
                        List.of("No Java source files found in: " + sourceDirectory),
                        List.of());
            }

            // Convert paths to file objects
            Iterable<? extends JavaFileObject> compilationUnits =
                    fileManager.getJavaFileObjectsFromPaths(javaFiles);

            // Configure compiler options
            List<String> options =
                    Arrays.asList(
                            "-classpath",
                            buildClasspath(),
                            "--enable-preview", // Java 25 preview features (sealed
                            // interfaces)
                            "--release",
                            "25" // Target Java 25
                            );

            // Create compilation task
            StringWriter output = new StringWriter();
            JavaCompiler.CompilationTask task =
                    compiler.getTask(
                            output, fileManager, diagnostics, options, null, compilationUnits);

            // Run compilation
            boolean success = task.call();

            // Extract diagnostic messages
            List<String> diagnosticMessages =
                    diagnostics.getDiagnostics().stream()
                            .map(CompilationTestUtil::formatDiagnostic)
                            .collect(Collectors.toList());

            return new CompilationResult(success, diagnosticMessages, javaFiles);
        }
    }

    /**
     * Recursively finds all .java files in a directory.
     *
     * @param directory directory to search
     * @return list of paths to Java source files
     * @throws IOException if directory traversal fails
     */
    private static List<Path> findJavaFiles(Path directory) throws IOException {
        List<Path> javaFiles = new ArrayList<>();

        Files.walk(directory)
                .filter(path -> path.toString().endsWith(".java"))
                .forEach(javaFiles::add);

        return javaFiles;
    }

    /**
     * Builds classpath for compilation including test dependencies.
     *
     * <p>Includes:
     *
     * <ul>
     *   <li>openapi-sdk-runtime-java (Result types, HTTP abstractions)
     *   <li>Jersey client (HTTP client implementation)
     *   <li>Jackson (JSON serialization)
     *   <li>OpenAPI Generator annotations
     * </ul>
     *
     * @return classpath string for Java compiler
     */
    private static String buildClasspath() {
        // Get system classpath which includes all test dependencies
        // This works because we're running within Maven's test phase
        String systemClasspath = System.getProperty("java.class.path");

        // The system classpath already includes:
        // - openapi-sdk-runtime-java
        // - openapi-generator dependencies
        // - Jackson
        // - Jersey
        // - All other test dependencies from pom.xml

        return systemClasspath;
    }

    /**
     * Formats a compiler diagnostic message for human-readable output.
     *
     * @param diagnostic diagnostic from Java compiler
     * @return formatted message with file, line, column, and message
     */
    private static String formatDiagnostic(Diagnostic<? extends JavaFileObject> diagnostic) {
        String source =
                diagnostic.getSource() != null
                        ? diagnostic.getSource().getName()
                        : "unknown source";

        return String.format(
                "[%s] %s:%d:%d - %s",
                diagnostic.getKind(),
                source,
                diagnostic.getLineNumber(),
                diagnostic.getColumnNumber(),
                diagnostic.getMessage(null));
    }

    /**
     * Result of a compilation attempt.
     *
     * @param success true if compilation succeeded without errors
     * @param diagnostics list of diagnostic messages (errors, warnings, notes)
     * @param compiledFiles list of source files that were compiled
     */
    public record CompilationResult(
            boolean success, List<String> diagnostics, List<Path> compiledFiles) {

        /**
         * Returns only error diagnostics.
         *
         * @return list of error messages
         */
        public List<String> errors() {
            return diagnostics.stream()
                    .filter(msg -> msg.startsWith("[ERROR]"))
                    .collect(Collectors.toList());
        }

        /**
         * Returns only warning diagnostics.
         *
         * @return list of warning messages
         */
        public List<String> warnings() {
            return diagnostics.stream()
                    .filter(
                            msg ->
                                    msg.startsWith("[WARNING]")
                                            || msg.startsWith("[MANDATORY_WARNING]"))
                    .collect(Collectors.toList());
        }

        /**
         * Returns human-readable summary of compilation result.
         *
         * @return formatted summary string
         */
        public String summary() {
            return String.format(
                    "Compilation %s: %d files, %d errors, %d warnings",
                    success ? "succeeded" : "failed",
                    compiledFiles.size(),
                    errors().size(),
                    warnings().size());
        }
    }
}
