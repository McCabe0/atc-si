# ADR-012: Multiple airport coordination

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Worldwide simulation needs independent airports and authority handovers.

## Alternatives considered
- Global writer
- independent owners with protocol
- shared mutable state

## Decision / proposed approach
V3 independent airport/sector owners with versioned simulated handover protocol; detail requires design review.

## Consequences and trade-offs
Distributed ownership complexity; no multi-airport implementation in MVP.

## Acceptance evidence
Handover tests prove no simultaneous authority.

## Related specification
[system-design.md](../architecture/system-design.md)
