# Architecture decision register

Agreed in principle = user confirmed the goal, not every implementation detail. Proposed = requires review before adoption. Deferred = no implementation until a later ADR review. Each ADR records a candidate decision; update status/date only after owner approval.

| ID | Decision | Status |
|---|---|---|
| ADR-001 | [Event-driven architecture](001-event-driven-architecture.md) | Accepted (2026-12-08) |
| ADR-002 | [Concurrent aircraft execution](002-concurrent-aircraft-execution.md) | Agreed in principle |
| ADR-003 | [Kafka topics and partitioning](003-kafka-topics-and-partitioning.md) | Proposed |
| ADR-004 | [Aircraft lifecycle state machine](004-aircraft-lifecycle-state-machine.md) | Accepted (2026-12-08) |
| ADR-005 | [Runway resource coordination](005-runway-resource-coordination.md) | Proposed |
| ADR-006 | [Event persistence and recovery](006-event-persistence-and-recovery.md) | Proposed |
| ADR-007 | [Controller operating modes](007-controller-operating-modes.md) | Agreed in principle |
| ADR-008 | [Aircraft communication protocol](008-aircraft-communication-protocol.md) | Proposed |
| ADR-009 | [Logical simulation clock](009-logical-simulation-clock.md) | Accepted (2026-12-08) |
| ADR-010 | [Toy conflict computation](010-toy-conflict-computation.md) | Proposed |
| ADR-011 | [Spatial partitioning](011-spatial-partitioning.md) | Proposed |
| ADR-012 | [Multiple airport coordination](012-multiple-airport-coordination.md) | Proposed |
| ADR-013 | [Real-time radar transport](013-real-time-radar-transport.md) | Proposed |
| ADR-014 | [External weather integration](014-external-weather-integration.md) | Proposed |
| ADR-015 | [Failure handling and resilience](015-failure-handling-and-resilience.md) | Proposed |
| ADR-016 | [Observability](016-observability.md) | Proposed |
| ADR-017 | [Testing and benchmarking](017-testing-and-benchmarking.md) | Proposed |
| ADR-018 | [Message delivery guarantees](018-message-delivery-guarantees.md) | Proposed |
| ADR-019 | [Backpressure and load shedding](019-backpressure-and-load-shedding.md) | Proposed |
| ADR-020 | [Simulation and observation isolation](020-simulation-and-observation-isolation.md) | Agreed in principle |
| ADR-021 | [Hexagonal architecture](021-hexagonal-architecture.md) | Accepted (2026-12-08) |
| ADR-022 | [Gradle multi-module monorepo](022-gradle-multi-module-monorepo.md) | Accepted (2026-12-08) |
| ADR-023 | [Interchangeable concurrency engines](023-interchangeable-concurrency-engines.md) | Proposed |
| ADR-024 | [Controller authority and state ownership](024-controller-authority-and-state-ownership.md) | Proposed |
| ADR-025 | [Event schema versioning](025-event-schema-versioning.md) | Proposed |
| ADR-026 | [Deterministic scenario generation](026-deterministic-scenario-generation.md) | Accepted (2026-12-09) |
| ADR-027 | [Traditional radar rendering](027-traditional-radar-rendering.md) | Proposed |
| ADR-028 | [Distributed ownership and failover](028-distributed-ownership-and-failover.md) | Deferred |
| ADR-029 | [Worldwide coordinate system](029-worldwide-coordinate-system.md) | Deferred |
| ADR-030 | [Microservice extraction strategy](030-microservice-extraction-strategy.md) | Accepted (2026-12-08) |

## ADR update template

- Status: Proposed / Accepted / Superseded / Deferred
- Context and requirement IDs
- Alternatives, trade-offs and decision
- Consequences and mitigation
- Acceptance evidence and related files
- Owner approval/date; link superseding ADR if applicable
