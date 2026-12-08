# Implementation roadmap — one ticket at a time

Dependencies: proceed in order within MVP phases unless an ADR-approved change is made. Each ticket includes scope and acceptance evidence. Update progress.md after review. Requirements and architecture documents are authoritative context; proposed decisions must be reviewed.

## Phase 0 — engineering foundation
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P0-01 | Review baseline; agree ADR-001/021/022/030 and bootstrap choices; initialise Git, Gradle wrapper, JDK toolchain, version catalog, minimal domain module | User accepts plan; compatible versions recorded; wrapper builds and one pure Kotlin test passes; no future scaffolding |
| P0-02 | Introduce minimal simulation Spring Boot app and domain wiring | App starts; domain has no Spring dependency; health check works locally |
| P0-03 | Local Kafka Compose and minimal Spring Kafka adapter | Pinned broker image; explicit topic provisioning; Testcontainers round-trip; no public ports by default |
| P0-04 | CI and developer commands | Fresh clone documented; build/test pipeline passes; integration test prerequisites explicit |

## Phase 1 — simulation engine (ACR-001–005,008; SIM-001–005)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P1-01 | Typed identities, position/velocity values, aircraft state and reducer (ADR-004) | Invalid units/values rejected; allowed and forbidden transitions tested without Spring |
| P1-02 | Manual clock and session lifecycle (ADR-009) | Exact movement per tick; old tick ignored; pause/resume/reset tests |
| P1-03 | Seeded random and scheduled scenario generator | Same controlled input produces same fixture; cap and validate population |
| P1-04 | Platform-thread executor and bounded serial mailboxes (ADR-002/023) | Multiple actors parallel, one writer each; lost wakeup, saturation, shutdown tests; bounded resources |
| P1-05 | Scheduler and engine integration | 100 fictional aircraft progress; no movement when paused; lag and overload observable |
| P1-06 | Wire DTOs, producer and telemetry topic (ADR-003/008/025) | Stable key, schema tests, monotonic sequence and local Kafka round-trip |
| P1-07 | Session command/event adapter | Start/stop/pause/speed outcomes correlated; stale session rejected; failure visible |

## Phase 2 — tower and airport (ACR-006/007; ATC-001–008; APT-001–003)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P2-01 | Airport aggregate, queues and runway toy state machine (ADR-005/024) | Two concurrent requests cannot yield two reservations; duplicate and stale release tests |
| P2-02 | Air-traffic-service and Kafka command handlers | Aircraft request travels via Kafka; addressed permission received; no direct calls between apps |
| P2-03 | Auto decision strategy and acknowledgement | Simulated request/permission/release round-trip; duplicate permission no second transition |
| P2-04 | Manual mode, mode switching, epoch and version validation (ADR-007) | Auto/manual race rejected correctly; valid manual command accepted; existing permission not silently revoked |
| P2-05 | Failure and delivery boundaries (ADR-018/019) | Invalid business request rejection, malformed DLQ, bounded retries; ambiguous authoritative failure marks session failed |

## Phase 3 — tracking, conflicts, weather and radar (ATC-009/010; WTH-001–003; RAD-001–009)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P3-01 | Track projection | Latest sequence wins; stale/duplicate telemetry handled; immutable snapshots |
| P3-02 | Toy conflict engine (ADR-010) | Known crossing/separated fixtures; serial/parallel results agree; no duplicate alerts |
| P3-03 | Synthetic weather and addressed tower messages | Weather event delivered to fictional aircraft via tower; version/validity tested |
| P3-04 | Radar gateway and snapshot/delta WebSocket (ADR-013/019) | Connect, resync, bounded slow client; command receipt vs outcome distinct |
| P3-05 | Traditional radar UI (ADR-027) | Moving targets, pan/zoom, labels, queues, alerts, weather and messages; accessible control list |
| P3-06 | Manual tower UI and simulation controls | User can switch modes and approve/deny requests; stale UI rejected; pause/speed controls work |
| P3-07 | MVP demo and observability baseline | Full scope.md scenario; 100 aircraft; measured latency/throughput and documented failures; no CRUD or external feeds |

## Phase 4 — resilience and performance (V2)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P4-01 | Durable event/recovery design ADR-006/018 | Document atomic boundary, retention, versioning and crash windows; user approval before coding |
| P4-02 | Snapshot and replay implementation | Restore authoritative state and dedupe from known fixture; test crash/restart; replay cannot issue live commands |
| P4-03 | Coroutine engine | Same contract and scenarios as platform engine; structured cancellation and bounded channels |
| P4-04 | Virtual thread engine experiment | Same correctness suite; compare blocking vs CPU workloads, document results |
| P4-05 | Observability and controlled chaos | Local broker/service failures, duplicates, delays, saturation; dashboards and documented invariant evidence |
| P4-06 | Benchmark and optimize | 1k and 10k scenarios attempted; machine/workload recorded; report bottlenecks and unmet goals, not invented capacity |

## Phase 5 — observation and realism (V2)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P5-01 | External data isolation and provider review (ADR-020/014) | Terms/quotas checked; typed observed IDs and separate topics/credentials; negative command path test |
| P5-02 | Read-only observation dashboard | Stale/error status; no command ingress for observed aircraft |
| P5-03 | Weather and airport geography adapters | Validated units/source/time, rate limits and fixture tests; read-only external endpoints |
| P5-04 | Progressive fictional realism | Fuel, types, toy failures and weather-dependent behaviour; deterministic domain tests |
| P5-05 | Multiple runways, closures and assisted mode | Updated ADR and resource invariants; mode authority tests |

## Phase 6 — distributed scale (V3+; design before implementation)
| Ticket | Work | Acceptance criteria |
|---|---|---|
| P6-01 | Independent sessions and multiple airports | Cross-session tests, separate state owners, bounded quotas |
| P6-02 | Spatial indexing (ADR-011) | Optimized toy results match brute-force oracle; benchmark improvement |
| P6-03 | Sector model, global coordinates and simulated handovers (ADR-012/029) | Approved coordinate/ownership design; boundary tests; no dual authority |
| P6-04 | Fenced failover (ADR-028) | Crash/rebalance tests demonstrate single writer; recovery proven before horizontal writer scale |
| P6-05 | Selective extraction and orchestration | Measured need, independent module contracts, repeatable deployment and rollback |
| P6-06 | Worldwide stretch experiments | Document achieved capacity, bottlenecks, cost and limits; no claim of operational suitability |

## Definition of done
Relevant requirement IDs and ADRs referenced, tests executed or blocker recorded, code reviewed, invariant checks pass, docs updated, progress log includes evidence. No skipped acceptance condition without explicit user agreement. Do not equate feature complete with benchmark verified.
