# Maven Refactoring Plan: Dependency & Plugin Centralization

**Version**: 1.0.0
**Status**: ✅ Completed
**Goal**: Streamline all `pom.xml` files to use the "Bare Minimum" principle, centralizing all versions and plugin executions in the parent POM.

> **Completion Note**: All phases below have been implemented across the root `pom.xml` and all 6 child modules. Kept as architectural record of the "Bare Minimum" Maven convention.

## 🎯 Objectives
1.  **Single Source of Truth**: All dependency and plugin versions defined in the parent `<properties>`.
2.  **Boilerplate Elimination**: Modules should only declare `groupId` and `artifactId` for dependencies.
3.  **Automatic Inheritance**: Common plugins (Compiler, Surefire, Failsafe, Spotless) executed globally from the parent.
4.  **Consistency**: Fix version mismatches (e.g., `snakeyaml`) and standardize internal module references.

---

## 📊 Current State Analysis

### 1. Parent POM (`pom.xml`)
- ✅ Has `dependencyManagement` for some core libs.
- ✅ Has `pluginManagement` for common plugins.
- ❌ Missing versions for many module-specific libraries (Picocli, Gson, Jackson, OkHttp, etc.).
- ❌ Plugin executions are not inherited; they are manually re-declared in child modules.

### 2. Module Redundancies
- **`openapi-standards-core`**: Re-declares `maven-compiler-plugin`, `maven-surefire-plugin`, `maven-failsafe-plugin`, and `spotless-maven-plugin`.
- **`openapi-standards-junit5`**: Re-declares plugins. Hardcoded version for `junit-jupiter-api`.
- **`openapi-standards-cli`**: Hardcoded versions for `picocli`, `gson`, and an older `snakeyaml` (2.2 vs 2.5). Re-declares plugins.
- **`openapi-standards-examples`**: Re-declares plugins.
- **`openapi-sdk-runtime-java`**: Hardcoded versions for `jackson-databind`, `okhttp`, and `httpclient5`. Re-declares plugins.
- **`openapi-sdk-generator-core`**: Hardcoded versions for `spotless-lib`, `jersey-client`, `jackson-jaxrs-json-provider`, `jersey-multipart`, and `javax.annotation-api`. Re-declares plugins.

---

## 🛠️ Proposed Changes

### Phase 1: Parent POM Refactoring
1.  **Properties**: Add the following missing versions:
    ```xml
    <picocli.version>4.7.7</picocli.version>
    <gson.version>2.10.1</gson.version>
    <jackson.version>2.20.1</jackson.version>
    <okhttp.version>4.12.0</okhttp.version>
    <httpclient5.version>5.3</httpclient5.version>
    <spotless-lib.version>4.1.0</spotless-lib.version>
    <jersey.version>1.19.4</jersey.version>
    <javax-annotation.version>1.3.2</javax-annotation.version>
    <maven-shade-plugin.version>3.5.1</maven-shade-plugin.version>
    ```
2.  **Dependency Management**: Add all module-specific libraries and all 6 internal modules (using `${project.version}`) to `<dependencyManagement>`.
3.  **Build Execution**: Move the `<executions>` blocks for `compiler`, `surefire`, `failsafe`, and `spotless` into the main `<build><plugins>` section of the parent.

### Phase 2: Child Module Cleanup
- **Remove `<version>` tags** from all dependencies (except where managed by `${project.version}` isn't possible, but here it is).
- **Remove all `<build><plugins>` blocks** from:
    - `openapi-standards-core`
    - `openapi-standards-junit5`
    - `openapi-standards-examples`
    - `openapi-sdk-runtime-java`
    - `openapi-sdk-generator-core`
- **Keep `<build><plugins>` only for specialized plugins**:
    - `openapi-standards-cli`: Keep only the `maven-shade-plugin` configuration (but remove its version).

### Phase 3: Alignment Fixes
- Force `openapi-standards-cli` to use the parent's `snakeyaml` version (`2.5`).
- Ensure all modules reference siblings via `${project.version}`.

---

## 🧪 Verification Plan

1.  **Dependency Tree Validation**:
    ```bash
    ./mvnw dependency:tree
    ```
    *Check for unexpected versions or duplicate artifacts.*

2.  **Build Verification (Fast)**:
    ```bash
    ./mvnw clean install -DskipTests
    ```
    *Ensures the POM structure is valid and all modules compile.*

3.  **Full Regression**:
    ```bash
    ./mvnw clean verify
    ```
    *Ensures that inherited plugin configurations (preview features, formatting) are correctly applied and tests pass.*

4.  **Formatting Check**:
    ```bash
    ./mvnw spotless:check
    ```
    *Verifies that the inherited spotless configuration is active.*

---

## 🔄 Rollback Strategy
- Use `git restore .` to revert to the state before refactoring if any major build issues arise that cannot be resolved quickly.
