# ADR-025: Event schema versioning

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Independent components evolve without synchronized release.

## Alternatives considered
- Unversioned payloads
- binary registry immediately
- versioned JSON first

## Decision / proposed approach
Typed JSON envelope, additive optional fields, golden fixtures, new major version for incompatible change.

## Consequences and trade-offs
Schema discipline; later evaluate Avro/Protobuf registry.

## Acceptance evidence
Old/new fixture compatibility and unsupported version rejection.

## Related specification
[messaging.md](../architecture/messaging.md)
