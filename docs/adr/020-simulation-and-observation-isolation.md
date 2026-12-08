# ADR-020: Simulation and observation isolation

**Status:** Agreed in principle  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Real-world data must never receive simulated control commands.

## Alternatives considered
- Mixed IDs/topics
- UI-only toggle
- isolated typed namespaces and permissions

## Decision / proposed approach
Separate observation identity, topic, credentials and read-only UI/API. No real control endpoints.

## Consequences and trade-offs
Additional adapters and validation; strong separation.

## Acceptance evidence
Negative tests reject observed IDs at every command boundary.

## Related specification
[external-data.md](../architecture/external-data.md)
