# ADR-028: Distributed ownership and failover

**Status:** Deferred  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Scaling writers requires prevention of dual ownership.

## Alternatives considered
- Consumer group alone
- external coordinator
- fenced ownership epochs

## Decision / proposed approach
Defer implementation until durable recovery; evaluate explicit fencing and ownership transfer.

## Consequences and trade-offs
Cannot safely scale authoritative replicas yet.

## Acceptance evidence
Crash/rebalance tests with stale owner rejected before deployment.

## Related specification
[state-recovery.md](../architecture/state-recovery.md)
