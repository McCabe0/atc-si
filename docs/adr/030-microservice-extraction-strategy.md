# ADR-030: Microservice extraction strategy

**Status:** Accepted (owner approval 2026-12-08, P0-01)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Need real distributed learning without excessive initial service overhead.

## Alternatives considered
- Six or more services upfront
- monolith only
- three modular deployables

## Decision / proposed approach
Start simulation, air-traffic and gateway apps; extract engines only after evidence.

## Consequences and trade-offs
Some modules share a JVM; future extraction requires explicit contracts.

## Acceptance evidence
Three apps exchange Kafka events; domain modules independently testable.

## Related specification
[system-design.md](../architecture/system-design.md)
