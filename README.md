# AIRSPACE — architecture and implementation specification

**Version:** 1.0 | **Status:** proposed engineering baseline | **Purpose:** learning, not operational aviation

AIRSPACE is a Kotlin/JVM, Spring Boot, Kafka-based concurrent air traffic **simulator** with an interactive traditional radar. It supports autonomous and manual simulated towers, random and scheduled flights, and eventually fictional and real airport geography, read-only flight observations and worldwide simulated airspace.

## Start here

1. Extract this folder into the root of your new Git repository. Keep `CLAUDE.md` at the root.
2. Ask Claude to read `CLAUDE.md`, this README, and `docs/implementation/roadmap.md`.
3. Begin with task `P0-01` in the roadmap. Work one task at a time; review tests and diffs before moving on.
4. Review proposed ADRs before marking them Accepted. Do not treat all future features as MVP scope.

Suggested first prompt:

> Read CLAUDE.md, README.md, docs/requirements/scope.md, docs/architecture/system-design.md, docs/adr/README.md and docs/implementation/roadmap.md. Inspect the repository, then propose a small implementation plan for P0-01 only. Identify assumptions, planned files and acceptance tests. Do not implement subsequent tasks. Ask me to approve your plan before editing.

## Developer setup

### Prerequisites

| Tool | Needed for | Notes |
|---|---|---|
| JDK 17+ on `JAVA_HOME` | Running Gradle | Any JDK 17–27 can launch the wrapper. |
| JDK 21+ installed | Compiling and tests (toolchain) | Gradle auto-detects installed JDKs; nothing is downloaded. Check with `./gradlew javaToolchains`. |
| Docker | Integration tests and local Kafka only | Not needed for `./gradlew build`. |
| Git | Clone | `.gitattributes` keeps `gradlew` and `*.sh` LF so they run on Linux/macOS. |

No other installs: the Gradle wrapper (9.9.3, checksum-pinned) downloads Gradle itself.

### Commands

```bash
git clone <repo-url> && cd <repo>

./gradlew build                                         # compile + unit tests; no Docker, no Kafka
./gradlew :apps:simulation-service:integrationTest      # Kafka round-trip via Testcontainers; needs Docker running

docker compose up -d          # local Kafka on 127.0.0.1:9092 + creates topics from infrastructure/kafka/topics.txt
docker compose ps             # kafka healthy; kafka-init exited 0
docker compose down -v        # stop and discard all local Kafka data

./gradlew :apps:simulation-service:bootRun              # app on http://127.0.0.1:8081
curl http://127.0.0.1:8081/actuator/health              # "status":"UP" (details hidden)
```

On Windows use `gradlew.bat` (or `./gradlew` from Git Bash). CI (`.github/workflows/ci.yml`) runs the same two Gradle commands as separate jobs: `build` and `integration`.

### Troubleshooting

- **`JAVA_HOME is set to an invalid directory`**: point `JAVA_HOME` at an installed JDK 17+ and restart the terminal/IDE.
- **`No matching toolchains found for requested specification: {languageVersion=21}`**: install a JDK 21+; `./gradlew javaToolchains` lists what Gradle sees.
- **Integration tests fail with `Could not find a valid Docker environment`**: start Docker; plain `./gradlew build` does not need it.
- **IntelliJ**: open/link the root `settings.gradle.kts`, never a module build file.
- **Git Bash + `docker compose exec`**: prefix with `MSYS_NO_PATHCONV=1` so container paths are not rewritten.

## Documentation map

| File | Purpose |
|---|---|
| `CLAUDE.md` | Persistent project instructions for the coding assistant |
| `docs/requirements/scope.md` | Agreed scope, exclusions, roles and release boundaries |
| `docs/requirements/functional.md` | Traceable functional requirements |
| `docs/requirements/non-functional.md` | Quality targets and invariants |
| `docs/architecture/system-design.md` | C4-style system boundaries, deployment and data flow |
| `docs/architecture/domain-model.md` | Domain types, state transitions and ownership |
| `docs/architecture/concurrency.md` | Threading, mailbox, scheduling and experiments |
| `docs/architecture/simulation-clock.md` | Time, reproducibility and lifecycle |
| `docs/architecture/messaging.md` | Kafka topics, delivery and envelope contracts |
| `docs/architecture/event-catalogue.md` | Command/event payloads and workflows |
| `docs/architecture/tower-airport.md` | Simulated decisions, queues and authority |
| `docs/architecture/conflict-airspace.md` | Toy spatial model and computational workload |
| `docs/architecture/state-recovery.md` | State, replay, consistency and failure policy |
| `docs/architecture/radar.md` | WebSocket contract and radar UI |
| `docs/architecture/external-data.md` | Observation mode, weather and airport adapters |
| `docs/architecture/security-observability.md` | Isolation, metrics and operations |
| `docs/architecture/repository.md` | Gradle layout and stack |
| `docs/adr/README.md` | Decision register and individual ADR files |
| `docs/implementation/roadmap.md` | Ordered engineering tickets with completion criteria |
| `docs/implementation/claude-workflow.md` | Copyable prompts and review workflow |
| `docs/testing/test-strategy.md` | Correctness, integration, concurrency and load tests |
| `docs/testing/benchmark-plan.md` | Repeatable performance experiments |
| `docs/implementation/progress.md` | Working record of completed tasks and evidence |

## Important interpretation

These are specifications, not runnable code. No dependencies have been installed, no architecture has been benchmarked, and no aviation model is validated. The working name AIRSPACE, three initial deployables, JVM 21, React/Canvas, topic names, capacities and specific algorithms are proposed defaults. The user's confirmed choices are listed in scope.md. Earlier discussion suggested six services; this package deliberately begins with three deployable applications and retains modular boundaries for later extraction.

Do not connect to real aircraft, operational air traffic control systems, or avionics. Real observations remain read-only, separately identified and isolated from simulation commands.
