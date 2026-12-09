# Simulation clock and scenarios

ADR-009, 026. Pure simulation time is separate from processing time.

MVP fixed logical tick duration proposed 1 simulated second; configurable. Tick number starts at 0 per unique session. Scheduler uses monotonic elapsed wall time to target ticks at configured speed; domain receives Tick(index, delta, simulationId). At 5x a tick nominally every 200 ms. No guarantee if CPU cannot sustain it. Do not use Thread.sleep inside actors or use Instant.now for movement. Timestamp event creation separately for telemetry latency metrics.

Lifecycle: CREATED → RUNNING ↔ PAUSED → STOPPING → STOPPED; FAILED terminal from active states. Reset creates a new session ID; no rewind of current timeline. Pause stops admission of new ticks and waits for in-flight tick completion; command replies may still be processed, but movement does not advance. Stop drains or explicitly fails pending work, cancels tasks and closes executors. Expose lifecycle acknowledgement rather than assuming clicking pause immediately stops all in-flight work.

Deterministic harness: generate seeded random streams per aircraft/scenario, stable IDs, stable event ordering and explicit phase barriers. Process inbound scripted commands in a defined phase, update aircraft, then calculate derived state. Run reducers with manual ticks. Seed alone does not guarantee distributed determinism. Record authoritative inputs/decisions for V2 replay. Real-time mode does not promise identical interleavings.

Flight generation: scheduled fixtures with departure tick, route and type; random generator with seed, distribution, maximum population. Both output the same domain registration commands. Validate scenario configuration and cap population. Provide small known fixtures: 2 competing requests, crossing toy paths, 100 aircraft with mixed phases, weather change. External data not needed.

Tests: exact tick movement, duplicate/old tick ignored, pause no movement, speed affects wall rate not distance per tick, reset new ID, overload no unbounded backlog, reproducible controlled scenario digest.

## Implemented (P1-02)

Module `modules/simulation-clock` (`dev.airspace.clock`), pure Kotlin; owns `SimulationId`, `LogicalTick`, `Tick(simulationId, index, durationMillis)`. `SessionReducer` is a pure function returning `Accepted(next, tick?)` or `Rejected(NOT_ALLOWED_IN_STATUS)`:

| From | Command | To |
|---|---|---|
| CREATED | Start | RUNNING |
| RUNNING | Pause | PAUSED |
| PAUSED | Resume | RUNNING |
| RUNNING, PAUSED | RequestStop | STOPPING |
| STOPPING | ConfirmStopped | STOPPED |
| RUNNING, PAUSED, STOPPING | Fail | FAILED |
| RUNNING | AdvanceTick | RUNNING, issues the next tick |

STOPPED and FAILED are terminal. Ticks are 0, 1, 2, … with no gaps, across pauses too; only a RUNNING session issues them, so pause means no movement and resume continues at the next index. Reset is `SimulationSession.create(newId)`; the old timeline is never rewound. The manual clock is calling `AdvanceTick` directly; P1-05's real-time scheduler will call the same command.
