package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** P1-03a: one aircraft entering a scenario, and its first snapshot. */
class RegisterAircraftTest {

    private val simulationId = SimulationId("sim-1")

    /** A valid registration in [phase]: ground phases at altitude 0, others at 3000 m. */
    private fun registration(
        phase: AircraftPhase,
        altitudeMetres: Double = if (phase == AircraftPhase.PARKED) 0.0 else 3_000.0,
        spawnTick: Long = 7,
    ) = RegisterAircraft(
        id = AircraftId("AC-0001"),
        callsign = Callsign("SIM001"),
        spawnTick = LogicalTick(spawnTick),
        phase = phase,
        position = Position(100.0, 200.0, altitudeMetres),
        velocity = if (phase == AircraftPhase.PARKED) Velocity.STATIONARY else Velocity(150.0, 90.0, -5.0),
    )

    @Test
    fun `parked and airborne arrival phases are accepted as starting phases`() {
        for (phase in listOf(
            AircraftPhase.PARKED,
            AircraftPhase.CRUISING,
            AircraftPhase.DESCENDING,
            AircraftPhase.APPROACHING,
        )) {
            assertEquals(phase, registration(phase).phase)
        }
    }

    @Test
    fun `every other phase is rejected`() {
        for (phase in AircraftPhase.entries) {
            if (phase in RegisterAircraft.STARTING_PHASES) continue
            assertThrows<IllegalArgumentException>("$phase must not be a starting phase") {
                // Altitude 0 so only the phase rule can be what fails.
                registration(phase, altitudeMetres = 0.0)
            }
        }
    }

    @Test
    fun `the starting phase set is exactly parked plus the three arrival phases`() {
        assertEquals(
            setOf(AircraftPhase.PARKED, AircraftPhase.CRUISING, AircraftPhase.DESCENDING, AircraftPhase.APPROACHING),
            RegisterAircraft.STARTING_PHASES,
        )
    }

    @Test
    fun `a parked aircraft above the ground is rejected at registration`() {
        // Decision pinned here: fail when the registration is made, not later in toInitialState().
        // If you choose "fail later" instead, change this test to call toInitialState() inside assertThrows.
        assertThrows<IllegalArgumentException> { registration(AircraftPhase.PARKED, altitudeMetres = 500.0) }
    }

    @Test
    fun `initial state starts at version 0 with the spawn tick and no request`() {
        val registration = registration(AircraftPhase.DESCENDING, spawnTick = 12)

        val state = registration.toInitialState(simulationId)

        assertEquals(0, state.version)
        assertEquals(LogicalTick(12), state.lastTick)
        assertNull(state.outstandingRequest)
    }

    @Test
    fun `initial state copies identity, phase and motion from the registration`() {
        val registration = registration(AircraftPhase.APPROACHING)

        val state = registration.toInitialState(simulationId)

        assertEquals(simulationId, state.simulationId)
        assertEquals(registration.id, state.id)
        assertEquals(registration.callsign, state.callsign)
        assertEquals(registration.phase, state.phase)
        assertEquals(registration.position, state.position)
        assertEquals(registration.velocity, state.velocity)
    }

    @Test
    fun `every starting phase gives a valid initial state`() {
        // AircraftState checks its own invariants; this proves no starting phase can break them.
        for (phase in RegisterAircraft.STARTING_PHASES) {
            assertEquals(phase, registration(phase).toInitialState(simulationId).phase)
        }
    }
}
