# ADR-016: Observability

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Need to explain latency, contention and event paths.

## Alternatives considered
- Console logs only
- metrics and structured logs
- full tracing on every event

## Decision / proposed approach
Use low-cardinality metrics, structured correlation IDs, JFR and sampled tracing.

## Consequences and trade-offs
Instrumentation overhead; tune sampling and label cardinality.

## Acceptance evidence
Dashboard and trace identify known synthetic bottleneck.

## Related specification
[security-observability.md](../architecture/security-observability.md)
