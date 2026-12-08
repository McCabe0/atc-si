# Kafka messaging design

ADR-003, 008, 018, 019, 025. Proposed topic contracts; create explicitly in local setup.

| Topic | Key (canonical encoding) | Publisher → consumer | Retention intent |
|---|---|---|---|
| sim.session.commands.v1 | session | gateway → simulation | bounded command log |
| sim.session.events.v1 | session | simulation → gateway | retained events |
| sim.clock.ticks.v1 | session | simulation → diagnostics (not aircraft scheduler in MVP) | short |
| sim.aircraft.commands.v1 | session/aircraft | tower → simulation | bounded command log |
| sim.aircraft.events.v1 | session/aircraft | simulation → traffic, gateway | retained domain events |
| sim.aircraft.telemetry.v1 | session/aircraft | simulation → traffic, gateway | short, configurable |
| sim.tower.commands.v1 | session/airport | aircraft/gateway → traffic | bounded command log |
| sim.tower.events.v1 | session/airport | traffic → gateway | retained domain events |
| sim.airport.events.v1 | session/airport | traffic → gateway | retained domain events |
| sim.airspace.conflicts.v1 | session/sector | traffic → gateway | bounded events |
| sim.weather.events.v1 | session/region | simulation → traffic | bounded events |
| sim.state.snapshots.v1 | session/entityType/entityId | owner → recovery (V2) | compacted |
| observation.aircraft.telemetry.v1 | provider/observedId | external adapter → observation gateway (V2) | provider policy |
| external.weather.observations.v1 | provider/location | adapter → weather module (V2) | provider policy |
| system.dead-letter.v1 | original message ID | adapter → diagnostics | bounded, sanitized |

Composite keys use a documented unambiguous encoding, e.g. JSON array of typed string IDs. Start with 3 partitions for aircraft streams and 1 for session and tower commands in MVP, configurable before creation. Keying by airport serializes all requests for that airport in one topic partition. Partition count changes can alter key routing; do not change live without migration. Different topic order is independent. Use a consumer group per logical independent projection, not one group shared by unrelated consumers. MVP deploy one authoritative replica per service. V2 state restoration/fencing before scaling writers.

## Envelope (illustrative Kotlin wire DTO)
```kotlin
data class MessageEnvelope<T>(
    val messageId: String,
    val simulationId: String,
    val messageType: String,
    val schemaVersion: Int,
    val senderId: String,
    val recipientId: String?,
    val aggregateId: String,
    val aggregateVersion: Long?,
    val sequenceNumber: Long?,
    val correlationId: String?,
    val causationId: String?,
    val simulationTick: Long,
    val occurredAt: String,
    val payload: T
)
```
JSON UTF-8 initially; timestamps ISO 8601 UTC. Validate schema and target identity; separate observation envelope without simulation target. Command IDs stable across retry. Correlation links request/reply; causation identifies immediate triggering input. Aggregate version increments for accepted state changes; telemetry sequence monotonic per aircraft/timeline. No global sequence assumption. Use explicit type registry, no arbitrary polymorphic class loading.

## Delivery semantics
At-least-once transport; domain handlers deduplicate by messageId/requestId plus versions. Acknowledge offsets only after required domain processing and output publish confirmation. In MVP in-memory mutation + Kafka publication is not atomic; if publish fails after mutation or process crashes, mark session failed if safe retry cannot be proven, do not claim durable exactly-once. New sessions ignore stale messages. Later implement durable event-first state/recovery and/or Kafka transactions for Kafka-to-Kafka outputs+offsets; transactions do not cover arbitrary memory/side effects. See state-recovery.md.

Producer idempotence can reduce broker-level retry duplicates, not domain duplicates. Retry bounded transient errors with backoff; malformed/unsupported messages go to DLQ with reason and origin, avoiding sensitive payloads. Invalid business commands produce rejection event, not DLQ. Significant control inputs must never be silently discarded. Telemetry coalescing allowed in derived views; document loss semantics. Version wire formats additively; default new optional fields, keep compatibility fixtures, use new topic major version for incompatible change. Avro/Protobuf/schema registry later if justified.
