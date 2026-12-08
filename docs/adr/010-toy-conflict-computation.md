# ADR-010: Toy conflict computation

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Learning CPU-intensive algorithms on fictional trajectories.

## Alternatives considered
- Current position only
- all-pairs toy prediction
- spatial index immediately

## Decision / proposed approach
Start pure pair assessment on immutable snapshots, then parallelize; no operational claims.

## Consequences and trade-offs
Quadratic cost; versioned results and stale suppression needed.

## Acceptance evidence
Known toy fixtures, serial/parallel equivalence.

## Related specification
[conflict-airspace.md](../architecture/conflict-airspace.md)
