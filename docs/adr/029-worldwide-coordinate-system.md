# ADR-029: Worldwide coordinate system

**Status:** Deferred  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Local planar geometry cannot model global routes accurately.

## Alternatives considered
- Global planar approximation
- geographic coordinates plus projections
- geodesic model

## Decision / proposed approach
Use fictional local Cartesian metres for MVP; review global model before worldwide simulation.

## Consequences and trade-offs
Global model requires coordinate transforms and boundary tests.

## Acceptance evidence
Validate date-line/pole and sector boundary cases before adoption.

## Related specification
[domain-model.md](../architecture/domain-model.md)
