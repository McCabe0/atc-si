# ADR-006: Event persistence and recovery

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
No CRUD database; need recoverable domain state eventually.

## Alternatives considered
- Memory only
- relational persistence
- retained authoritative events and snapshots

## Decision / proposed approach
MVP in-memory with explicit failed-session reset; V2 event-first/transactional recovery design and snapshots.

## Consequences and trade-offs
Prototype loses state on crash; durable semantics require tested commit boundary and retention.

## Acceptance evidence
Crash tests fail visibly MVP; V2 snapshot replay equals original state.

## Related specification
[state-recovery.md](../architecture/state-recovery.md)
