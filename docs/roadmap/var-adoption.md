# Plan: Adoption of `var` (Local Variable Type Inference)

**Status**: 🚧 Phases 1–3 Completed (Phase 4 Test Suites Optional)
**Goal**: Improve code conciseness and readability by adopting the `var` keyword for local variables where the type is obvious from the context, following Java modern best practices.

## 🎯 Objectives
1.  **Reduce Boilerplate**: Eliminate redundant type declarations (e.g., `Map<String, List<String>> map = new HashMap<>()`).
2.  **Enhance Readability**: Focus on the variable name and its purpose rather than its implementation details.
3.  **Maintain Clarity**: Use `var` only when the type is clearly evident from the right-hand side of the assignment.

---

## 🔍 Principles for `var` Usage

### ✅ Good Candidates for `var`
-   **Constructors**: `var list = new ArrayList<String>();`
-   **Static Factory Methods**: `var map = Map.of("key", "value");` or `var spec = OpenApiParser.parse(path);`
-   **Complex Generics**: `var entrySet = map.entrySet();` instead of `Set<Map.Entry<String, List<String>>> entrySet`.
-   **Try-with-resources**: `try (var is = new FileInputStream(file)) { ... }`

### ❌ Avoid `var` (Keep Explicit)
-   **Primitive Literals**: `int count = 10;` is often clearer than `var count = 10;`.
-   **Method Returns with Non-Obvious Names**: `var result = compute();` (unless `compute` is very well-known).
-   **Initialization without Assignment**: `var x;` is not allowed by Java anyway.
-   **Null Assignment**: `var x = null;` is not allowed.

---

## 🛠️ Implementation Strategy

### Phase 1: `openapi-standards-core` (Highest Impact) ✅
- Refactor all validation rules (`org.acme.openapi.rules.*`).
- Refactor the parser and violation formatting logic.
- *Completed*: All core rules and infrastructure refactored.

### Phase 2: `openapi-sdk-runtime-java` ✅
- Refactor `ApiClient`, `RetryableHttpClient`, and `ResultParser`.
- Focus on HTTP response processing and JSON mapping logic.
- *Completed*: Main runtime classes refactored.

### Phase 3: CLI and JUnit5 Modules ✅
- Refactor `OpenApiStandardsCli`, `ConfigLoader`, and `OpenApiStandardsExtension`.
- Focus on command-line argument processing and reflection logic.
- *Completed*: CLI and Extension refactored.

### Phase 4: Project-wide Test Suites (Optional/Next Steps)
- Clean up all test files. Tests are often boilerplate-heavy and benefit significantly from `var`.
- Target `*Test.java` and `*IT.java` in all modules.

---

## 🧪 Verification Plan
1.  **Compilation**: Run `./mvnw clean compile` after each phase.
2.  **Tests**: Run `./mvnw test` to ensure logic remains intact.
3.  **Coverage**: Ensure JaCoCo thresholds (>80% Instruction, >60% Branch) are still met.

---

## 🔄 Rollback Strategy
- This is a non-functional refactor; standard `git restore` applies.
