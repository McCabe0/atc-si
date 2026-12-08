# ADR-008: Aircraft communication protocol

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Asynchronous request/reply must be traceable and retryable.

## Alternatives considered
- Free text
- untyped JSON
- typed versioned envelope

## Decision / proposed approach
Use structured command/event payloads, stable IDs, correlations, acknowledgement and rejection.

## Consequences and trade-offs
Contract maintenance; clear debugging and dedupe.

## Acceptance evidence
Golden JSON and message round-trip tests.

## Related specification
[event-catalogue.md](../architecture/event-catalogue.md)
