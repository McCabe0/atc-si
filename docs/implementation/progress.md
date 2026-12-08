# Implementation progress

This file is the durable handoff between coding sessions.

| Ticket | Status | Evidence / notes |
|---|---|---|
| P0-01 | Done | Gradle 9.9.3 wrapper (checksum-pinned), JDK 21 toolchain, version catalog, `:modules:aircraft-domain` with isolation test: 3 tests, 0 failures |
| P0-02 | Done | `:apps:simulation-service` on Spring Boot 4.2.0; health test 2 tests, 0 failures; domain runtime classpath Spring-free; local `/actuator/health` UP |
| P0-03 | Next | Local Kafka Compose and minimal Spring Kafka adapter |

## Session log

### 2026-12-08 / P0-01 / branch `p0-01-bootstrap`
- **Requirements and ADRs referenced:** scope.md, system-design.md, repository.md; ADR-001, 021, 022, 030.
- **Changes made:**
  - Baseline docs commit `6bc0f6a` on `main` (before any code).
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

### 2026-12-08 / P0-02 / branch `p0-02-simulation-service`
- **Requirements and ADRs referenced:** roadmap.md P0-02; ADR-002, 021, 022, 030; security-observability.md (local-only binding).
- **Changes made:**
  - Version catalog: Spring Boot plugin `4.2.0`, `kotlin-spring` plugin; webmvc, actuator, webmvc-test starters and `kotlin-reflect` versioned by the Boot BOM (imported as a Gradle `platform`).
  - Root build declares Boot and kotlin-spring plugins `apply false`; `settings.gradle.kts` includes `:apps:simulation-service`.
  - `apps/simulation-service`: `SimulationServiceApplication` (`@SpringBootApplication` + `runApplication`), depends on `:modules:aircraft-domain`; `application.yaml` binds `127.0.0.1:8081`, virtual threads disabled, actuator exposure limited to `health` with details hidden.
  - `HealthEndpointTest` (RANDOM_PORT + `RestTestClient`): health returns 200/`UP`; `/actuator/env` returns 404.
  - Corrected baseline docs commit hash in the P0-01 entry (`6bc0f6a`).
- **Tests and exact results:**
  - `gradlew clean build` → BUILD SUCCESSFUL; `HealthEndpointTest` 2 tests, 0 failures; `DomainModuleIsolationTest` 3 tests, 0 failures.
  - `gradlew :modules:aircraft-domain:dependencies --configuration runtimeClasspath` → only `kotlin-stdlib:2.4.21`.
  - Manual run (`java -jar` boot jar, Corretto 21.0.6): started in ~3.2 s on 8081; `GET /actuator/health` → 200 `{"status":"UP"}`; `GET /actuator/env` → 404.
- **Unverified assumptions / limitations:**
  - Domain isolation is checked via the dependency report and the P0-01 classpath probe, not an enforced architecture rule.
  - No domain code is wired yet (P1-01 has none to wire); the app depends on the module only to fix dependency direction.
  - Environment: IDE/session had a stale `JAVA_HOME` (`C:\Program Files\Java\jdk-17`); IntelliJ `.idea/gradle.xml` relinked to the root build. Restart IntelliJ to pick up the user `JAVA_HOME`.
- **Decisions requiring owner review:** none.
- **Next ticket:** P0-03.

## Session log template
- Date / ticket / branch:
- Requirements and ADRs referenced:
- Changes made:
- Tests and exact results:
- Unverified assumptions / blockers:
- Decisions requiring owner review:
- Next ticket:
