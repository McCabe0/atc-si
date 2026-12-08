# ADR-001: Event-driven architecture

**Status:** Accepted (owner approval 2026-12-08, P0-01)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Aircraft and tower must communicate only by messages; learning distributed systems.

## Alternatives considered
- Synchronous REST
- in-process monolith
- Kafka event-driven modules

## Decision / proposed approach
Use Kafka for aircraft/tower and inter-app messaging; three deployables initially.

## Consequences and trade-offs
Adds broker, eventual consistency, duplicate handling and debugging overhead; decouples producers and consumers.

## Acceptance evidence
End-to-end aircraft request/reply via Kafka, no direct invocation.

## Related specification
[system-design.md](../architecture/system-design.md)
