# Upgrade Plan: moneymanager (20260602075657)

- **Generated**: June 2, 2026 at 07:56:57 UTC
- **HEAD Branch**: modernize/java-20260602155320
- **HEAD Commit ID**: (current working tree)

## Available Tools

**JDKs**

- JDK 1.8.0_202: `C:\Program Files\Java\jdk1.8.0_202\bin` (not used for this upgrade)
- JDK 11.0.12: `C:\Program Files\Microsoft\jdk-11.0.12.7-hotspot\bin` (not used for this upgrade)
- JDK 22: `C:\Program Files\Java\jdk-22\bin` (available for reference)
- JDK 25: **<TO_BE_INSTALLED>** (required by upgrade steps 2+)

**Build Tools**

- Maven Wrapper: 3.9.11 (via mvnw, meets requirements for Java 25)

## Guidelines

> Note: This upgrade targets Java 25 (latest LTS as of June 2026). Spring Boot 3.5.7 is already compatible with Java 25. No major breaking changes expected.

## Options

- Working branch: modernize/java-20260602155320
- Run tests before and after the upgrade: true

## Upgrade Goals

- **Java**: 21 → 25 (latest LTS version)

## Technology Stack

| Technology/Dependency | Current             | Min Compatible | Why Incompatible or Notes             |
| --------------------- | ------------------- | -------------- | ------------------------------------- |
| Java                  | 21                  | 25             | User requested latest LTS             |
| Spring Boot           | 3.5.7               | 3.5.7          | Already compatible with Java 21-25    |
| Spring Framework      | 6.2.x (via SB 3.5)  | 6.2.x          | Compatible with Java 21-25            |
| Maven (wrapper)       | 3.9.11              | 3.9.0+         | Meets Java 25 requirements            |
| jakarta.servlet       | 6.x (via SB 3.5)    | 6.x            | Compatible                            |
| Lombok                | Latest (via SB 3.5) | 1.18.20+       | Compatible with Java 25               |
| MySQL Connector/J     | Latest (via SB 3.5) | 8.0+           | Compatible with Java 25               |
| PostgreSQL Driver     | Latest (via SB 3.5) | 42.x           | Compatible with Java 25               |
| JJWT                  | 0.11.5              | 0.11.5         | Already compatible, no upgrade needed |
| Apache POI            | 5.2.5               | 5.2.5          | Already compatible with Java 25       |

## Derived Upgrades

No additional framework upgrades are required. Spring Boot 3.5.7 already supports Java 25 without modifications.

## Impact Analysis

### Dependency Changes

No pom.xml dependency version changes required. Spring Boot 3.5.7 and all transitive dependencies are compatible with Java 25.

### Source Code Changes

No source code changes are required. Java 25 is a binary-compatible LTS release with no breaking changes for standard Java APIs used in this project.

**Verification Rationale**: The codebase uses:

- Standard Spring Boot APIs (stable across major versions)
- JPA/Hibernate (compatible with Java 25)
- Spring Security (compatible with Java 25)
- Standard servlet APIs (compatible with Java 25)
- JWT library (0.11.5, fully compatible with Java 25)
- Apache POI for Excel (5.2.5, fully compatible with Java 25)

No internal JDK APIs, reflection exploits, or removed modules detected.

### Configuration Changes

No application.properties or application.yml changes required. Java 25 does not introduce incompatible property name changes.

### CI/CD Changes

Check and update if present:

- Dockerfile: Ensure JDK base image matches Java 25
- CI/CD workflows (.github/workflows): Update JDK version references from 21 to 25

### Risks & Warnings

- **Maven Wrapper Verification**: Verify that `mvnw` script and `.mvn/wrapper/` configuration work correctly with Java 25. If issues occur, manually run Maven 3.9.11 instead of the wrapper.
- **Module System**: Java 25 enforces stronger encapsulation. If any code attempts to use `setAccessible(true)` on java.base internal classes, it will fail at runtime. However, no such code was detected in this project.
- **Serialization Format**: If the application serializes objects to disk/database, Java 25 may use different serialization formats. Existing serialized objects may not deserialize correctly. Mitigation: Test with existing data or create a data migration strategy if needed.

## Upgrade Steps

- **Step 1: Setup Environment**
  - **Rationale**: Install Java 25 (required by all subsequent upgrade steps)
  - **Changes to Make**: Install JDK 25 from adoptium.net or Eclipse Foundation
  - **Verification**: `java -version` outputs "java 25" or "25.x.x"

- **Step 2: Setup Baseline**
  - **Rationale**: Establish baseline test pass rate with Java 21 before upgrading to Java 25
  - **Changes to Make**: None (compilation and test execution only)
  - **Verification**: `mvnw clean test-compile && mvnw clean test -q` with Java 21 JDK. Document test pass rate.

- **Step 3: Update pom.xml Java Version**
  - **Rationale**: Configure Maven/compiler to target Java 25
  - **Changes to Make**: Update `<java.version>25</java.version>` in pom.xml
  - **Verification**: `mvnw clean test-compile -q` with Java 25 JDK. Compilation must succeed.

- **Step 4: Update CI/CD Configuration**
  - **Rationale**: Ensure CI/CD pipelines use Java 25 for build/test
  - **Changes to Make**: Update Dockerfile and any CI/CD workflow files with Java 25 image/version references
  - **Verification**: Verify files contain Java 25 references (no build/test execution needed)

- **Step 5: Final Validation**
  - **Rationale**: Verify entire project compiles and all tests pass with Java 25
  - **Changes to Make**: None (verification only)
  - **Verification**: `mvnw clean test-compile -q && mvnw clean test -q` with Java 25. Require 100% test pass rate. Fix all failures immediately.

---

**Notes**:

- Spring Boot 3.5.7 is already the latest in the 3.x line and fully compatible with Java 25.
- No dependency version upgrades are needed for this Java 21 → 25 upgrade.
- All source code is compatible; no API migration required.
- The Maven wrapper (3.9.11) is fully compatible with Java 25.
