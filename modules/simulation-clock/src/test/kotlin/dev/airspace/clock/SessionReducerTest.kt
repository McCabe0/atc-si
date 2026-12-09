package dev.airspace.clock

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * P1-02 acceptance: session lifecycle (SIM-001, SIM-002) and the manual clock (INV-007, INV-008).
 * Lifecycle: docs/architecture/simulation-clock.md.
 */
class SessionReducerTest {

    private val simulationId = SimulationId("sim-1")
    private val rejected = SessionResult.Rejected(SessionRejection.NOT_ALLOWED_IN_STATUS)

    /** The legal lifecycle edges, written independently of the reducer: (from, command) -> to. */
    private val legalEdges: Map<Pair<SessionStatus, SessionCommand>, SessionStatus> = mapOf(
        (SessionStatus.CREATED to SessionCommand.Start) to SessionStatus.RUNNING,
        (SessionStatus.RUNNING to SessionCommand.Pause) to SessionStatus.PAUSED,
        (SessionStatus.PAUSED to SessionCommand.Resume) to SessionStatus.RUNNING,
        (SessionStatus.RUNNING to SessionCommand.RequestStop) to SessionStatus.STOPPING,
        (SessionStatus.PAUSED to SessionCommand.RequestStop) to SessionStatus.STOPPING,
        (SessionStatus.STOPPING to SessionCommand.ConfirmStopped) to SessionStatus.STOPPED,
        (SessionStatus.RUNNING to SessionCommand.Fail) to SessionStatus.FAILED,
        (SessionStatus.PAUSED to SessionCommand.Fail) to SessionStatus.FAILED,
        (SessionStatus.STOPPING to SessionCommand.Fail) to SessionStatus.FAILED,
        (SessionStatus.RUNNING to SessionCommand.AdvanceTick) to SessionStatus.RUNNING,
    )

    private val allCommands: List<SessionCommand> = listOf(
        SessionCommand.Start, SessionCommand.Pause, SessionCommand.Resume, SessionCommand.RequestStop,
        SessionCommand.ConfirmStopped, SessionCommand.Fail, SessionCommand.AdvanceTick,
    )

    /** Compile-time guard: a new command breaks this `when` until it is added to [allCommands]. */
    @Suppress("unused")
    private fun everyCommandIsListed(command: SessionCommand): Unit = when (command) {
        SessionCommand.Start, SessionCommand.Pause, SessionCommand.Resume, SessionCommand.RequestStop,
        SessionCommand.ConfirmStopped, SessionCommand.Fail, SessionCommand.AdvanceTick -> Unit
    }

    private fun sessionIn(status: SessionStatus) =
        SimulationSession(simulationId, status, lastIssuedTick = null, tickDurationMillis = 1_000)

    private fun accepted(result: SessionResult): SessionResult.Accepted =
        assertInstanceOf(SessionResult.Accepted::class.java, result)

    /** Applies [commands] in order, each of which must be accepted; returns the final session and issued ticks. */
    private fun run(start: SimulationSession, vararg commands: SessionCommand): Pair<SimulationSession, List<Tick>> {
        var session = start
        val ticks = mutableListOf<Tick>()
        for (command in commands) {
            val result = accepted(SessionReducer.apply(session, command))
            session = result.next
            result.tick?.let { ticks += it }
        }
        return session to ticks
    }

    @Test
    fun `a new session is CREATED with no tick issued`() {
        val session = SimulationSession.create(simulationId)

        assertEquals(SessionStatus.CREATED, session.status)
        assertNull(session.lastIssuedTick)
        assertEquals(1_000, session.tickDurationMillis)
    }

    @Test
    fun `tick duration must be positive`() {
        assertThrows<IllegalArgumentException> { SimulationSession.create(simulationId, tickDurationMillis = 0) }
        assertThrows<IllegalArgumentException> { SimulationSession.create(simulationId, tickDurationMillis = -1) }
        assertThrows<IllegalArgumentException> { Tick(simulationId, LogicalTick(0), durationMillis = 0) }
    }

    @Test
    fun `every legal lifecycle edge is accepted`() {
        for ((edge, to) in legalEdges) {
            val (from, command) = edge
            assertEquals(to, accepted(SessionReducer.apply(sessionIn(from), command)).next.status, "$from + $command")
        }
    }

    @Test
    fun `every other status and command combination is rejected`() {
        for (status in SessionStatus.entries) {
            for (command in allCommands) {
                if ((status to command) in legalEdges) continue
                assertEquals(rejected, SessionReducer.apply(sessionIn(status), command), "$status + $command")
            }
        }
    }

    @Test
    fun `STOPPED and FAILED are terminal`() {
        for (status in listOf(SessionStatus.STOPPED, SessionStatus.FAILED)) {
            for (command in allCommands) {
                assertEquals(rejected, SessionReducer.apply(sessionIn(status), command), "$status + $command")
            }
        }
    }

    @Test
    fun `only AdvanceTick issues a tick`() {
        for ((edge, _) in legalEdges) {
            val (from, command) = edge
            val tick = accepted(SessionReducer.apply(sessionIn(from), command)).tick
            if (command == SessionCommand.AdvanceTick) assertNotEquals(null, tick) else assertNull(tick, "$from + $command")
        }
    }

    @Test
    fun `ticks are numbered from 0 without gaps and carry the session id and duration`() {
        val created = SimulationSession.create(simulationId, tickDurationMillis = 250)

        val (session, ticks) = run(
            created,
            SessionCommand.Start, SessionCommand.AdvanceTick, SessionCommand.AdvanceTick, SessionCommand.AdvanceTick,
        )

        assertEquals(listOf(0L, 1L, 2L), ticks.map { it.index.index })
        assertEquals(setOf(simulationId), ticks.map { it.simulationId }.toSet())
        assertEquals(setOf(250L), ticks.map { it.durationMillis }.toSet())
        assertEquals(LogicalTick(2), session.lastIssuedTick)
    }

    @Test
    fun `a paused session issues no tick and resume continues with the next index`() {
        val (paused, before) = run(
            SimulationSession.create(simulationId),
            SessionCommand.Start, SessionCommand.AdvanceTick, SessionCommand.AdvanceTick, SessionCommand.Pause,
        )

        // While paused, the manual clock is refused and the session is unchanged.
        assertEquals(rejected, SessionReducer.apply(paused, SessionCommand.AdvanceTick))
        assertEquals(LogicalTick(1), paused.lastIssuedTick)

        val (_, after) = run(paused, SessionCommand.Resume, SessionCommand.AdvanceTick)

        assertEquals(listOf(0L, 1L), before.map { it.index.index })
        assertEquals(listOf(2L), after.map { it.index.index })
    }

    @Test
    fun `stopping issues no more ticks`() {
        val (stopping, _) = run(
            SimulationSession.create(simulationId),
            SessionCommand.Start, SessionCommand.AdvanceTick, SessionCommand.RequestStop,
        )

        assertEquals(rejected, SessionReducer.apply(stopping, SessionCommand.AdvanceTick))
        val (stopped, _) = run(stopping, SessionCommand.ConfirmStopped)
        assertEquals(SessionStatus.STOPPED, stopped.status)
        assertEquals(LogicalTick(0), stopped.lastIssuedTick)
    }

    @Test
    fun `reset is a new session with a new id starting again at tick 0`() {
        val (old, _) = run(
            SimulationSession.create(simulationId),
            SessionCommand.Start, SessionCommand.AdvanceTick, SessionCommand.AdvanceTick,
        )

        // INV-007: reset never rewinds the old timeline; it creates a new one.
        val reset = SimulationSession.create(SimulationId("sim-2"), old.tickDurationMillis)
        val (_, ticks) = run(reset, SessionCommand.Start, SessionCommand.AdvanceTick)

        assertEquals(LogicalTick(1), old.lastIssuedTick)
        assertEquals(listOf(Tick(SimulationId("sim-2"), LogicalTick(0), 1_000)), ticks)
    }

    @Test
    fun `same session and command always give the same result`() {
        val running = sessionIn(SessionStatus.RUNNING)
        assertEquals(
            SessionReducer.apply(running, SessionCommand.AdvanceTick),
            SessionReducer.apply(running, SessionCommand.AdvanceTick),
        )
    }
}
