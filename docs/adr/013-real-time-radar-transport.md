# ADR-013: Real-time radar transport

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Browser needs frequent updates and interactive command outcomes.

## Alternatives considered
- Polling
- SSE plus HTTP commands
- WebSockets

## Decision / proposed approach
Use WebSocket snapshot/delta stream and validated command ingress; HTTP health/bootstrap only.

## Consequences and trade-offs
Reconnect, sequence gaps and slow clients require handling.

## Acceptance evidence
Resync, stale and slow-client tests.

## Related specification
[radar.md](../architecture/radar.md)
