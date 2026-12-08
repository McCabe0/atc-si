# ADR-014: External weather integration

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Weather messages needed; external feeds introduce uncertainty.

## Alternatives considered
- Synthetic only
- direct API in aircraft
- isolated normalized adapter

## Decision / proposed approach
Synthetic MVP, V2 external weather adapter feeding tower via validated scenario data.

## Consequences and trade-offs
Provider availability/terms and freshness must be checked; isolated I/O.

## Acceptance evidence
Fixture tests, timeout and stale-data display.

## Related specification
[external-data.md](../architecture/external-data.md)
