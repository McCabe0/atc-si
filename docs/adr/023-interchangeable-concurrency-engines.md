# ADR-023: Interchangeable concurrency engines

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
User wants to study multithreading and compare modern models.

## Alternatives considered
- One engine forever
- three simultaneous implementations
- staged shared contract

## Decision / proposed approach
Platform thread implementation first, then coroutine and virtual-thread alternatives with same reducer.

## Consequences and trade-offs
Additional effort; comparative evidence rather than assumptions.

## Acceptance evidence
Same correctness suite and benchmark scenarios for engines.

## Related specification
[concurrency.md](../architecture/concurrency.md)
