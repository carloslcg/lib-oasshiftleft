# AGENTS.md - AI Assistant Guide

Operational guardrails for AI assistants working on `OAS<<` (`oas-shift-left`, `com.inditex.oas.shift.left`).

## Essential Commands (run from `code/`)
- **Format Code**: `cd code && ./mvnw spotless:apply` (mandatory after any Java change).
- **Full Verification**: `cd code && ./mvnw clean verify` (mandatory before completing any task — runs tests, Spotless check, Maven Enforcer, source/javadoc attachment, and JaCoCo gates).

## Testing & Quality Gates
- **Strict TDD**: Reproduce bugs with a failing test case before fixing.
- **Fixture-Driven**: Use minimal `.yaml` fixtures under `code/oas-shift-left-core/src/test/resources/fixtures/`.
- **Coverage Gates**: Instruction coverage MUST stay **>95%** and branch coverage **>80%** (verified via JaCoCo in `cd code && ./mvnw verify`).

## Coding & Maven Rules
1. **Surgical Edits**: Prefer targeted edits over full-file rewrites; adhere strictly to Google Java Format (AOSP style).
2. **Bare Minimum Maven POMs**: Never add `<version>` tags to dependencies in child modules. Define all versions in `code/pom.xml` (`<properties>` + `<dependencyManagement>`) and use `${project.version}` for sibling modules.
3. **Modern Java (Java 17+ / 21 / 25)**: Use `record`s for data carriers, sealed interfaces/pattern matching where appropriate, and `var` for local variables when obvious from context.
4. **No Inline FQDNs**: Always use explicit `import` / `import static` statements instead of inline fully qualified class names.
5. **Logging**: Use `System.getLogger(...)` with `import static java.lang.System.Logger.Level;` instead of `System.out.println(...)` or `IO.println(...)`.
6. **Clean Code**: Avoid "what" comments; keep comments only for non-obvious "why" rationale.
7. **Rule Catalog Sync**: Whenever validation rules or convention profiles change, keep `docs/RULES.md` and `ManifestoDocumentComplianceTest` in sync.

## References
- `CONTRIBUTING.md`: Codebase & engine map, 5-step rule workflow, and build standards.
- `docs/RULES.md`: Single source of truth for all 90 validation rules, profile membership, and scoring formula.
- `docs/GUIDE.md`: User guide, `@ValidateOas` reference, and Core Fluent DSL reference.
