# Repository structure and technology choices

ADR-021, 022, 030. Proposed Gradle multi-module monorepo. Create modules only as tasks require them.

```text
airspace/
  CLAUDE.md
  README.md
  docs/                         # this documentation set
  apps/
    simulation-service/
    air-traffic-service/
    radar-gateway/
  modules/
    aircraft-domain/
    aircraft-engine/
    simulation-clock/
    scenario-engine/
    concurrency-engine/
    airspace-domain/
    conflict-engine/
    airport-domain/
    tower-domain/
    weather-domain/
    event-contracts/
  adapters/
    kafka-adapter/
    flight-data-adapter/        # V2
    weather-data-adapter/       # V2
  frontend/radar-dashboard/
  benchmarks/                  # JMH later
  tests/integration/           # cross-service scenarios
  infrastructure/{kafka,prometheus,grafana}/
  gradle/libs.versions.toml
  gradlew, gradlew.bat, gradle/wrapper/
  settings.gradle.kts
  build.gradle.kts
  docker-compose.yml
  .github/workflows/
```

Stack: Kotlin, proposed JDK 21, Spring Boot/Spring Kafka, Gradle Kotlin DSL, JSON initially, Docker Compose, JUnit 5/Kotest, Testcontainers, React/TypeScript/Canvas, WebSocket. Later Kotlin coroutines, Java virtual threads, Kafka Streams if justified, Avro/Protobuf, JMH/JCStress/k6, Micrometer/Prometheus/Grafana/OpenTelemetry/JFR, Toxiproxy, Structurizr DSL, Kubernetes only after scaling evidence. No JPA, generic CRUD scaffolding or relational database for MVP.

## Pinned versions (P0-01, checked 2026-12-08)

| Component | Version | Where pinned | Source / rationale |
|---|---|---|---|
| Gradle wrapper | 9.9.3 | `gradle/wrapper/gradle-wrapper.properties` (with `distributionSha256Sum` `4f2135b7…cd2b1e4b`) | services.gradle.org current release; checksum matched official `.sha256`. Runs on JVM 17–27. |
| JDK toolchain | 21 | `gradle/libs.versions.toml` → `jvmToolchain` | Project baseline. Policy agreed by owner: JDK 21 **or newer** is acceptable; tests assert `>= 21`. JDK 25 is installed locally; revisit at P4-04 (virtual-thread pinning, JEP 491). |
| Kotlin Gradle plugin | 2.4.21 | `libs.versions.toml` | Embedded Kotlin of Gradle 9.9; Gradle is tested through 2.5.0-Beta1, so 2.5.0 (released 2026-12-02) deferred. Spring Boot requires ≥ 2.2.x and aligns to the plugin version. |
| JUnit BOM | 6.1.3 | `libs.versions.toml` | Latest GA (6.2.0-M1 is a milestone). Spring Boot 4.2 defaults to JUnit 6. |
| Kafka broker image (P0-03) | `apache/kafka:4.4.0@sha256:833b867a…f777e0f` | `docker-compose.yml` (tag + digest); tag only in `KafkaRoundTripIntegrationTest` | Official image, KRaft single node; matches `kafka-clients` from the Boot BOM. |
| Spring Kafka / kafka-clients (P0-03) | 4.2.0 / 4.4.0 | Boot BOM (`spring-boot-starter-kafka`) | Versions not overridden. |
| Testcontainers (P0-03) | 2.0.5 | Boot BOM imports `testcontainers-bom` | Docker tests tagged `integration`, run via `gradlew integrationTest` only. |
| GitHub Actions (P0-04) | checkout v7.0.1 `3d3c42e5…`, setup-java v6.3.0 `d1374f8a…`, gradle/actions/setup-gradle v6.4.1 `8da46b53…`, upload-artifact v7.0.2 `cf430e03…` | `.github/workflows/ci.yml` (full commit SHA + version comment) | Tag SHAs resolved via `git ls-remote` on 2026-12-08. setup-gradle validates the wrapper jar checksum. |
| Spring Boot | 4.2.0 | `libs.versions.toml` (plugin); starters versioned by the Boot BOM via `platform(SpringBootPlugin.BOM_COORDINATES)` in apps (P0-02) | Supports Java 17–27 and Gradle 8.14+/9.x. |

Gradle runs on the developer's `JAVA_HOME` (JDK 17+); compilation and tests run on the toolchain JDK, auto-detected (no foojay auto-provisioning). In CI (P0-04) `actions/setup-java` installs Temurin 21, which both runs Gradle and is detected as the toolchain, so auto-provisioning is still not needed. IDE: link/open the root `settings.gradle.kts`, never a module build file.

Bootstrap: check installed JDK/Gradle/Docker; select compatible supported dependency versions from official documentation at implementation time; pin Gradle wrapper, toolchain, version catalog and Docker image tags; no floating latest in reproducible setup. Use CI for build/tests, separately run Docker integration tests. Keep domain dependency graph acyclic; apps wire adapters, domain modules never depend on app or Kafka/Spring. Share only wire contracts and carefully justified small values, not mutable state. Do not create empty services for all future capabilities.
