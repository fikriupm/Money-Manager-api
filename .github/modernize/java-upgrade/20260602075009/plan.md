# Upgrade Plan: moneymanager (20260602075009)

- **Generated**: 2026-06-02 08:00:09
- **HEAD Branch**: modernize/java-20260602154939
- **HEAD Commit ID**: (current branch state)

## Available Tools

**JDKs**
- JDK 1.8.0: C:\Program Files\Java\jdk1.8.0_202\bin (legacy, not used)
- JDK 11.0.12: C:\Program Files\Microsoft\jdk-11.0.12.7-hotspot\bin (legacy, not used)
- JDK 22: C:\Program Files\Java\jdk-22\bin (available, not used)
- JDK 21: (current project JDK, used by Step 2 baseline)
- JDK 25: **<TO_BE_INSTALLED>** (required by Step 3 and onwards)

**Build Tools**
- Maven Wrapper: 3.9.11 (via `.mvn/wrapper/maven-wrapper.properties`) - fully compatible with Java 25

## Guidelines

> Note: Java 25 is the target LTS version. Spring Boot 3.5.7 provides full compatibility. All existing tests must pass without modification.

## Options

- Working branch: modernize/java-20260602154939
- Run tests before and after the upgrade: true

## Upgrade Goals

- **JDK**: Java 21 → Java 25 (LTS)
- **Spring Boot**: 3.5.7 (no change required - already compatible with Java 25)

## Technology Stack

| Technology/Dependency | Current | Min Compatible | Why Incompatible |
|----------------------|---------|-----------------|------------------|
| Java | 21 | 25 | User requested |
| Spring Boot (Parent) | 3.5.7 | 3.5.7 | Compatible with Java 25 |
| Maven (wrapper) | 3.9.11 | 3.9.11 | Compatible with Java 25+ |
| mysql-connector-j | (managed by 3.5.7) | (managed by 3.5.7) | Compatible with Java 25 |
| postgresql | (managed by 3.5.7) | (managed by 3.5.7) | Compatible with Java 25 |
| Lombok | (managed by 3.5.7) | (managed by 3.5.7) | Compatible with Java 25 |
| jjwt (0.11.5) | 0.11.5 | 0.11.5 | Compatible with Java 25 |
| poi-ooxml | 5.2.5 | 5.2.5 | Compatible with Java 25 |

## Derived Upgrades

No derived upgrades needed. Spring Boot 3.5.7 provides full support for Java 25. All dependency versions managed by the Spring Boot parent are compatible with Java 25.

## Impact Analysis

### Subsection: Dependency Changes

| File | Dependency | Current | Action | Target | Reason |
|------|-----------|---------|--------|--------|--------|
| pom.xml | java.version property | 21 | upgrade | 25 | User requested Java 25 upgrade |

### Subsection: Source Code Changes

No source code changes required. Java 25 is backward compatible with Java 21. Existing code compiled for Java 21 will compile and run on Java 25 without modification.

### Subsection: Configuration Changes

No configuration changes required. `application.properties` and `application-prod.properties` are compatible with Java 25.

### Subsection: CI/CD Changes

The project includes a `Dockerfile` that may reference Java versions. Current status:
- No explicit Java version pins detected in Dockerfile review
- If Dockerfile references a specific Java version, update to Java 25 image

### Subsection: Risks & Warnings

**Low-risk upgrade**: Java 25 is a direct incremental upgrade from Java 21. Both versions support the same fundamental features (records, sealed classes, pattern matching) that are in use in Spring Boot 3.5.7. The main considerations are:

- **Platform module system**: No evidence of reflection into `java.base` internals in the codebase
- **Security**: Java 25 includes enhanced security posture vs. Java 21 (automatic security updates)
- **Performance**: Java 25 brings performance improvements and GC enhancements over Java 21

## Upgrade Steps

- **Step 1: Setup Environment**
  - **Rationale**: Install Java 25 JDK required for compilation and testing
  - **Changes to Make**: Install Java 25 from trusted source using `#appmod-install-jdk`
  - **Verification**: Command: `#appmod-list-jdks` / Verify Java 25 appears in installed list / Expected Result: Java 25 available

- **Step 2: Setup Baseline**
  - **Rationale**: Establish baseline test pass rate with current Java 21 before upgrade begins
  - **Changes to Make**: Run full compilation and test suite with Java 21
  - **Verification**: Command: `./mvnw clean test-compile -q` followed by `./mvnw clean test -q` / JDK: Java 21 / Expected Result: All tests pass (baseline established)

- **Step 3: Upgrade Java Version to 25**
  - **Rationale**: Update pom.xml java.version property from 21 to 25
  - **Changes to Make**: Update `<java.version>21</java.version>` to `<java.version>25</java.version>` in pom.xml
  - **Verification**: Command: `./mvnw clean test-compile -q` / JDK: Java 25 / Expected Result: Compilation SUCCESS

- **Step 4: Final Validation**
  - **Rationale**: Verify all goals met - full compilation and test suite passes with Java 25
  - **Changes to Make**: (No additional code changes - verify Step 3 is correct)
  - **Verification**: Command: `./mvnw clean verify -q` / JDK: Java 25 / Expected Result: BUILD SUCCESS, all tests pass (≥ baseline pass rate)
