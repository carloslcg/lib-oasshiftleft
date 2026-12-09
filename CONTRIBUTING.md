# Contributing to `OAS<<` (`oas-shift-left`)

`OAS<<` is an InnerSource project built for Java teams to catch OpenAPI design, security, and compatibility issues inside JUnit before `git push`. Contributions—from reporting a heuristic false positive to adding a new rule—are welcome via GitHub Issues and Pull Requests.

---

## 1. Reporting a Bug or Heuristic False Positive

If a rule flags a legitimate API pattern, open a GitHub Issue including:

1. **Rule name / ID** (e.g., `STR-001` / `collectionsMustUsePluralNouns`).
2. **Minimal OpenAPI YAML reproducer** (10–25 lines demonstrating the false positive or bug).
3. **Actual vs. expected behavior** (copy-paste the violation output if helpful).

*(Need an immediate unblock while an issue is reviewed? Add a PR-reviewed waiver via `.except("/v1/path").withJustification("...")` — see [docs/GUIDE.md](docs/GUIDE.md#waivers-rule-deduplication--wildcard-matching).)*

---

## 2. Adding or Updating a Validation Rule (5-Step Workflow)

1. **Reproduce or Specify First (Strict TDD)**
   - Add a minimal YAML fixture under `code/oas-shift-left-core/src/test/resources/fixtures/` and write a failing JUnit test reproducing the target rule behavior.
2. **Implement the Rule & Expose on `StandardsBuilder`**
   - Implement `ValidationRule` (choosing accurate `RequirementLevel`: `MUST`, `SHOULD`, or `MAY`) in `code/oas-shift-left-core/src/main/java/com/inditex/oas/shift/left/rules/`.
   - Register the rule via `register(...)` on `StandardsBuilder` so it returns `StandardsBuilder` directly for flat chaining and rule-scoped `.except(...)`.
3. **Decide Convention Membership**
   - Decide whether the rule should be opt-in or part of `useInditexConvention()` / `useManifestoConvention()` (and, if applicable, a `@ValidateOas` category flag in `OasShiftLeftExtension`).
4. **Keep `docs/RULES.md` & Compliance Tests in Sync**
   - Update [`docs/RULES.md`](docs/RULES.md) (including `Mode` and `Profiles` columns) and `ManifestoDocumentComplianceTest` (which enforces synchronization across all documented rule methods and profile counts).
5. **Format & Verify**
   - Run the full verification pipeline from `code/` before opening your PR:
     ```bash
     cd code
     ./mvnw spotless:apply
     ./mvnw clean verify
     ```

---

## 3. Codebase & Engine Map

```text
code/
├── pom.xml                                # Parent POM, <distributionManagement>, and plugin management
├── oas-shift-left-bom/                    # Maven Bill of Materials (pom)
├── oas-shift-left-core/
│   ├── com.inditex.oas.shift.left.parser      # OasParser (Swagger Parser v3, openapi-rest.yml discovery, offline JFrog error schema mapping)
│   ├── com.inditex.oas.shift.left.standards   # OasShiftLeft, StandardsBuilder, ApiConvention, ValidationContext, ValidationScore
│   ├── com.inditex.oas.shift.left.rules       # 90 ValidationRule / CompatibilityRule implementations + RequirementLevel
│   ├── com.inditex.oas.shift.left.engine      # RuleExecutor (parallel single-pass evaluation, level tagging, waiver filtering)
│   └── com.inditex.oas.shift.left.violations  # Violation record, deterministic ViolationFormatter, OasValidationException (AssertionError)
├── oas-shift-left-junit/
│   └── com.inditex.oas.shift.left.junit       # @ValidateOas (@Test meta-annotation) + OasShiftLeftExtension (lifecycle & ParameterResolver)
└── oas-shift-left-examples/               # Runnable compliant (A+) and violating (D) specs — ./mvnw test -pl oas-shift-left-examples
```

---

## 4. Code & Build Standards

- **Runtime & Toolchain**: Java 21+ bytecode target (tested on Java 21 & 25), JUnit Jupiter `5.14.5` (compatible with JUnit 5 & 6), Maven `3.9+` (use the included `code/mvnw`).
- **Formatting**: Google Java Format (**AOSP style**) enforced by Spotless (`cd code && ./mvnw spotless:apply`).
- **Coverage Gates**: JaCoCo enforces **>95% instruction coverage** and **>80% branch coverage** globally in `cd code && ./mvnw verify`.
- **Modern Java Style**:
  - Prefer `record` types for immutable data carriers and `var` for local variables when the type is clear from context.
  - Always use explicit `import` statements (no inline fully qualified class names).
  - Use `System.getLogger(...)` (`import static java.lang.System.Logger.Level;`) rather than `System.out.println(...)`.
  - Keep comments focused on *"why"*, not *"what"*.
- **Bare Minimum Maven POMs**:
  - Define all dependency and plugin versions centrally in [`code/pom.xml`](code/pom.xml) `<properties>` and `<dependencyManagement>`.
  - Never add `<version>` tags to child module POMs; use `${project.version}` for sibling module dependencies.
