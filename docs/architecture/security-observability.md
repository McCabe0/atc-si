# Security, observability and failure injection

ADR-015, 016, 020. Simulator only. Never connect to live aircraft/ATC/avionics endpoints.

## Security boundaries
Separate topic namespaces, identities, validation and eventually Kafka ACL credentials for observation vs simulation. Observation principal cannot publish to sim.*. Gateway accepts only allowed simulated target types and matching session, current authority and versions. Reject cross-session data. No secrets committed; local dev services bound to localhost/private Compose network. Before remote/multi-user access: authentication, controller/observer/operator roles, TLS, WebSocket origin checks, authorization at command handler, audit actor IDs, payload limits and rate limiting. Do not assume client disabled buttons are a security control.

## Metrics and diagnostics
Micrometer + Prometheus, Grafana dashboard, structured logs with correlationId, simulationId and command/event type. Do not use per-aircraft IDs as metric labels. Track active aircraft, tick duration/lag, mailbox depth and rejections, executor active/queued/completed tasks, Kafka consumer lag and processing errors, producer send latency, decision latency, duplicate/stale rejection counts, conflict cycle time and candidate count, browser delivery latency, WebSocket clients/resyncs, heap/GC/CPU/thread counts. Use OpenTelemetry tracing where useful, sample high-frequency telemetry. Use JFR, thread dumps and heap metrics to diagnose contention and memory. Distinguish wall-time latency from simulated time.

## Failure experiments (V2, local only)
Scenario faults: synthetic weather change, runway closure, fictional communication/position loss, simulated mechanical failure. Infrastructure faults: stop local broker/service, delay/drop/duplicate/reorder fixture events, saturate bounded queues, Toxiproxy local network latency. Do not use public/operational systems as targets. Each experiment has hypothesis, baseline, injection, expected invariant, metrics, stop condition and cleanup. MVP authoritative crash fails session rather than pretending recovery. V2 test snapshot recovery and fencing before replica failover.
