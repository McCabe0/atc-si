# ADR-027: Traditional radar rendering

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
User wants traditional ATC view, not CRUD UI.

## Alternatives considered
- DOM markers
- geographic mapping library
- Canvas with React controls

## Decision / proposed approach
Use React/TypeScript and Canvas; textual accessible alternatives and read-only projections.

## Consequences and trade-offs
Custom rendering and accessibility effort; measure performance.

## Acceptance evidence
Fixture visualisation, zoom/pan, control and reconnect tests.

## Related specification
[radar.md](../architecture/radar.md)
