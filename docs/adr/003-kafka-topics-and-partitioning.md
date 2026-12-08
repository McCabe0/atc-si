# ADR-003: Kafka topics and partitioning

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Need ordered entity processing and independent projections.

## Alternatives considered
- Single global topic
- per-entity topics
- typed streams with composite keys

## Decision / proposed approach
Use versioned typed topics and session/aircraft or session/airport keys; provision partitions explicitly.

## Consequences and trade-offs
No cross-topic ordering; partition growth may require migration.

## Acceptance evidence
Stable key tests, independent consumer groups and ordering tests.

## Related specification
[messaging.md](../architecture/messaging.md)
