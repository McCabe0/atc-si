# ADR-024: Controller authority and state ownership

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Manual/automatic decisions and airport state need single logical authority.

## Alternatives considered
- Multiple writers with locks
- last-write-wins
- single aggregate owner

## Decision / proposed approach
One writer per aircraft/airport, epoch-fenced decisions, derived projections only.

## Consequences and trade-offs
Serialized hot spots; future failover fencing required.

## Acceptance evidence
Mode race and concurrent reservation invariants.

## Related specification
[tower-airport.md](../architecture/tower-airport.md)
