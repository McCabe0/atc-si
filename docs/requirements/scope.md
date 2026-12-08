# Scope and product baseline

## Confirmed by the project owner
- Educational web application for practising advanced software engineering, not real aviation control.
- Kotlin, Spring, Kafka, explicit multithreading; no CRUD-centric business logic.
- Autonomous simulated aircraft; message-only aircraft/tower communication; track aircraft in air, arrivals, departures, simulated runway permissions, conflicts and weather communication.
- Autonomous and manual controller modes.
- Progressively increase aircraft realism; fictional and real-world airport environments; traditional ATC radar visualisation; worldwide airspace eventually; random and scheduled flights; simulation and live observation modes; build core logic and use infrastructure frameworks; advanced long-term project.

## Roles and use cases
- Controller: observe simulated traffic, select aircraft, respond to pending requests, switch mode, review messages and alerts.
- Observer: view radar and history; no ability to change state.
- Scenario operator: start, pause, resume, stop, change speed, choose seed and population; later inject faults and replay.
- Autonomous controller: software policy producing candidate simulated decisions, not a bypass of domain validation.

## Release boundaries
| Release | Scope |
|---|---|
| Prototype | Pure Kotlin aircraft movement, manual clock, platform-thread engine, synthetic fixtures |
| MVP | One fictional airport/runway, 100 simulated aircraft, random/scheduled generation, Kafka, auto/manual tower, radar, toy conflict alerts, synthetic weather, pause/resume |
| V2 | Recovery/replay, assisted mode, live read-only observations, real airport geography and weather, multiple runways, simulated faults, alternative concurrency engines |
| V3+ | Multiple simulated airports, independent sessions, sector ownership, handovers, distributed spatial computation, worldwide coordinate model, scaling |

## Explicit non-goals
Operational ATC, certified separation standards, real flight commands, avionics integrations, real-world flight clearances, full flight physics, production authentication in the local-only prototype, CRUD administration, global-scale infrastructure in MVP. No real aircraft may be represented as a controllable simulation identity. Any future import creates a new fictional identity without a live command path.

## Proposed defaults requiring review
Working name AIRSPACE; JVM 21; three Spring Boot deployables; React/TypeScript + Canvas; one logical clock; no relational database initially; bounded platform-thread engine first; deterministic local test harness; assisted mode V2; performance goals in non-functional.md. Exact dependency versions, external providers, budgets and final deployment targets remain undecided.
