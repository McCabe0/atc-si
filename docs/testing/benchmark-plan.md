# Performance engineering plan

Goals are unvalidated. Compare like-for-like workloads; do not treat simulator measurements as aviation safety evidence.

## Baselines
- B1: 100 aircraft, 1 tick/sec, 1 telemetry report/sec, one browser, one fictional airport.
- B2: 1,000 then 10,000 aircraft, same tick rate and payload; isolate simulation CPU from Kafka and radar bottlenecks.
- B3: toy pairwise conflict workload at 100/1k/10k; benchmark serial, parallel, indexed versions, using identical fixture and correctness oracle.
- B4: platform-thread vs coroutine vs virtual-thread engines, both CPU-bound and simulated blocking workloads. Keep reducer, scenario and outputs equal.
- B5: soak run (proposed 30–60 minutes) and saturation test, check heap, GC, queue depth, missed/late ticks and rejects.

## Method
Record git commit, JDK, OS, CPU cores, RAM, Kafka version/partition count, heap, worker counts, payload size, tick rate, seed, warm-up, sample duration and repetitions. Use JMH for pure computation, real Kafka for system tests, k6 or browser instrumentation for WebSocket latency. Measure p50/p95/p99, throughput, CPU, memory, GC, JVM threads, mailbox/consumer lag, queue rejections, conflict cycle cost and error count. Use monotonic time for durations and synchronized wall time or same-process trace correlation for cross-process latency. Report baseline, bottleneck, change, result and trade-off. Stop if resource usage threatens machine stability.

## Report template
| Scenario | Engine | Aircraft | Tick Hz | Throughput | p95 latency | CPU | Heap | Rejections | Correctness |
|---|---|---:|---:|---:|---:|---:|---:|---:|---|
| TBD | | | | | | | | | |

No measurements yet. Initial p95 target <200 ms at B1 and 1,000 events/sec local stress are proposed; 10k+ events/sec and 100k distributed aircraft are stretch goals. State whether target met, missed or not tested. No unbounded queue to inflate throughput.
