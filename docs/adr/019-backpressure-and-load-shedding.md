# ADR-019: Backpressure and load shedding

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Unbounded workloads cause heap growth and stale radar.

## Alternatives considered
- Unbounded buffers
- drop everything
- bounded queues by message importance

## Decision / proposed approach
Bound admission, coalesce replaceable telemetry, reject/fail explicitly for control overload, resync slow clients.

## Consequences and trade-offs
Potential reduced telemetry fidelity or session pause under load.

## Acceptance evidence
Saturation tests show no silent authoritative loss.

## Related specification
[concurrency.md](../architecture/concurrency.md)
