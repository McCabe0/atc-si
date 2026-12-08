# ADR-002: Concurrent aircraft execution

**Status:** Agreed in principle  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Many independent stateful aircraft, explicit multithreading.

## Alternatives considered
- Thread per aircraft
- shared bounded executor with serial mailboxes
- coroutine actors

## Decision / proposed approach
Start with bounded platform-thread workers and per-aircraft sequential mailbox.

## Consequences and trade-offs
Parallel independent actors, fair scheduling required; queue saturation and lost wakeups must be tested.

## Acceptance evidence
Concurrent actors overlap; per-actor maximum reducer concurrency equals one.

## Related specification
[concurrency.md](../architecture/concurrency.md)
