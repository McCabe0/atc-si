# Implementation progress

This file is the durable handoff between coding sessions.

| Ticket | Status | Evidence / notes |
|---|---|---|
| P0-01 | Done | Gradle 9.9.3 wrapper (checksum-pinned), JDK 21 toolchain, version catalog, `:modules:aircraft-domain` with isolation test: 3 tests, 0 failures |
| P0-02 | Done | `:apps:simulation-service` on Spring Boot 4.2.0; health test 2 tests, 0 failures; domain runtime classpath Spring-free; local `/actuator/health` UP |
| P0-03 | Done | Compose KRaft broker + declared-topic provisioning; `KafkaRecordPublisher`; Testcontainers round trip `integrationTest` 2 tests, 0 failures |
| P0-04 | Done | GitHub Actions `build` + `integration` jobs green on first run; developer setup in README; fresh clone build + integration tests green; LF fix for container-mounted files |
| P1-01 | Done | Typed IDs, units, `AircraftState` invariants, pure `AircraftReducer` (ADR-004); 30 domain tests green; owner accepted 2026-12-08; merged to `main` (PR #3) |
| P1-02 | Done | `simulation-clock` module: session lifecycle + manual clock; per-tick movement, `STALE_TICK` / `WRONG_SESSION` in `AircraftReducer`; 59 domain tests green; owner accepted 2026-12-09; merged to `main` (PR #4, `41e6598`) |
| P1-03 | In review | `scenario-engine`: `RegisterAircraft`, validated `ScenarioFixture` + SHA-256 digest, seeded `RandomScenario` (one stream per aircraft), named `Fixtures`; 54 module tests green; golden digest seed 42 pinned |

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

### 2026-12-08 / P0-03 / branch `p0-03-local-kafka`
- **Requirements and ADRs referenced:** roadmap.md P0-03; messaging.md; ADR-003 (still Proposed), ADR-018; security-observability.md; test-strategy.md.
- **Owner decisions:** owner writes the round-trip test bodies; provision only `sim.aircraft.telemetry.v1` (3 partitions) now, ADR-003 acceptance deferred; adapter lives in `simulation-service` (`adapters.kafka` package) until a second app needs it.
- **Changes made:**
  - `docker-compose.yml`: single-node KRaft `apache/kafka:4.4.0` pinned by digest, `127.0.0.1:9092` only, HOST/INTERNAL listeners, auto-create disabled, healthcheck; one-shot `kafka-init` creates topics from `infrastructure/kafka/topics.txt` via `create-topics.sh`.
  - `KafkaRecordPublisher` + `PublishedRecord`: send and block for broker confirmation with a timeout.
  - `application.yaml`: bootstrap from `AIRSPACE_KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`), `acks=all`, idempotence on, auto-commit off, listener ack-mode `record`.
  - Gradle: Kafka starter, Testcontainers deps; `test` excludes tag `integration`; new `integrationTest` task (not wired into `check`; CI decision is P0-04).
  - `KafkaRoundTripIntegrationTest`: container, `@ServiceConnection`, explicit topic creation.
    - Round trip: confirmed partition in range and offset >= 0; consumed record matches key, value, partition and offset of the broker confirmation (no hard-coded partition/offset, since keys are random).
    - Same key: 10 sends with one key land on exactly one partition, offsets strictly increasing in send order.
    - `consumeFirstMatching`: fresh group per call, `earliest`, auto-commit off, closed via `use {}`, bounded 10 s deadline polling at 250 ms, `fail` on timeout. No sleeps.
- **Tests and exact results:**
  - `docker compose up -d --wait kafka` → healthy; `docker compose up kafka-init` → created topic, 3 partitions, exit 0; re-run → exit 0 (idempotent). `docker compose ps` → `127.0.0.1:9092->9092/tcp`.
  - Producing to `undeclared.topic` → `UNKNOWN_TOPIC_OR_PARTITION`; topic list still only `sim.aircraft.telemetry.v1`.
  - Before stubbing, the full round-trip test passed: `integrationTest` 2 tests, 0 failures (round trip; same key → same partition). Reference copy kept outside the repo.
  - With Compose stopped and no containers: `gradlew :apps:simulation-service:test --rerun` → 2 tests, 0 failures (unit tests need no Kafka or Docker).
  - Final: `gradlew build :apps:simulation-service:integrationTest --rerun` → BUILD SUCCESSFUL; `KafkaRoundTripIntegrationTest` 2 tests, 0 failures; `HealthEndpointTest` 2 tests, 0 failures; `DomainModuleIsolationTest` 3 tests, 0 failures.
- **Unverified / limitations:**
  - Host-side client against the Compose broker (`localhost:9092` advertised listener) not exercised end to end; only port binding and in-container clients checked.
  - Image tag is duplicated between Compose and the test (comment says keep in step).
  - Gradle from Git Bash needs `MSYS_NO_PATHCONV=1` for `docker compose exec` paths.
  - Same-key test shows per-key placement only while the partition count is fixed; adding partitions remaps keys (to be covered by ADR-003).
- **Decisions requiring owner review:** ADR-003 remains Proposed.
- **Next ticket:** P0-04.

### 2026-12-08 / P0-04 / branch `p0-04-ci`
- **Requirements and ADRs referenced:** roadmap.md P0-04; repository.md (CI layout, toolchain note); ADR-022 (fresh clone build); test-strategy.md.
- **Setup:** local `main` fast-forwarded to P0-03 (`3a12849`); branch `p0-04-ci` from it.
- **Changes made:**
  - `.github/workflows/ci.yml`: on push and PR; `contents: read`; jobs `build` (`./gradlew build`) and `integration` (`docker version`, then `./gradlew :apps:simulation-service:integrationTest`); Temurin 21 via setup-java; setup-gradle with wrapper validation; test reports uploaded on failure; actions pinned to commit SHAs; superseded runs cancelled.
  - `README.md`: "Developer setup": prerequisites, commands (build, integration tests, Compose, bootRun, health), troubleshooting.
  - `.gitattributes`: `infrastructure/** text eol=lf` (bug fix, see below).
  - `repository.md`: action pins; CI toolchain decision (setup-java, still no auto-provisioning).
- **Bug found by the fresh-clone check:** after the `main` fast-forward, Git (Windows, `text=auto`) checked out `infrastructure/kafka/topics.txt` with CRLF; `kafka-init` read partitions as `3\r` and exited 1 (`Cannot parse argument '3' of option partitions`). P0-03 passed only because the original file was LF. Fixed with the LF rule; files re-checked out as LF.
- **Tests and exact results:**
  - Fresh `git clone` of `3a12849` into a temp dir: `./gradlew build :apps:simulation-service:integrationTest` → BUILD SUCCESSFUL; `DomainModuleIsolationTest` 3/0 failures, `HealthEndpointTest` 2/0, `KafkaRoundTripIntegrationTest` 2/0. `gradlew` checked out executable.
  - README commands: `docker compose up -d --wait kafka` → healthy; `kafka-init` → exit 1 before fix, exit 0 after (and 0 again on re-run, 3 partitions); `./gradlew :apps:simulation-service:bootRun` → started in ~2.1 s; `GET /actuator/health` → `{"groups":["liveness","readiness"],"status":"UP"}`; `docker compose down -v` → clean.
  - `validate-wrappers` input confirmed in setup-gradle `action.yml` at the pinned SHA.
- **Unverified / limitations:**
  - No YAML/actionlint check was run locally (tools not installed); the workflow was validated by its first GitHub run instead.
  - CI integration tests use Testcontainers on GitHub-hosted Ubuntu; Compose itself is not exercised in CI.
  - Local fresh clone was Windows only; Linux checkout is exercised by CI (green).
  - `bootRun` with Compose up does not exercise a host Kafka client (the app does not publish on startup); P0-03 limitation unchanged.
- **CI evidence:** remote `origin` = `github.com/McCabe0/atc-si` (private); pushed `main` and `p0-04-ci`; first workflow run on `p0-04-ci` (commit `da5fbc3`): `Build and unit tests` and `Kafka integration tests (Docker)` both passed (reported by owner from the GitHub UI; run status not readable from this machine without `gh`).
- **Decisions requiring owner review:** ADR-003 still Proposed.
- **Next ticket:** P1-01.

### 2026-12-08 / P1-01 / branch `p1-01-aircraft-domain`
- **Requirements and ADRs referenced:** roadmap.md P1-01; ACR-002, ACR-004; ADR-004, ADR-021; domain-model.md; test-strategy.md.
- **Owner decisions:** ADR-004 accepted (2026-12-08); rejections are returned as `TransitionResult.Rejected(reason)`, not thrown; a new aircraft starts at version 0; ground rule is one-way (PARKED/TAXIING/LANDED ⇒ altitude 0, other phases any altitude); callsign format 3 uppercase letters + 3 digits; `AircraftId` ≤ 20 chars of `[A-Za-z0-9-]`.
- **Who wrote what:** owner wrote identifier, Position/Velocity/LogicalTick validation, the version check and the first reducer branches, plus the identifier/callsign/blank-ID tests; Claude scaffolded types, fixed review findings on request (Callsign/AircraftId `require`, inverted ground check, `else ->` syntax, BeginDescent edge), wrote `advance`/`rejected`, the remaining 9 reducer branches and the Position/Velocity/tick/state/reducer tests at the owner's request.
- **Changes made:**
  - `modules/aircraft-domain`, package `dev.airspace.aircraft`: `Identifiers.kt`, `Units.kt` (axis/heading convention), `AircraftPhase.kt`, `AircraftState.kt` (invariants: version ≥ 0; request pending ⇔ AWAITING_*; ground phase ⇒ altitude 0), `AircraftInput.kt` (11 sealed inputs), `AircraftEffect.kt`, `AircraftReducer.kt` (exhaustive `when` over inputs, no `else`; permission checks phase before request ID; Touchdown sets altitude 0).
  - Tests: `UnitsAndIdentifiersTest` (8), `AircraftStateTest` (6), `AircraftReducerTest` (13: every legal edge; exhaustive phase × input rejection; hold effects; permission match/mismatch; duplicate permission; version/tick; touchdown altitude; LANDED terminal; determinism; full sequence with go-around). A compile-time `when` guard forces a sample for every new input type.
  - `domain-model.md`: transition table (trigger/guard/effect), snapshot invariant, axis/heading convention. ADR-004 and register marked Accepted.
- **Tests and exact results:**
  - `gradlew :modules:aircraft-domain:test --rerun` → `AircraftReducerTest` 13/0 failures, `AircraftStateTest` 6/0, `UnitsAndIdentifiersTest` 8/0, `DomainModuleIsolationTest` 3/0.
  - Mutation check: LiftOff temporarily allowed from PARKED → 2 reducer tests failed (exhaustive rejection, version); restored → green.
  - `gradlew build` → BUILD SUCCESSFUL, no warnings. Domain runtime classpath still only `kotlin-stdlib:2.4.21`.
- **Unverified / limitations:**
  - Tick ordering (older tick than `lastTick`) is not checked; P1-02 scope.
  - Altitude/phase coupling beyond the one-way ground rule deferred to movement (P1-02/P1-05).
  - ID uniqueness is not enforced by the types; suggested scheme (session UUID, `AC-0001`, `<aircraft>-R<n>`) not yet written into docs.
- **Status:** owner marked Done 2026-12-08. Committed `d0a4d22`, pushed `p1-01-aircraft-domain`; PR opened by owner and merged as PR #3 (`2628fec`). CI result not observed from this machine (private repo, no `gh`). P1-02 branched from this branch.
- **Next ticket:** P1-02.

### 2026-12-09 / P1-02 / branch `p1-02-clock-session`
- **Requirements and ADRs referenced:** roadmap.md P1-02; SIM-001, SIM-002; INV-007, INV-008; ADR-009 (accepted 2026-12-08), ADR-004, ADR-021; simulation-clock.md; domain-model.md; test-strategy.md.
- **Owner decisions:** ADR-009 accepted; any input with `tick < lastTick` is `STALE_TICK` (same tick allowed); `TickElapsed` must be strictly newer than `lastTick`, so an aircraft created at tick N first moves on tick N+1 (session keeps issuing tick 0 first); altitude clamped at 0.
- **Who wrote what:** Claude scaffolded the API (2026-12-08), then on the owner's request (2026-12-09) wrote the production code and all tests.
- **Changes made:**
  - New `modules/simulation-clock` (`dev.airspace.clock`): `SimulationId`, `LogicalTick` moved from aircraft-domain; `Tick` (duration > 0); `SimulationSession` + `SessionReducer` (lifecycle table in simulation-clock.md, manual `AdvanceTick`); isolation test. `aircraft-domain` now depends on it.
  - `aircraft-domain`: `Motion.advance`; `AircraftInput.TickElapsed`; reducer rejects older inputs (`STALE_TICK`) before the phase table, and `TickElapsed` checks session (`WRONG_SESSION`), strict ordering, LANDED; ground phases stay at altitude 0; pending request kept.
  - Docs: domain-model.md (TickElapsed row, tick ordering, movement formula); simulation-clock.md (implemented lifecycle table).
- **Tests and exact results:**
  - `gradlew :modules:simulation-clock:test :modules:aircraft-domain:test --rerun` → `SessionReducerTest` 11/0 failures, `ClockModuleIsolationTest` 3/0, `AircraftReducerTest` 22/0, `MotionTest` 6/0, `AircraftStateTest` 6/0, `UnitsAndIdentifiersTest` 8/0, `DomainModuleIsolationTest` 3/0 (59 total).
  - Mutation check: duplicate `TickElapsed` allowed (`<=` → `<`) → 2 reducer tests failed; restored → green.
  - `gradlew build` → exit 0.
- **Unverified / limitations:**
  - "Pause means no movement" is tested as the session refusing `AdvanceTick` plus the aircraft moving only for delivered ticks; no component yet connects the two (P1-04/P1-05).
  - Speed multiplier, lag and real-time scheduling not in scope (P1-05).
  - P1-01 PR merge / CI on this branch not observed from this machine.
- **Next ticket:** P1-03.

### 2026-12-09 / P1-03 / branch `p1-03-scenario-generator`
- **Requirements and ADRs referenced:** roadmap.md P1-03; ACR-001, ACR-008; SIM-004, SIM-005; NFR-009; ADR-026 (accepted 2026-12-09), ADR-021; simulation-clock.md; test-strategy.md. Ticket: `docs/implementation/tickets/P1-03-scenario-generator.md`.
- **Owner decisions:** ADR-026 accepted; population cap 999 (3-digit callsign numbers); a PARKED registration above altitude 0 fails at registration; `lastTick = spawnTick`.
- **Who wrote what:** Claude scaffolded the module and ticket; owner wrote P1-03a (`RegisterAircraft` checks and `toInitialState`); Claude wrote all tests, and the code for P1-03b–e at the owner's request.
- **Changes made:**
  - New `modules/scenario-engine` (`dev.airspace.scenario`): `RegisterAircraft`, `ScenarioFixture` (cap, uniqueness, stable order, `of()`, `digest()`), `ScenarioConfig` + `RandomScenario` (`java.util.SplittableRandom`, one stream per aircraft from seed xor index·golden gamma), `Fixtures` (two competing departures, crossing paths, mixed 100). Isolation test.
  - Ids/callsigns padded with `padStart` instead of `String.format` (default locale could change digits and break cross-machine digests).
  - Docs: ADR-026 Accepted; simulation-clock.md "Implemented (P1-03)"; ticket file; P1-01/P1-02 merge notes corrected.
- **Tests and exact results:**
  - `gradlew :modules:scenario-engine:test --rerun` → `RegisterAircraftTest` 7/0 failures, `ScenarioFixtureTest` 14/0, `ScenarioDigestTest` 7/0, `RandomScenarioTest` 18/0, `FixturesTest` 6/0, `ScenarioModuleIsolationTest` 2/0 (54 total).
  - Golden digest, default config population 50 / window 30 / departure share 0.4, seed 42: `8dc18b81dc25f7f3d76df0978546a859a5919779122b5c361f45b7f294394243` (stable across separate Gradle test runs).
  - Canonical-text digest pinned against an externally computed SHA-256 (`sha256sum`).
  - Mutation checks: swapping the x/y draw order → 1 failure (golden digest); stream ignoring the aircraft index → 4 failures; restored → green.
  - `gradlew build` → exit 0.
- **Unverified / limitations:**
  - Cross-machine digest equality only argued (fixed text, UTF-8, `\n`, locale-free padding, specified `SplittableRandom` algorithm); only one machine and JDK tested. CI (Linux) will run the golden test on push.
  - Arrivals have vertical speed 0; routes, aircraft types and weather fixtures not modelled.
  - Owner has not yet walked through the "can explain" items in the ticket.
- **Next ticket:** P1-04.

## Session log template
- Date / ticket / branch:
- Requirements and ADRs referenced:
- Changes made:
- Tests and exact results:
- Unverified assumptions / blockers:
- Decisions requiring owner review:
- Next ticket:
