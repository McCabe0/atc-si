# Non-functional requirements and domain invariants

Performance figures are goals, not measured capabilities. Record machine, JVM, scenario, tick rate, duration and payload size for each benchmark.

| ID | Requirement / verification |
|---|---|
| NFR-001 | Target p95 telemetry-to-browser latency <200 ms at 100 aircraft, 1 update/aircraft/sec, 1x speed, one local browser; measure separately from simulation time |
| NFR-002 | Target 1,000 events/sec in local stress tests, then 10,000+; distinguish telemetry from total messages |
| NFR-003 | Demonstrate concurrent processing across multiple JVM workers, with sequential per-owner mutations |
| NFR-004 | Preserve invariants under concurrent inputs |
| NFR-005 | Duplicate command delivery must not cause duplicate effects within documented retention/session limits |
| NFR-006 | Horizontally scale eligible workloads later; never create two unfenced writers |
| NFR-007 | V2 restores authoritative state from consistent snapshots and retained events; MVP explicitly fails/resets session on authoritative process loss |
| NFR-008 | Expose useful application, Kafka and JVM metrics |
| NFR-009 | Reproducible controlled test scenarios with fixed inputs and ordering |
| NFR-010 | Domain logic compiles and tests without Spring or Kafka |
| NFR-011 | Bound queues, executor admission, outgoing WebSocket buffers; expose overload |
| NFR-012 | Add aircraft behaviour through explicit domain interfaces, avoiding speculative abstractions |
| NFR-013 | Validate command identity, scope, authority, version and payload; local MVP only |
| NFR-014 | Observation data cannot be routed to simulation commands |
| NFR-015 | Version event contracts and test backward-compatible changes |

Capacity progression: 100 (MVP), 1,000 (intermediate), 10,000+ (advanced), 100,000 (unvalidated stretch distributed goal). No worldwide scale guarantee. At 1 Hz, 10,000 aircraft × 500 bytes produces 5 MB/s or 432 GB/day of raw telemetry before replication, protocol overhead or compression. Retention and coalescing matter.

## Domain invariants
| ID | Rule |
|---|---|
| INV-001 | Exactly one logical state owner per aircraft in a session |
| INV-002 | At most one exclusive reservation/occupancy owner per MVP runway; no overlapping reservations |
| INV-003 | Duplicate command cannot create a second reservation or reapply a decision |
| INV-004 | Stale commands cannot supersede newer decisions or control epochs |
| INV-005 | Aircraft transition only through allowed states and valid simulated permissions |
| INV-006 | Observation identities cannot receive simulated commands |
| INV-007 | Sessions are isolated by identity; reset creates a new session/timeline |
| INV-008 | Logical tick never decreases within an active timeline |
| INV-009 | Only the current tower authority may commit a simulated permission |
| INV-010 | Read projections never mutate authoritative state |
| INV-011 | Stale telemetry cannot overwrite a newer track |
| INV-012 | Overload never silently drops authoritative commands; reject explicitly or apply backpressure |
