# OpenAPI Standards CLI

Standalone command-line tool (`openapi-standards.jar`) for auditing OpenAPI 3.x specifications against **40 built-in core rules** from the [59-rule catalog](../docs/RULES.md).

## Build & Run

Requires **Java 25** (`--enable-preview`) and Maven 3.9+ (`./mvnw`).

```bash
# Build shaded executable JAR
./mvnw clean package -pl openapi-standards-cli -am

# Validate an OpenAPI spec
java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar validate api.yaml
```

## Command Options (`validate`)

```bash
java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar \
    validate <specFile> [options]
```

| Option | Default | Description |
|--------|---------|-------------|
| `-f`, `--format <format>` | `text` | Output format: `text`, `json`, or `html`. |
| `-o`, `--output <file>` | stdout | Write report to a file. |
| `-c`, `--config <file>` | auto | Explicit YAML configuration file. |
| `--fail-on-warnings` | `false` | Fail on `SHOULD` violations in addition to `MUST` violations. |
| `--no-color` | `false` | Disable ANSI colors in `text` output (useful in CI). |

### Exit Codes

- `0` — Validation passed (or only `SHOULD` warnings without `--fail-on-warnings`).
- `1` — Validation failed (`MUST` violations, `--fail-on-warnings`, or unreadable spec file).
- `2` — Unexpected system/parse error (set `DEBUG=1` for stack trace).

## Configuration (`.openapi-standards.yaml`)

Auto-discovered in order: `--config <file>`, `./.openapi-standards.yaml`, `./.openapi-standards.yml`, `./openapi-standards.yaml`, `~/.openapi-standards.yaml`.

```yaml
disabledRules:
  - pathsMustIncludeVersion
  - collectionsMustUsePluralNouns

ruleParameters:
  resourceNesting:
    maxDepth: 4

defaultFormat: "text"
failOnWarnings: false
```

## CI/CD Example (GitHub Actions)

```yaml
- uses: actions/setup-java@v4
  with:
    distribution: temurin
    java-version: '25'
- name: Build & Validate OpenAPI Spec
  run: |
    ./mvnw clean package -pl openapi-standards-cli -am -DskipTests
    java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar \
      validate api.yaml --format json --output report.json --no-color
```

## Tests & License

```bash
./mvnw test -pl openapi-standards-cli
```

Public Domain — see [UNLICENSE](../UNLICENSE).

## Related Documentation

- [Project Overview](../README.md)
- [Complete Rule Reference](../docs/RULES.md)
- [OpenAPI Standards Core](../openapi-standards-core/README.md)
