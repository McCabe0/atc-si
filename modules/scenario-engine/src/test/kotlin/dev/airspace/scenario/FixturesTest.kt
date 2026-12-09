package dev.airspace.scenario

import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Motion
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** P1-03e: the named fixtures later tickets rely on. */
class FixturesTest {

    private val simulationId = SimulationId("sim-1")

    @Test
    fun `two competing departures are both parked at tick 0`() {
        val registrations = Fixtures.twoCompetingDepartures(simulationId).registrations

        assertEquals(2, registrations.size)
        assertTrue(registrations.all { it.phase == AircraftPhase.PARKED && it.spawnTick == LogicalTick(0) })
        assertEquals(2, registrations.map { it.position }.toSet().size, "they must not share a position")
    }

    @Test
    fun `crossing paths meet at the origin after 50 seconds at the same altitude`() {
        val registrations = Fixtures.crossingPaths(simulationId).registrations

        assertEquals(2, registrations.size)
        for (r in registrations) {
            val after50s = Motion.advance(r.position, r.velocity, seconds = 50.0)
            assertEquals(0.0, after50s.xMetres, 1e-9, "${r.id} x")
            assertEquals(0.0, after50s.yMetres, 1e-9, "${r.id} y")
            assertEquals(3_000.0, after50s.altitudeMetres, 1e-9, "${r.id} altitude")
        }
    }

    @Test
    fun `crossing paths are apart before they meet`() {
        val (a, b) = Fixtures.crossingPaths(simulationId).registrations
        val after25s = listOf(a, b).map { Motion.advance(it.position, it.velocity, seconds = 25.0) }

        // Half way, each is 2500 m from the origin on a different axis: not a trivial "already together" fixture.
        assertTrue(after25s[0] != after25s[1])
    }

    @Test
    fun `mixed 100 has 100 aircraft with departures and arrivals`() {
        val phases = Fixtures.mixed100(simulationId, seed = 7).registrations.map { it.phase }

        assertEquals(100, phases.size)
        assertTrue(AircraftPhase.PARKED in phases, "at least one departure")
        assertTrue(phases.any { it != AircraftPhase.PARKED }, "at least one arrival")
    }

    @Test
    fun `mixed 100 is reproducible from its seed`() {
        assertEquals(
            Fixtures.mixed100(simulationId, seed = 7).digest(),
            Fixtures.mixed100(simulationId, seed = 7).digest(),
        )
    }

    @Test
    fun `every fixture gives valid initial aircraft states`() {
        val fixtures = listOf(
            Fixtures.twoCompetingDepartures(simulationId),
            Fixtures.crossingPaths(simulationId),
            Fixtures.mixed100(simulationId, seed = 7),
        )
        fixtures.flatMap { it.registrations }.forEach { it.toInitialState(simulationId) }
    }
}
