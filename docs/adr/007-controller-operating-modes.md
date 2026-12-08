# ADR-007: Controller operating modes

**Status:** Agreed in principle  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Owner wants automatic and human control.

## Alternatives considered
- Auto only
- separate manual path
- shared authority and strategy

## Decision / proposed approach
AUTO and MANUAL use same airport writer; epoch/version checks. ASSISTED proposed V2.

## Consequences and trade-offs
No conflicting commits; mode transition and stale input handling required.

## Acceptance evidence
Exercise both modes and mode-switch race.

## Related specification
[tower-airport.md](../architecture/tower-airport.md)
