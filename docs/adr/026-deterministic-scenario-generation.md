# ADR-026: Deterministic scenario generation

**Status:** Accepted (2026-12-09, owner)  
**Review date:** 2026-12-09  
**Scope:** educational simulator only

## Context and decision drivers
Need reproducible bugs and comparable tests.

## Alternatives considered
- Unseeded randomness
- seed only
- seeded streams plus controlled ordering

## Decision / proposed approach
Seeded per-entity generation, manual logical clock, stable input ordering; record inputs/decisions later.

## Consequences and trade-offs
Real-time distributed interleavings not inherently deterministic.

## Acceptance evidence
Repeat fixture digest and reducer outputs.

## Related specification
[simulation-clock.md](../architecture/simulation-clock.md)
