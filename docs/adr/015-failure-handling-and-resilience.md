# ADR-015: Failure handling and resilience

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Learning fault behaviour without impacting real infrastructure.

## Alternatives considered
- Happy path only
- random faults
- controlled local scenarios

## Decision / proposed approach
Use explicit failure policy and reproducible local injection; MVP fail session when authority uncertain.

## Consequences and trade-offs
More test infrastructure; controlled failure scope and cleanup.

## Acceptance evidence
Local duplicate/latency/crash tests with expected invariants.

## Related specification
[security-observability.md](../architecture/security-observability.md)
