# ADR-011: Spatial partitioning

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
All-pairs scales poorly as population grows.

## Alternatives considered
- Brute force forever
- grids
- trees
- distributed sectors

## Decision / proposed approach
Keep brute-force oracle, evaluate spatial grids and trees later, then distributed boundaries.

## Consequences and trade-offs
Index maintenance and cross-boundary dedupe.

## Acceptance evidence
Optimized results match oracle and measured gains.

## Related specification
[conflict-airspace.md](../architecture/conflict-airspace.md)
