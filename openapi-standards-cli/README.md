# OpenAPI Standards CLI

Command-line tool for validating OpenAPI specifications against industry standards.

## Quick Start

```bash
# Build the standalone shaded JAR from repository root
./mvnw clean package -pl openapi-standards-cli -am

# Validate your API
java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate api.yaml
```

## Features

✅ **40 Built-in CLI Rules** - Core standards from the [59-rule catalog](../docs/RULES.md)
✅ **Multiple Output Formats** - Text, JSON, HTML reports (`-f`, `--format`)
✅ **Custom YAML Configuration** - Auto-discovered `.openapi-standards.yaml` or `--config`
✅ **CI/CD Ready** - Exit codes for automated pipelines
✅ **Colored Terminal Output** - Easy-to-read violation reports (disable via `--no-color`)
✅ **Detailed Fix Suggestions** - Actionable recommendations for each violation

## Installation

### Prerequisites

- Java 25 with preview features enabled (`--enable-preview`)
- Maven 3.9+ (or the included `./mvnw` wrapper)

### Build from Source

```bash
./mvnw clean package -pl openapi-standards-cli -am
```

The executable JAR will be at:
```
openapi-standards-cli/target/openapi-standards.jar
```

## Usage

### Basic Validation

```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml
```

**Output:**
```
🔍 Validating: api.yaml

✅ Validation Passed
   File: api.yaml
   No violations found - specification follows all standards
```

### JSON Output

```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml --format json
```

**Output:**
```json
{
  "file": "api.yaml",
  "valid": true,
  "violationCount": 0,
  "violations": []
}
```

### HTML Report

```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml --format html --output report.html
```

Opens a beautiful HTML report with:
- Color-coded violations (critical vs warnings)
- Detailed problem descriptions
- Fix suggestions with code examples
- Summary statistics

### Fail on Warnings

By default, only MUST violations cause failure. To fail on SHOULD violations too:

```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml --fail-on-warnings
```

### Disable Colors

For CI/CD environments that don't support ANSI colors:

```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml --no-color
```

## Exit Codes

- `0` - Validation passed (or only SHOULD violations without --fail-on-warnings)
- `1` - Validation failed (MUST violations or --fail-on-warnings)
- `2` - System error (file not found, parse error, etc.)

## CI/CD Integration

### GitHub Actions

```.yaml
name: Validate OpenAPI Spec

on: [pull_request]

jobs:
  validate:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3

      - uses: actions/setup-java@v3
        with:
          distribution: 'temurin'
          java-version: '25'

      - name: Build CLI
        run: ./mvnw clean package -pl openapi-standards-cli -am -DskipTests

      - name: Validate API Spec
        run: java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate api.yaml --format json --output report.json

      - name: Upload Report
        if: failure()
        uses: actions/upload-artifact@v3
        with:
          name: validation-report
          path: report.json
```

### GitLab CI

```.yaml
validate-openapi:
  image: eclipse-temurin:25-jdk
  script:
    - ./mvnw clean package -pl openapi-standards-cli -am -DskipTests
    - java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate api.yaml --format html --output report.html
  artifacts:
    when: on_failure
    paths:
      - report.html
    expire_in: 1 week
```

### Jenkins

```groovy
pipeline {
    agent any

    stages {
        stage('Validate OpenAPI') {
            steps {
                sh '''
                    ./mvnw clean package -pl openapi-standards-cli -am -DskipTests
                    java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate api.yaml --format html --output report.html
                '''
            }
        }
    }

    post {
        failure {
            publishHTML([
                reportDir: '.',
                reportFiles: 'report.html',
                reportName: 'OpenAPI Validation Report'
            ])
        }
    }
}
```

## Validation Rules

The CLI executes **40 core validation rules** out of the box (spanning Structural, Operational, Documentation, Security, and Advanced REST rules including HATEOAS, idempotency, bulk operations, webhooks, and callbacks).

See the [Complete Rule Reference](../docs/RULES.md) for all 59 rules implemented in `openapi-standards-core`.

## Examples

### Example 1: Valid API

```yaml
openapi: 3.0.3
info:
  title: Product API
  version: 1.0.0
servers:
  - url: https://api.example.com/v1
security:
  - apiKey: []
paths:
  /products:  # ✅ Plural collection path
    get:
      description: List all products  # ✅ Documented
      parameters:
        - name: limit
          in: query
          description: Maximum results  # ✅ Documented
          schema:
            type: integer
      responses:
        '200':
          description: Success
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/Product'  # ✅ Component reference
```

**Validation:**
```bash
$ java --enable-preview -jar openapi-standards.jar validate product-api.yaml
✅ Validation Passed
```

### Example 2: API with Violations

```yaml
openapi: 3.0.3
info:
  title: Product API
  version: 1.0.0
paths:
  /product:  # ❌ Singular collection path
    get:
      # ❌ Missing description
      responses:
        '200':
          description: Success
```

**Validation:**
```bash
$ java --enable-preview -jar openapi-standards.jar validate bad-api.yaml

❌ Validation Failed
   Found: 3 violation(s)

🚨 Critical Violations (MUST)

1. collectionsMustUsePluralNouns
   Collection endpoints MUST use plural nouns

   Location:   paths./product
   Problem:    Collection path uses singular form 'product'
   Expected:   /products
   💡 Fix:     Change path to '/products' (plural form)

2. allEndpointsRequireAuthByDefault
   All endpoints MUST require authentication

   Location:   global
   Problem:    No global or operation-level security requirements
   💡 Fix:     Add security: [apiKey: []] or security: [oauth2: []]

⚠️  Warnings (SHOULD)

1. allOperationsHaveDescriptions
   Operations SHOULD have description

   Location:   paths./product.get
   Problem:    Operation missing description
   💡 Fix:     Add description explaining what this operation does
```

## Advanced Usage

### Custom Configuration

Create `.openapi-standards.yaml` to customize validation behavior:

```yaml
# Disable specific rules by name
disabledRules:
  - pathsMustIncludeVersion
  - collectionsMustUsePluralNouns

# Configure rule parameters
ruleParameters:
  resourceNesting:
    maxDepth: 4
  security:
    requireHttps: true
    allowPublicEndpoints: false

# Output settings
defaultFormat: "text"
failOnWarnings: false
```

**Configuration File Locations** (checked in order):
1. Specified with `--config` flag
2. `.openapi-standards.yaml` in current directory
3. `.openapi-standards.yml` in current directory
4. `openapi-standards.yaml` in current directory
5. `.openapi-standards.yaml` in user home directory

**Use with config file:**
```bash
# Use explicit config file
java --enable-preview -jar openapi-standards.jar validate api.yaml --config my-config.yaml

# Use auto-discovered config from current directory
java --enable-preview -jar openapi-standards.jar validate api.yaml
```

**Example: Legacy API Migration**
```yaml
# .openapi-standards.yaml for gradual migration
disabledRules:
  - pathsMustIncludeVersion  # Will add versioning later
  - allEndpointsRequireAuthByDefault  # Auth migration in phase 2
failOnWarnings: false  # Focus on MUST violations first
```

**Example: Strict New API**
```yaml
# .openapi-standards.yaml for new projects
disabledRules: []  # Enable all rules
failOnWarnings: true  # Fail on warnings too
ruleParameters:
  resourceNesting:
    maxDepth: 2  # Stricter than default
  documentation:
    requireExamples: true
```

**Available Rule Names** (use exact names from violation reports):
- `collectionsMustUsePluralNouns`
- `pathSegmentsMustUseKebabCase`
- `pathsMustIncludeVersion`
- `maximumDepth`
- `allSchemasNamed`
- `getMustBeSafeAndIdempotent`
- `postCreationReturns201WithLocation`
- `rateLimitMustIncludeRetryAfter`
- `allErrorResponsesUseStandardSchema`
- `infoObjectComplete`
- `allOperationsHaveDescriptions`
- `allSchemaPropertiesHaveDescriptions`
- `allEndpointsRequireAuthByDefault`
- `productionServersMustUseHttps`
- And more (see full list in violation reports)

### Shell Alias

Add to your `.bashrc` or `.zshrc`:

```bash
alias validate-openapi='java --enable-preview -jar /path/to/openapi-standards.jar validate'
```

Then:
```bash
validate-openapi api.yaml
validate-openapi api.yaml --format json
```

### Pre-commit Hook

Create `.git/hooks/pre-commit`:

```bash
#!/bin/bash
java --enable-preview -jar openapi-standards.jar validate api.yaml --no-color
exit $?
```

```bash
chmod +x .git/hooks/pre-commit
```

## Troubleshooting

### Issue: "Preview features not enabled"

**Solution:** Ensure you use `--enable-preview` flag:
```bash
java --enable-preview -jar openapi-standards.jar validate api.yaml
```

### Issue: "File not found"

**Solution:** Use absolute path or check current directory:
```bash
java --enable-preview -jar openapi-standards.jar validate /full/path/to/api.yaml
```

### Issue: "Too many violations"

**Solution:** Disable specific rules incrementally using a `.openapi-standards.yaml` configuration file (or `--config path/to/config.yaml`) as documented in [Custom Configuration](#custom-configuration) above.

## Output Formats

### Text (Default)

Human-readable colored terminal output with:
- ✅/❌ Status indicators
- 🚨/⚠️ Severity badges
- Color-coded violations (red=critical, yellow=warnings)
- Detailed fix suggestions

### JSON

Machine-readable format for CI/CD integration:

```json
{
  "file": "api.yaml",
  "valid": false,
  "violationCount": 3,
  "violations": [
    {
      "rule": "collectionsMustUsePluralNouns",
      "description": "Collection endpoints MUST use plural nouns",
      "location": "paths./product",
      "problem": "Collection path uses singular form 'product'",
      "expected": "/products",
      "suggestion": "Change path to '/products' (plural form)",
      "severity": "error"
    }
  ]
}
```

### HTML

Beautiful interactive report with:
- Responsive design
- Color-coded violations
- Expandable details
- Summary statistics
- Printable format

## Development

### Build from Source

```bash
./mvnw clean package -pl openapi-standards-cli -am
```

### Run Tests

```bash
./mvnw test -pl openapi-standards-cli
```

### Run Locally

```bash
java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate path/to/spec.yaml
```

## License

Public Domain — see [UNLICENSE](../UNLICENSE) for details.

## Related Modules

- [Project Overview](../README.md)
- [Complete Rule Reference](../docs/RULES.md)
- [OpenAPI Standards Core](../openapi-standards-core/README.md)
- [OpenAPI Standards Examples](../openapi-standards-examples/README.md)
