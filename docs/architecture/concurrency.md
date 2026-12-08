# Concurrency architecture

Status: proposed. ADR-002, 023, 024. Goal: learn actual JVM concurrency, not hide it behind frameworks.

## MVP engine
- One scheduled executor drives session time. One bounded fixed platform-thread pool processes aircraft work. Pool size configurable; start with min(available processors, 8), at least 2 for concurrency exercises, benchmark on actual machine.
- Each aircraft owns a bounded mailbox and immutable state reference. At most one drain task may mutate that aircraft at once. Different aircraft can execute in parallel. Do not block a CPU worker waiting for Kafka, timers or another mailbox.
- Separate bounded I/O/adaptor resources, conflict CPU pool, Kafka listener threads and single airport command owner. Avoid nested blocking on the same executor. Count all JVM threads when profiling; illustrative sizes are not totals.
- Use ConcurrentHashMap for actor registry and read views, not compound read-modify-write invariants. Use locks or atomic scheduling flags only where ownership requires them. Use AtomicReference to publish immutable snapshots.

## Mailbox scheduling contract
Implement a small serial mailbox atop a shared executor. Under a mailbox lock, enqueue accepted input and schedule exactly one drain when transitioning idle → scheduled; no user code under lock. Drain a bounded batch for fairness, then reschedule if work remains or transition to idle atomically with the empty check. Handle rejected executor submissions explicitly; do not strand queued work. Stop admission on shutdown; either drain accepted inputs or fail session and expose unfinished work. Test enqueue/drain race, exception paths, rejection, and no lost wakeups. Do not use unbounded Executors.newFixedThreadPool queue by default; configure ThreadPoolExecutor with explicit bounds and rejection policy.

Example starting limits (review by benchmark): mailbox 64 control inputs; executor queue 256 scheduled drains; gateway per client 256 significant messages. These are configuration hypotheses, not guarantees. Avoid a task per telemetry update per browser. Admission failures trigger backpressure or explicit session failure, not silent command loss. Coalesce only replaceable telemetry in read paths.

## Kafka listener boundaries
KafkaConsumer is confined to its owning consumer thread. Do not call it from arbitrary workers. Configure listener concurrency <= useful partition count. MVP process bounded command batches, await domain completion and publish outcomes before ack using supported Spring Kafka container semantics. Do not commit on merely enqueueing work. If asynchronous acknowledgement or paused partitions are introduced later, test contiguous offsets and rebalance/shutdown behaviour. Never block polling indefinitely; measure max processing time and consumer lag.

## Tick coordination
One tick input per actor per logical step in deterministic harness, explicit completion barrier; publish output in stable actor order if reproducibility requires it. Real-time scheduler uses bounded admission and monitors lag; if overloaded, slow/pause/fail visibly rather than queue unlimited ticks. Domain tick and Kafka time are independent. See simulation-clock.md.

## Single airport writer
All mode changes, manual decisions, auto proposals and matching occupancy reports enter one serialized airport aggregate. The aggregate validates controlEpoch and request/reservation identity. Queue priority is a policy inside the same writer. Parallelize computations, not competing writes. Future failover requires fencing; a consumer group alone does not fence external/in-memory effects.

## Comparative engines (V2)
A: platform threads + bounded executor and mailbox. B: Kotlin coroutines + bounded channels + structured cancellation, dedicated CPU dispatcher. C: virtual threads for blocking-style workloads, bounded admission with semaphore; no expectation of faster CPU calculations. Keep identical reducer and scenario contracts. Define engine lifecycle, register, submit (accepted/rejected + completion), snapshot and graceful stop. Compare same workload and correctness checks.

## Learning experiments
Reproduce lost updates, double reservation, lost wakeup, queue saturation, starvation and shutdown races in isolated tests. Compare lock vs confinement, shared pool vs independent pools, platform vs coroutine vs virtual threads. Use JCStress for low-level race experiments, JMH for microbenchmarks, JFR/thread dumps for profiling. Do not deliberately introduce races in main branch production paths.
