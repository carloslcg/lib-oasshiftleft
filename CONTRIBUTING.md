# Contributing to `OAS<<` (`oas-shift-left`)

`OAS<<` is an InnerSource project built for Java teams to catch OpenAPI design, security, and compatibility issues inside JUnit before `git push`. Contributions—from reporting a heuristic false positive to adding a new rule—are welcome via GitHub Issues and Pull Requests.

---

## 1. Reporting a Bug or Heuristic False Positive

If a rule flags a legitimate API pattern (especially one of the 7 Heuristic rules in `ApiConvention.INDITEX`), open a GitHub Issue including:

1. **Rule name / ID** (e.g., `STR-001` / `collectionsMustUsePluralNouns`).
2. **Minimal OpenAPI YAML reproducer** (10–25 lines demonstrating the false positive or bug).
3. **Actual vs. expected behavior** (copy-paste the violation output if helpful).

*(Need an immediate unblock while an issue is reviewed? Add a PR-reviewed waiver via `.except("/v1/path").withJustification("...")` — see [docs/GUIDE.md](docs/GUIDE.md#waivers-heuristic-rules--wildcard-matching).)*

---

## 2. Adding or Updating a Validation Rule (5-Step Workflow)

1. **Reproduce or Specify First (Strict TDD)**
   - Add a minimal YAML fixture under `oas-shift-left-core/src/test/resources/fixtures/` and write a failing JUnit test reproducing the target rule behavior.
2. **Implement the Rule & Expose on `StandardsBuilder`**
   - Implement `ValidationRule` (choosing accurate `RequirementLevel`: `MUST`, `SHOULD`, or `MAY`) in `oas-shift-left-core/src/main/java/inditex/oasleft/rules/`.
   - Register the rule via `register(...)` on `StandardsBuilder` so it returns `StandardsBuilder` directly for flat chaining and rule-scoped `.except(...)`.
3. **Decide Convention Membership**
   - Decide whether the rule should be opt-in or part of `useInditexConvention()` / `useManifestoConvention()` (and, if applicable, a `@ValidateOas` category flag in `OasShiftLeftExtension`).
4. **Keep `docs/RULES.md` & Compliance Tests in Sync**
   - Update [`docs/RULES.md`](docs/RULES.md) (including `Mode` and `Profiles` columns) and `ManifestoDocumentComplianceTest` (which enforces synchronization across all documented rule methods and profile counts).
5. **Format & Verify**
   - Run the full verification pipeline before opening your PR:
     ```bash
     ./mvnw spotless:apply
     ./mvnw clean verify
     ```

---

## 3. Codebase & Engine Map

```text
oas-shift-left-core/
├── inditex.oasleft.parser      # OasParser (Swagger Parser v3, TCCL + URL.toExternalForm() $ref resolution)
├── inditex.oasleft.standards   # OasShiftLeft, StandardsBuilder, ApiConvention, ValidationContext, ValidationScore
├── inditex.oasleft.rules       # 81 ValidationRule / CompatibilityRule implementations + RequirementLevel
├── inditex.oasleft.engine      # RuleExecutor (parallel single-pass evaluation, level tagging, waiver filtering)
└── inditex.oasleft.violations  # Violation record, deterministic ViolationFormatter, OasValidationException (AssertionError)

oas-shift-left-junit/
└── inditex.oasleft.junit       # @ValidateOas (@Test meta-annotation) + OasShiftLeftExtension (lifecycle & ParameterResolver)

oas-shift-left-examples/        # Runnable compliant (A+) and violating (D) specs — ./mvnw test -pl oas-shift-left-examples
```

---

## 4. Code & Build Standards

- **Runtime & Toolchain**: Java 25, JUnit Jupiter `6.1.3`, Maven `3.9+` (use the included `./mvnw`).
- **Formatting**: Google Java Format (**AOSP style**) enforced by Spotless (`./mvnw spotless:apply`).
- **Coverage Gates**: JaCoCo enforces **>95% instruction coverage** and **>80% branch coverage** globally in `./mvnw verify`.
- **Modern Java Style**:
  - Prefer `record` types for immutable data carriers and `var` for local variables when the type is clear from context.
  - Always use explicit `import` statements (no inline fully qualified class names).
  - Use `System.getLogger(...)` (`import static java.lang.System.Logger.Level;`) rather than `System.out.println(...)`.
  - Keep comments focused on *"why"*, not *"what"*.
- **Bare Minimum Maven POMs**:
  - Define all dependency and plugin versions centrally in root [`pom.xml`](pom.xml) `<properties>` and `<dependencyManagement>`.
  - Never add `<version>` tags to child module POMs; use `${project.version}` for sibling module dependencies.

---

## 5. High-Impact Ways to Help

*(Starting points — check GitHub Issues for live priorities.)*

- **Stable `1.0.0` & BOM Publishing**: Add `oas-shift-left-bom` and internal Maven `<distributionManagement>` so consuming services don't rely on `1.0-SNAPSHOT` / `./mvnw install`.
- **Platform Compatibility Feedback**: Open or upvote a GitHub Issue if your team needs `Java 21 LTS` or `JUnit 5` support alongside Java 25 / JUnit 6.
- **OpenAPI 3.1 Deepening**: Expand rule coverage for OpenAPI 3.1 JSON Schema features (`jsonSchemaDialect`, nullable type arrays).
- **CI Reporting Formats**: Add SARIF export alongside `ViolationFormatter.formatJson(score)` for GitHub Code Scanning.
