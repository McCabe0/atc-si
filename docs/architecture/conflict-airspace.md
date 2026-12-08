# Airspace tracking and conflict computation

ADR-010, 011, 029. Use fictional coordinate geometry and configurable toy proximity criteria. Do not model or claim certified separation or real collision-avoidance capability.

Airspace tracker consumes simulated telemetry and maintains latest immutable track per session/aircraft ID. Reject sequence regression; duplicates are no-ops; mark missing/stale tracks by logical tick and observed processing age. Never mutate aircraft state from tracker. Publish a consistent versioned snapshot at a bounded interval. MVP can use a serial tracking owner or copy under short lock; avoid calling expensive computation while locked.

Conflict engine evaluates toy movement similarity/proximity within a configurable fictional horizon. Start with all unique pairs, i<j, on an immutable snapshot. Separate pure assessment function from scheduling. Parallelize disjoint pair ranges on bounded CPU workers; merge deterministically using canonical sorted pair IDs. Do not generate full pair objects eagerly at large N. Deduplicate alerts and emit changes (detected/cleared) instead of flooding every tick. Carry snapshot version and age; discard stale results. A warning is advisory to simulation, not a permission or real-world recommendation. Real-world observation mode only renders observations, without simulated conflict/clearance decisions.

Complexity n(n−1)/2: 100 → 4,950; 1,000 → 499,500; 10,000 → 49,995,000 pairs per cycle. Parallelism does not fix O(n²). Later implement spatial grids/tree indexes; validate optimized results against toy brute-force oracle. Distributed sector calculations must handle boundary overlap and canonical deduplication. Coordinate model for worldwide airspace is deferred: local planar geometry is not valid globally.

Tests: crossing vs separated toy paths, identical position, stationary motion, stale tracks, no duplicate pair, deterministic serial/parallel results, no cross-session comparisons, bounded workloads and stale computation suppression. Benchmark snapshot creation separately from assessment and output.
