# Implementation progress

This file is the durable handoff between coding sessions.

| Ticket | Status | Evidence / notes |
|---|---|---|
| P0-01 | Done | Gradle 9.9.3 wrapper (checksum-pinned), JDK 21 toolchain, version catalog, `:modules:aircraft-domain` with isolation test: 3 tests, 0 failures |
| P0-02 | Next | Minimal simulation Spring Boot app and domain wiring |

## Session log

### 2026-12-08 / P0-01 / branch `p0-01-bootstrap`
- **Requirements and ADRs referenced:** scope.md, system-design.md, repository.md; ADR-001, 021, 022, 030.
- **Changes made:**
  - Baseline docs commit `1e6fc26` on `main` (before any code).
  - `.gitattributes` (LF for `gradlew`/`*.sh`, CRLF for `*.bat`, jar binary).
  - `settings.gradle.kts` (central repositories, `FAIL_ON_PROJECT_REPOS`, one included module), root `build.gradle.kts` (plugin declared `apply false`), `gradle.properties`, `gradle/libs.versions.toml`.
  - Gradle wrapper 9.9.3 generated from a distribution whose SHA-256 matched the official checksum; `distributionSha256Sum` pinned.
  - `modules/aircraft-domain/build.gradle.kts`: Kotlin JVM, toolchain from catalog, `allWarningsAsErrors`, JUnit 6 BOM + launcher. No production code (P1-01 scope).
  - `DomainModuleIsolationTest` (written by owner): Spring and Kafka classes absent from test runtime classpath; runtime JDK `>= 21`.
  - Pinned versions recorded in `docs/architecture/repository.md`.
- **Tests and exact results:**
  - `gradlew --version` → Gradle 9.9.3, launcher JVM 17.0.21.1.
  - `gradlew clean build projects javaToolchains` → BUILD SUCCESSFUL; one subproject `:modules:aircraft-domain`; Corretto 21.0.6 detected.
  - `gradlew :modules:aircraft-domain:dependencies --configuration runtimeClasspath` → only `kotlin-stdlib:2.4.21` (+ `annotations:13.0`).
  - `gradlew :modules:aircraft-domain:test` → 3 tests, 0 failures, 0 errors.
  - Mutation check: toolchain temporarily set to 17 → JDK test failed as expected; restored to 21 → green.
- **Unverified assumptions / limitations:**
  - JDK test uses Kotlin `assert` (relies on `-ea`, enabled by Gradle's test task by default) and accepts any JDK ≥ 21 by owner decision.
  - Isolation test probes two specific classes only; it does not enforce the full dependency graph.
  - Toolchain auto-detection relies on a locally installed JDK 21; CI provisioning is decided in P0-04.
  - Environment fixes outside the repo: user `JAVA_HOME` changed to `C:\Program Files\Java\latest\jdk-17` (previous path no longer existed); IntelliJ re-linked to the root Gradle project.
- **Decisions made:** owner accepted ADR-001, 021, 022 and 030 on 2026-12-08.
- **Next ticket:** P0-02.

## Session log template
- Date / ticket / branch:
- Requirements and ADRs referenced:
- Changes made:
- Tests and exact results:
- Unverified assumptions / blockers:
- Decisions requiring owner review:
- Next ticket:
