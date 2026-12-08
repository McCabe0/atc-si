# ADR-004: Aircraft lifecycle state machine

**Status:** Accepted (2026-12-08, owner)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Prevent invalid state changes and isolate simulation rules.

## Alternatives considered
- Free-form mutable state
- enum with scattered conditions
- pure reducer with typed inputs

## Decision / proposed approach
Use explicit phases, guarded transitions and immutable snapshots; side effects described separately.

## Consequences and trade-offs
More domain modelling; easy deterministic testing.

## Acceptance evidence
Test legal and forbidden edges and duplicate permission.

## Related specification
[domain-model.md](../architecture/domain-model.md)
