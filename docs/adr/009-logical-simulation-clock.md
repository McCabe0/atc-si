# ADR-009: Logical simulation clock

**Status:** Accepted (2026-12-08, owner)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Pause, acceleration and controlled tests need domain time.

## Alternatives considered
- Wall-clock per actor
- variable delta
- central fixed logical ticks

## Decision / proposed approach
Fixed logical tick inputs, manual test clock, bounded scheduler; no rewind in active timeline.

## Consequences and trade-offs
Must manage lag and in-flight work; deterministic harness distinct from real-time.

## Acceptance evidence
Pause, speed, reset and old tick tests.

## Related specification
[simulation-clock.md](../architecture/simulation-clock.md)
