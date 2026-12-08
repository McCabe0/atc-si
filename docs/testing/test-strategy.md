# Test strategy

Use JUnit 5/Kotest for pure Kotlin, Testcontainers for real Kafka integration, JCStress for isolated JVM races, JMH for microbenchmarks, k6 for gateway load. Choose compatible versions at bootstrap. No real aviation data dependency for MVP CI.

| Test layer | Focus | Evidence |
|---|---|---|
| Unit | Reducer, values, transitions, policies, clock | Pure tests with deterministic fixtures |
| Property | Domain invariants across generated command sequences | Seed recorded, shrinking when available |
| Concurrency | Single writer, queue admission, lost wakeup, shutdown, stale mode | Barriers/latches, bounded awaits, repeated schedules |
| Contract | JSON wire compatibility, invalid type/target | Golden fixtures, additive compatibility |
| Integration | Kafka keys, partition ordering, duplicate/retry, ack boundaries | Testcontainers, independent groups |
| End-to-end | Scenario → aircraft → tower → gateway → UI | Scripted fixture and correlated events |
| Resilience | Local failures, replay, restart, overload | Explicit session failure MVP; recovery V2 |
| Load/soak | Throughput, lag, memory, CPU, queues | Repeatable benchmark reports |

## Required invariant cases
- INV-001: run concurrent enqueue/drain; record max simultaneous reducer invocations per aircraft == 1, demonstrate different aircraft overlap.
- INV-002/003: release two competing request threads together, assert at most one reservation; redeliver command and verify unchanged identity/count.
- INV-004/009: enqueue mode change and old-epoch decision, prove stale decision rejected; test both interleavings.
- INV-005: generate invalid state transitions and assert state unchanged; duplicate permission cannot repeat transition.
- INV-006/007: attempt observed ID and wrong session commands; no state mutation or command publication.
- INV-008: old/duplicate tick, pause and reset new timeline; no backwards motion in active timeline.
- INV-010/011: mutate projection fixture or send stale track; authority unchanged, newest sequence preserved.
- INV-012: saturate mailbox/executor/client queue; explicit failure or backpressure; no silent lost authoritative input.

## Integration failure matrix
| Failure | MVP expected | V2 target |
|---|---|---|
| Duplicate input | Idempotent domain effect | Durable dedupe after restart |
| Stale telemetry | Ignore or mark stale | Same |
| Malformed message | DLQ with sanitized reason | Same |
| Business rejection | Outcome event | Same |
| Publish fails after state update | Fail session if retry uncertain | Tested durable boundary |
| Authoritative service crash | Session failed/reset | Restore state, fence old owner |
| Gateway disconnect | Resnapshot and display stale state | Same plus bounded history |
| Slow browser | Coalesce telemetry/disconnect on overflow | Same |
| External API failure | Not applicable | Mark stale, backoff, no command impact |

Do not use arbitrary Thread.sleep as synchronization. Use bounded timeouts to fail tests, manual clocks, latches/barriers, and polling with clear conditions for asynchronous integration. Never claim a finite stress test proves absence of all races. Record JDK, seed, duration, worker count and test commands.
