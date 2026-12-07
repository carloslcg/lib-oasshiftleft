# OpenAPI SDK Generator Core

Manifesto-aware Java 25 SDK generator (`ManifestoJavaGenerator`, registered under generator name **`manifesto-java`**) extending OpenAPI Generator's `AbstractJavaCodegen`.

## Features

- **Java 25 Record Models**: Generates immutable Java `record` DTOs via `model.mustache` and `errorRecord.mustache`.
- **Railway-Oriented `Result<T>` APIs**: Generated client methods return `org.acme.openapi.runtime.result.Result<T>` instead of throwing domain exceptions (`api.mustache`).
- **9 Manifesto Pattern Detectors (`ManifestoAnalyzer`)**:
  1. `ErrorSchemaDetector` (Manifesto §4.1)
  2. `PaginationDetector` (Manifesto §5)
  3. `AuthenticationDetector` (Manifesto §9.1)
  4. `VersioningDetector` (Manifesto §1.3)
  5. `UriConventionDetector` (Manifesto §1.2)
  6. `ResourceNamingDetector` (Manifesto §1.1)
  7. `RateLimitDetector` (Manifesto §10.1)
  8. `ETagDetector` (Manifesto §8.1)
  9. `DocumentationAnalyzer` (Manifesto §13)
- **SPI Auto-Registration**: Registered via `META-INF/services/org.openapitools.codegen.CodegenConfig` so `openapi-generator-maven-plugin` discovers `manifesto-java` automatically.

## Usage with `openapi-generator-maven-plugin`

```xml
<plugin>
    <groupId>org.openapitools</groupId>
    <artifactId>openapi-generator-maven-plugin</artifactId>
    <version>7.17.0</version>
    <dependencies>
        <dependency>
            <groupId>org.acme</groupId>
            <artifactId>openapi-sdk-generator-core</artifactId>
            <version>1.0-SNAPSHOT</version>
        </dependency>
    </dependencies>
    <configuration>
        <inputSpec>${project.basedir}/src/main/resources/openapi.yaml</inputSpec>
        <generatorName>manifesto-java</generatorName>
        <apiPackage>com.example.sdk.api</apiPackage>
        <modelPackage>com.example.sdk.model</modelPackage>
        <invokerPackage>com.example.sdk</invokerPackage>
    </configuration>
</plugin>
```

Generated SDK projects should depend on `org.acme:openapi-sdk-runtime-java`.

## Running Tests

```bash
# All generator unit, template, and compliance tests
./mvnw test -pl openapi-sdk-generator-core

# Manifesto compliance suites only
./mvnw test -Dtest="*ComplianceTest" -pl openapi-sdk-generator-core
```

## Related Documentation

- [SDK Runtime (`openapi-sdk-runtime-java`)](../openapi-sdk-runtime-java/README.md)
- [SDK Generator Design](../docs/design/sdk-generator.md)
- [Sealed `Result<T>` Design](../docs/design/result-type.md)
- [SDK Next Steps Roadmap](../docs/roadmap/sdk-next-steps.md)
