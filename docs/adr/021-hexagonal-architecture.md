# ADR-021: Hexagonal architecture

**Status:** Accepted (owner approval 2026-12-08, P0-01)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Core logic should be built and tested independently of infrastructure.

## Alternatives considered
- Controller/service/repository CRUD
- framework-centric
- ports and adapters

## Decision / proposed approach
Pure Kotlin domain, application orchestration, infrastructure adapters and bootstrap.

## Consequences and trade-offs
Extra boundaries; avoid speculative interfaces.

## Acceptance evidence
Domain module builds without Spring/Kafka.

## Related specification
[system-design.md](../architecture/system-design.md)
