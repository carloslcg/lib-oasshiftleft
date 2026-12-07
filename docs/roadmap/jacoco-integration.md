# JaCoCo Integration Plan: Multi-Module Code Coverage

**Version**: 1.0.0
**Status**: ✅ Completed
**Goal**: Integrate JaCoCo across all modules to track code coverage while maintaining the "Bare Minimum" Maven principle.

> **Completion Note**: Implemented in the root [`pom.xml`](../../pom.xml) using `jacoco-maven-plugin` (`0.8.13`) with `prepare-agent`, `report`, and `check` executions enforcing 80% instruction and 60% branch coverage thresholds across all modules.

## 🎯 Objectives
1.  **Uniform Coverage Tracking**: Automatically instrument all modules for coverage during `mvn verify`.
2.  **Zero Boilerplate in Modules**: All JaCoCo configuration should be inherited from the parent POM.
3.  **Aggregate Reporting**: (Optional but recommended) Generate a single combined coverage report for the entire project.
4.  **Threshold Enforcement**: (Phase 2) Fail the build if coverage falls below a certain percentage (e.g., 80%).

---

## 🏗️ Technical Strategy

### 1. Parent POM (`pom.xml`) Changes
- **Properties**: Add `jacoco-maven-plugin.version` (0.8.12 recommended for Java 21+ support).
- **Plugin Management**: Define the JaCoCo plugin with its standard executions:
    - `prepare-agent`: Instrument code before tests.
    - `report`: Generate individual module reports.
- **Global Build Plugins**: Move the JaCoCo executions to the `<build><plugins>` section of the parent to ensure all modules inherit them automatically.

### 2. Module Configuration
- **No changes required** in child `pom.xml` files. They will inherit the instrumenting agent and report generation from the parent.

---

## 🛠️ Implementation Steps

### Phase 1: Basic Integration (Instrumented Testing)
1.  Add `jacoco-maven-plugin.version` to `<properties>` in `pom.xml`.
2.  Add `jacoco-maven-plugin` to `<build><plugins>` in `pom.xml` with a property for the agent argument:
    ```xml
    <plugin>
        <groupId>org.jacoco</groupId>
        <artifactId>jacoco-maven-plugin</artifactId>
        <version>${jacoco-maven-plugin.version}</version>
        <executions>
            <execution>
                <id>prepare-agent</id>
                <goals>
                    <goal>prepare-agent</goal>
                </goals>
                <configuration>
                    <propertyName>jacoco.agent.arg</propertyName>
                </configuration>
            </execution>
            <execution>
                <id>report</id>
                <phase>verify</phase>
                <goals>
                    <goal>report</goal>
                </goals>
            </execution>
        </executions>
    </plugin>
    ```
3.  Update **Surefire** and **Failsafe** in the parent POM to include `${jacoco.agent.arg}` in their `argLine`:
    ```xml
    <plugin>
        <artifactId>maven-surefire-plugin</artifactId>
        <configuration>
            <argLine>--enable-preview ${jacoco.agent.arg}</argLine>
        </configuration>
    </plugin>
    ```

### Phase 2: Aggregate Reporting (Root Module)
1.  Add a `report-aggregate` execution in the parent POM (only if needed as a single HTML report).

---

## 🧪 Verification Plan

1.  **Run Build**:
    ```bash
    ./mvnw clean verify
    ```
2.  **Verify Artifacts**: Check for `target/site/jacoco/index.html` in each module (e.g., `openapi-standards-core/target/site/jacoco/index.html`).
3.  **Verify Plugin Inheritance**: Use `mvn help:effective-pom -pl openapi-standards-core` to ensure the JaCoCo plugin is present in the child's effective POM.

---

## 🔄 Rollback Strategy
- Remove the JaCoCo plugin block from the parent `pom.xml`.
