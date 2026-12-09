package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

/** P1-03b: population cap, uniqueness and stable order (SIM-004, NFR-009). */
class ScenarioFixtureTest {

    private val simulationId = SimulationId("sim-1")

    /**
     * A parked aircraft number [n] spawning at [tick]. Id AC-nnnn; callsign from [callsignNumber]
     * (defaults to n). Callsigns only have 3 digits, so numbers 1000+ use prefix SIB instead of SIA.
     */
    private fun aircraft(n: Int, tick: Long = 0, callsignNumber: Int = n) = RegisterAircraft(
        id = AircraftId("AC-%04d".format(n)),
        callsign = Callsign("SI" + ('A' + callsignNumber / 1000) + "%03d".format(callsignNumber % 1000)),
        spawnTick = LogicalTick(tick),
        phase = AircraftPhase.PARKED,
        position = Position(0.0, 0.0, 0.0),
        velocity = Velocity.STATIONARY,
    )

    private fun ids(fixture: ScenarioFixture) = fixture.registrations.map { it.id.value }

    // ---- Stable order ----

    @Test
    fun `of sorts by spawn tick first`() {
        val fixture = ScenarioFixture.of(simulationId, listOf(aircraft(1, tick = 30), aircraft(2, tick = 10), aircraft(3, tick = 20)))

        assertEquals(listOf("AC-0002", "AC-0003", "AC-0001"), ids(fixture))
    }

    @Test
    fun `of sorts aircraft with the same spawn tick by id`() {
        val fixture = ScenarioFixture.of(simulationId, listOf(aircraft(10, tick = 5), aircraft(2, tick = 5), aircraft(7, tick = 5)))

        // Zero-padded ids, so text order is also number order: AC-0002 < AC-0007 < AC-0010.
        assertEquals(listOf("AC-0002", "AC-0007", "AC-0010"), ids(fixture))
    }

    @Test
    fun `of gives the same order whatever the input order`() {
        val list = listOf(aircraft(1, tick = 3), aircraft(2, tick = 1), aircraft(3, tick = 3), aircraft(4, tick = 0))

        val expected = ScenarioFixture.of(simulationId, list)

        // Every rotation of the input list must give an equal fixture.
        for (shift in list.indices) {
            assertEquals(expected, ScenarioFixture.of(simulationId, list.drop(shift) + list.take(shift)), "rotation $shift")
        }
    }

    @Test
    fun `constructor accepts a list that is already in stable order`() {
        val sorted = listOf(aircraft(1, tick = 0), aircraft(2, tick = 0), aircraft(3, tick = 4))

        assertEquals(sorted, ScenarioFixture(simulationId, sorted).registrations)
    }

    @Test
    fun `constructor rejects a list that is out of order`() {
        val unsorted = listOf(aircraft(1, tick = 9), aircraft(2, tick = 0))

        // The constructor only checks; sorting is of()'s job.
        assertThrows<IllegalArgumentException> { ScenarioFixture(simulationId, unsorted) }
        assertDoesNotThrow { ScenarioFixture.of(simulationId, unsorted) }
    }

    @Test
    fun `constructor rejects same-tick aircraft out of id order`() {
        assertThrows<IllegalArgumentException> {
            ScenarioFixture(simulationId, listOf(aircraft(2, tick = 0), aircraft(1, tick = 0)))
        }
    }

    // ---- Population cap ----

    @Test
    fun `an empty scenario is rejected`() {
        assertThrows<IllegalArgumentException> { ScenarioFixture(simulationId, emptyList()) }
        assertThrows<IllegalArgumentException> { ScenarioFixture.of(simulationId, emptyList()) }
    }

    @Test
    fun `one aircraft is the smallest population`() {
        assertEquals(1, ScenarioFixture.of(simulationId, listOf(aircraft(1))).registrations.size)
    }

    @Test
    fun `999 aircraft is the largest population`() {
        val fixture = ScenarioFixture.of(simulationId, (1..999).map { aircraft(it) })

        assertEquals(ScenarioFixture.MAX_POPULATION, fixture.registrations.size)
    }

    @Test
    fun `1000 aircraft is over the cap`() {
        // All 1000 have unique ids and callsigns, so only the cap can be what fails.
        assertThrows<IllegalArgumentException> { ScenarioFixture.of(simulationId, (1..1000).map { aircraft(it) }) }
    }

    // ---- Uniqueness ----

    @Test
    fun `duplicate aircraft id is rejected`() {
        // Same id AC-0001, different callsigns (SIA001, SIA002) and ticks.
        val duplicateId = listOf(aircraft(1, tick = 0, callsignNumber = 1), aircraft(1, tick = 5, callsignNumber = 2))

        assertThrows<IllegalArgumentException> { ScenarioFixture.of(simulationId, duplicateId) }
    }

    @Test
    fun `duplicate aircraft id at the same tick is rejected`() {
        // Same tick and id: these compare equal in the stable order, so the order check alone must not let it through.
        val duplicateId = listOf(aircraft(1, callsignNumber = 1), aircraft(1, callsignNumber = 2))

        assertThrows<IllegalArgumentException> { ScenarioFixture.of(simulationId, duplicateId) }
    }

    @Test
    fun `duplicate callsign is rejected`() {
        // Different ids AC-0001 and AC-0002, both callsign SIA001.
        val duplicateCallsign = listOf(aircraft(1, callsignNumber = 1), aircraft(2, callsignNumber = 1))

        assertThrows<IllegalArgumentException> { ScenarioFixture.of(simulationId, duplicateCallsign) }
    }

    @Test
    fun `the fixture keeps the simulation id`() {
        assertEquals(simulationId, ScenarioFixture.of(simulationId, listOf(aircraft(1))).simulationId)
    }
}
