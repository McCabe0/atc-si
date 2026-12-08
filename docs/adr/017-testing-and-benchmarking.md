# ADR-017: Testing and benchmarking

**Status:** Proposed  
**Review date:** TBD  
**Scope:** educational simulator only

## Context and decision drivers
Need evidence of concurrency correctness and performance.

## Alternatives considered
- Manual UI tests
- unit-only
- layered tests and reproducible benchmarks

## Decision / proposed approach
Use pure reducers, deterministic fixtures, concurrency tests, Kafka Testcontainers and JMH/k6 experiments.

## Consequences and trade-offs
More test setup; benchmark results depend on environment.

## Acceptance evidence
Required invariant matrix and recorded benchmark reports.

## Related specification
[../testing/test-strategy.md](../testing/test-strategy.md)
