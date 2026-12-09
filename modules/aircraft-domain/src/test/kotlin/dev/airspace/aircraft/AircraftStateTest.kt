package dev.airspace.aircraft

import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

/** P1-01: snapshot invariants that must hold for every AircraftState (ADR-004). */
class AircraftStateTest {

    private val awaitingPhases = setOf(AircraftPhase.AWAITING_TAKEOFF, AircraftPhase.AWAITING_LANDING)
    private val groundPhases = setOf(AircraftPhase.PARKED, AircraftPhase.TAXIING, AircraftPhase.LANDED)

    /** Satisfies the request invariant for any phase, so altitude tests can vary only the altitude. */
    private fun requestFor(phase: AircraftPhase) = if (phase in awaitingPhases) RequestId("AC-0001-R1") else null

    /** A valid aircraft except for what the test overrides. */
    private fun state(
        phase: AircraftPhase,
        outstandingRequest: RequestId?,
        version: Long = 0,
        altitudeMetres: Double = 0.0,
    ) = AircraftState(
        simulationId = SimulationId("sim-1"),
        id = AircraftId("AC-0001"),
        callsign = Callsign("AIR123"),
        version = version,
        phase = phase,
        position = Position(0.0, 0.0, altitudeMetres),
        velocity = Velocity.STATIONARY,
        lastTick = LogicalTick(0),
        outstandingRequest = outstandingRequest,
    )

    @Test
    fun `awaiting phases require an outstanding request`() {
        for (phase in awaitingPhases) {
            assertThrows<IllegalArgumentException>("$phase without request") { state(phase, outstandingRequest = null) }
            assertDoesNotThrow("$phase with request") { state(phase, RequestId("AC-0001-R1")) }
        }
    }

    @Test
    fun `every other phase must not carry an outstanding request`() {
        // Loop over all phases: a phase added later is covered automatically.
        for (phase in AircraftPhase.entries - awaitingPhases) {
            assertThrows<IllegalArgumentException>("$phase with request") { state(phase, RequestId("AC-0001-R1")) }
            assertDoesNotThrow("$phase without request") { state(phase, outstandingRequest = null) }
        }
    }

    @Test
    fun `copy runs the invariant too`() {
        // The reducer builds the next snapshot with copy(); a forgotten request clear must fail loudly.
        val awaiting = state(AircraftPhase.AWAITING_TAKEOFF, RequestId("AC-0001-R1"))

        assertThrows<IllegalArgumentException> { awaiting.copy(phase = AircraftPhase.TAKING_OFF) }
        assertDoesNotThrow { awaiting.copy(phase = AircraftPhase.TAKING_OFF, outstandingRequest = null) }
    }

    @Test
    fun `ground phases must be at altitude zero`() {
        for (phase in groundPhases) {
            assertDoesNotThrow("$phase at 0 m") { state(phase, requestFor(phase), altitudeMetres = 0.0) }
            assertThrows<IllegalArgumentException>("$phase at 0.1 m") { state(phase, requestFor(phase), altitudeMetres = 0.1) }
            assertThrows<IllegalArgumentException>("$phase at 3000 m") { state(phase, requestFor(phase), altitudeMetres = 3000.0) }
        }
    }

    @Test
    fun `other phases may be on the ground or airborne`() {
        // One-way rule: only ground phases are constrained. AWAITING_TAKEOFF/TAKING_OFF sit on the
        // runway at 0 m, and in P1-01 the reducer does not move aircraft, so CLIMBING at 0 m is legal.
        for (phase in AircraftPhase.entries - groundPhases) {
            assertDoesNotThrow("$phase at 0 m") { state(phase, requestFor(phase), altitudeMetres = 0.0) }
            assertDoesNotThrow("$phase at 3000 m") { state(phase, requestFor(phase), altitudeMetres = 3000.0) }
        }
    }

    @Test
    fun `version must not be negative and a new aircraft starts at zero`() {
        assertThrows<IllegalArgumentException> { state(AircraftPhase.PARKED, null, version = -1) }
        assertDoesNotThrow { state(AircraftPhase.PARKED, null, version = 0) }
    }
}
