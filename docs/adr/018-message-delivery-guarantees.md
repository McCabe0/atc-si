# ADR-018: Message delivery guarantees

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Kafka redelivery and in-memory commit gaps are unavoidable design issues.

## Alternatives considered
- At-most-once
- pretend exactly-once
- at-least-once plus idempotence

## Decision / proposed approach
Assume at-least-once, process before acknowledgement, stable IDs; V2 durable commit boundary.

## Consequences and trade-offs
Duplicate handling and ambiguous failures; no exactly-once claim.

## Acceptance evidence
Duplicate input and output/offset crash-window tests.

## Related specification
[messaging.md](../architecture/messaging.md)
