# ADR-005: Runway resource coordination

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Concurrent fictional requests must not double-reserve one resource.

## Alternatives considered
- Shared locks
- distributed reservation service
- single airport writer

## Decision / proposed approach
Serialize runway/queue/permission mutations in one airport aggregate.

## Consequences and trade-offs
Simple correctness boundary; per-airport throughput limit; no release merely on timeout.

## Acceptance evidence
Concurrent requests, duplicate and stale release tests.

## Related specification
[tower-airport.md](../architecture/tower-airport.md)
