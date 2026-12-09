package dev.airspace.clock

/** Lifecycle (simulation-clock.md): CREATED → RUNNING ↔ PAUSED → STOPPING → STOPPED; FAILED from active states. */
enum class SessionStatus {
    CREATED,
    RUNNING,
    PAUSED,
    STOPPING,
    STOPPED,
    FAILED,
}

/**
 * Immutable snapshot of one session. Only [SessionReducer] produces the next one.
 *
 * @property lastIssuedTick the most recent tick handed out, or null before the first tick.
 * @property tickDurationMillis simulated time per tick (proposed default 1000 ms).
 */
data class SimulationSession(
    val id: SimulationId,
    val status: SessionStatus,
    val lastIssuedTick: LogicalTick?,
    val tickDurationMillis: Long,
) {
    init {
        require(tickDurationMillis > 0) { "tickDurationMillis must be > 0, was $tickDurationMillis" }
    }

    companion object {
        /** A brand-new session: CREATED, no tick issued yet. Also what a reset produces, with a new id. */
        fun create(id: SimulationId, tickDurationMillis: Long = 1_000): SimulationSession =
            SimulationSession(id, SessionStatus.CREATED, lastIssuedTick = null, tickDurationMillis = tickDurationMillis)
    }
}

/** Everything that can be asked of a session. */
sealed interface SessionCommand {
    data object Start : SessionCommand
    data object Pause : SessionCommand
    data object Resume : SessionCommand

    /** Begin stopping: no more ticks; in-flight work drains (later tickets). */
    data object RequestStop : SessionCommand

    /** Acknowledgement that draining finished. */
    data object ConfirmStopped : SessionCommand

    /** Something went wrong: the session is failed visibly (CLAUDE.md: no pretend recovery). */
    data object Fail : SessionCommand

    /** The manual clock: issue the next tick (only while RUNNING). */
    data object AdvanceTick : SessionCommand
}

sealed interface SessionResult {
    /** [tick] is set only for an accepted AdvanceTick. */
    data class Accepted(val next: SimulationSession, val tick: Tick? = null) : SessionResult

    data class Rejected(val reason: SessionRejection) : SessionResult
}

enum class SessionRejection {
    /** The command is not legal in the current status (e.g. Resume while RUNNING, anything after STOPPED). */
    NOT_ALLOWED_IN_STATUS,
}

/** The session lifecycle as a pure function, same style as AircraftReducer. */
object SessionReducer {

    /** States that can still fail or be stopped. CREATED never ran; STOPPED and FAILED are terminal. */
    private val ACTIVE = setOf(SessionStatus.RUNNING, SessionStatus.PAUSED, SessionStatus.STOPPING)

    fun apply(session: SimulationSession, command: SessionCommand): SessionResult =
        when (command) {
            SessionCommand.Start -> moveFrom(session, SessionStatus.CREATED, to = SessionStatus.RUNNING)
            SessionCommand.Pause -> moveFrom(session, SessionStatus.RUNNING, to = SessionStatus.PAUSED)
            SessionCommand.Resume -> moveFrom(session, SessionStatus.PAUSED, to = SessionStatus.RUNNING)
            SessionCommand.RequestStop ->
                moveFrom(session, SessionStatus.RUNNING, SessionStatus.PAUSED, to = SessionStatus.STOPPING)
            SessionCommand.ConfirmStopped -> moveFrom(session, SessionStatus.STOPPING, to = SessionStatus.STOPPED)
            SessionCommand.Fail -> moveFrom(session, *ACTIVE.toTypedArray(), to = SessionStatus.FAILED)
            SessionCommand.AdvanceTick -> advanceTick(session)
        }

    /**
     * The manual clock. Only a RUNNING session issues ticks, so PAUSED/STOPPING mean "no movement".
     * Indices are 0, 1, 2, … with no gaps, across pauses too (INV-008: never backwards, never repeated).
     */
    private fun advanceTick(session: SimulationSession): SessionResult {
        if (session.status != SessionStatus.RUNNING) return rejected()
        val index = LogicalTick(session.lastIssuedTick?.let { it.index + 1 } ?: 0)
        return SessionResult.Accepted(
            next = session.copy(lastIssuedTick = index),
            tick = Tick(session.id, index, session.tickDurationMillis),
        )
    }

    private fun moveFrom(session: SimulationSession, vararg allowed: SessionStatus, to: SessionStatus): SessionResult =
        if (session.status in allowed) SessionResult.Accepted(session.copy(status = to)) else rejected()

    private fun rejected(): SessionResult = SessionResult.Rejected(SessionRejection.NOT_ALLOWED_IN_STATUS)
}
