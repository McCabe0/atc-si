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

Bootstrap: check installed JDK/Gradle/Docker; select compatible supported dependency versions from official documentation at implementation time; pin Gradle wrapper, toolchain, version catalog and Docker image tags; no floating latest in reproducible setup. Use CI for build/tests, separately run Docker integration tests. Keep domain dependency graph acyclic; apps wire adapters, domain modules never depend on app or Kafka/Spring. Share only wire contracts and carefully justified small values, not mutable state. Do not create empty services for all future capabilities.
