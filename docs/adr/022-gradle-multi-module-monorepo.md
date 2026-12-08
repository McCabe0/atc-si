# ADR-022: Gradle multi-module monorepo

**Status:** Accepted (owner approval 2026-12-08, P0-01)  
**Review date:** 2026-12-08  
**Scope:** educational simulator only

## Context and decision drivers
Several related applications need shared contracts and coherent changes.

## Alternatives considered
- Separate repos
- single unstructured module
- Gradle monorepo

## Decision / proposed approach
Use multi-module Gradle Kotlin DSL, wrapper and version catalog; create modules as needed.

## Consequences and trade-offs
Central coordination; avoid cyclic dependencies and shared mutable models.

## Acceptance evidence
Fresh clone build and module dependency checks.

## Related specification
[repository.md](../architecture/repository.md)
