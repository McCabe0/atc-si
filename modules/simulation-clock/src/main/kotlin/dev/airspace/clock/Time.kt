package dev.airspace.clock

// Moved from aircraft-domain in P1-02: sessions and time are owned by the clock (ADR-009).

private val ID_FORMAT = Regex("[A-Za-z0-9-]+")

/** One simulation session. A reset creates a new SimulationId (simulation-clock.md). */
@JvmInline
value class SimulationId(val value: String) {
    init {
        require(ID_FORMAT.matches(value)) { "SimulationId must be letters, digits or '-', was '$value'" }
    }
}

/**
 * Logical simulation time (ADR-009): a tick index, not wall-clock time. The domain never reads a clock.
 * Starts at 0 per session and never decreases within a session (INV-008).
 */
@JvmInline
value class LogicalTick(val index: Long) {
    init {
        require(index >= 0) { "index must be positive, was $index" }
    }
}

/**
 * "Time passed" for one session: tick [index] lasted [durationMillis] of simulated time.
 * Issued only by [SessionReducer] while the session is RUNNING. Carries [simulationId] so an
 * aircraft can reject ticks from another (e.g. pre-reset) session.
 */
data class Tick(
    val simulationId: SimulationId,
    val index: LogicalTick,
    val durationMillis: Long,
) {
    init {
        require(durationMillis > 0) { "durationMillis must be > 0, was $durationMillis" }
    }
}
