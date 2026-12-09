package dev.airspace.scenario

import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.SimulationId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** P1-03d: config validation and seeded, reproducible generation (ADR-026, SIM-004, SIM-005). */
class RandomScenarioTest {

    private val simulationId = SimulationId("sim-1")
    private val config = ScenarioConfig(population = 50, spawnWindowTicks = 30, departureShare = 0.4)

    private fun generate(seed: Long = 42, config: ScenarioConfig = this.config) =
        RandomScenario.generate(simulationId, config, seed)

    // ---- Reproducibility ----

    @Test
    fun `same seed and config give an equal fixture and digest`() {
        val first = generate(seed = 42)
        val second = generate(seed = 42)

        assertEquals(first, second)
        assertEquals(first.digest(), second.digest())
    }

    @Test
    fun `a different seed gives a different fixture`() {
        assertNotEquals(generate(seed = 1).digest(), generate(seed = 2).digest())
    }

    @Test
    fun `golden digest for seed 42 never changes by accident`() {
        // Pinned 2026-12-09. If this fails, generation changed: a draw was reordered or added, the
        // config defaults changed, or the JDK changed SplittableRandom. If the change is deliberate,
        // check the new fixture looks right, then update this value and note it in progress.md.
        assertEquals(GOLDEN_DIGEST_SEED_42, generate(seed = 42).digest())
    }

    @Test
    fun `growing the population does not change the aircraft that already existed`() {
        // One stream per aircraft: aircraft #7 is the same whether there are 10 or 20 aircraft.
        // Compare by id: list order is by spawn tick, so positions in the list can shift.
        val small = generate(config = config.copy(population = 10)).registrations.associateBy { it.id }
        val large = generate(config = config.copy(population = 20)).registrations.associateBy { it.id }

        for ((id, registration) in small) {
            assertEquals(registration, large[id], "$id changed when the population grew")
        }
        assertEquals(20, large.size)
    }

    @Test
    fun `each aircraft stream depends only on seed and index`() {
        assertEquals(RandomScenario.streamFor(7, 3).nextLong(), RandomScenario.streamFor(7, 3).nextLong())
        assertNotEquals(RandomScenario.streamFor(7, 3).nextLong(), RandomScenario.streamFor(7, 4).nextLong())
        assertNotEquals(RandomScenario.streamFor(7, 3).nextLong(), RandomScenario.streamFor(8, 3).nextLong())
    }

    // ---- Generated values ----

    @Test
    fun `population, ids and callsigns follow the numbering rule`() {
        val fixture = generate(config = config.copy(population = 12, callsignPrefix = "TST"))

        assertEquals(12, fixture.registrations.size)
        assertEquals((1..12).map { "AC-" + it.toString().padStart(4, '0') }.toSet(), fixture.registrations.map { it.id.value }.toSet())
        assertEquals((1..12).map { "TST" + it.toString().padStart(3, '0') }.toSet(), fixture.registrations.map { it.callsign.value }.toSet())
    }

    @Test
    fun `every generated value is within the configured ranges`() {
        val fixture = generate(config = config.copy(population = 999))
        val half = config.areaHalfWidthMetres

        for (r in fixture.registrations) {
            assertTrue(r.spawnTick.index in 0 until config.spawnWindowTicks, "${r.id} spawn tick ${r.spawnTick}")
            assertTrue(r.position.xMetres >= -half && r.position.xMetres < half, "${r.id} x")
            assertTrue(r.position.yMetres >= -half && r.position.yMetres < half, "${r.id} y")
            if (r.phase == AircraftPhase.PARKED) {
                assertEquals(0.0, r.position.altitudeMetres, "${r.id} departure altitude")
                assertEquals(Velocity.STATIONARY, r.velocity, "${r.id} departure velocity")
            } else {
                assertTrue(r.phase in setOf(AircraftPhase.CRUISING, AircraftPhase.DESCENDING, AircraftPhase.APPROACHING))
                assertTrue(r.position.altitudeMetres in config.airborneAltitudeMetres, "${r.id} altitude")
                assertTrue(r.velocity.groundSpeedMetresPerSecond in config.airborneSpeedMetresPerSecond, "${r.id} speed")
                assertTrue(r.velocity.headingDegrees >= 0.0 && r.velocity.headingDegrees < 360.0, "${r.id} heading")
            }
        }
    }

    @Test
    fun `every generated aircraft gives a valid initial state`() {
        // AircraftState checks its own invariants; none may be broken by generation.
        generate(config = config.copy(population = 999)).registrations.forEach { it.toInitialState(simulationId) }
    }

    @Test
    fun `a large population contains departures and every arrival phase`() {
        val phases = generate(config = config.copy(population = 999)).registrations.map { it.phase }.toSet()

        assertEquals(setOf(AircraftPhase.PARKED, AircraftPhase.CRUISING, AircraftPhase.DESCENDING, AircraftPhase.APPROACHING), phases)
    }

    @Test
    fun `departure share 1 gives only departures and 0 gives none`() {
        val allDepartures = generate(config = config.copy(departureShare = 1.0)).registrations
        val noDepartures = generate(config = config.copy(departureShare = 0.0)).registrations

        assertTrue(allDepartures.all { it.phase == AircraftPhase.PARKED })
        assertTrue(noDepartures.none { it.phase == AircraftPhase.PARKED })
    }

    @Test
    fun `a spawn window of one tick puts everyone at tick 0`() {
        assertTrue(generate(config = config.copy(spawnWindowTicks = 1)).registrations.all { it.spawnTick.index == 0L })
    }

    // ---- Config validation ----

    @Test
    fun `valid config at the edges is accepted`() {
        ScenarioConfig(population = 1, spawnWindowTicks = 1, departureShare = 0.0)
        ScenarioConfig(population = ScenarioFixture.MAX_POPULATION, spawnWindowTicks = 1, departureShare = 1.0)
        ScenarioConfig(population = 1, spawnWindowTicks = 1, departureShare = 0.5, airborneAltitudeMetres = 0.0..1.0)
    }

    @Test
    fun `population outside 1 to 999 is rejected`() {
        for (population in listOf(0, -1, ScenarioFixture.MAX_POPULATION + 1)) {
            assertThrows<IllegalArgumentException>("population $population") { config.copy(population = population) }
        }
    }

    @Test
    fun `spawn window must be positive`() {
        assertThrows<IllegalArgumentException> { config.copy(spawnWindowTicks = 0) }
        assertThrows<IllegalArgumentException> { config.copy(spawnWindowTicks = -5) }
    }

    @Test
    fun `departure share must be a fraction`() {
        for (share in listOf(-0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertThrows<IllegalArgumentException>("share $share") { config.copy(departureShare = share) }
        }
    }

    @Test
    fun `area half width must be finite and positive`() {
        for (half in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertThrows<IllegalArgumentException>("half $half") { config.copy(areaHalfWidthMetres = half) }
        }
    }

    @Test
    fun `airborne ranges must be finite, not negative and have start below end`() {
        val bad = listOf(
            3_000.0..3_000.0, // single value: nextDouble(origin, bound) would throw
            5_000.0..1_000.0, // reversed
            -10.0..1_000.0, // negative
            Double.NaN..1_000.0,
            0.0..Double.POSITIVE_INFINITY,
        )
        for (range in bad) {
            assertThrows<IllegalArgumentException>("altitude $range") { config.copy(airborneAltitudeMetres = range) }
            assertThrows<IllegalArgumentException>("speed $range") { config.copy(airborneSpeedMetresPerSecond = range) }
        }
    }

    @Test
    fun `callsign prefix must be exactly 3 uppercase letters`() {
        for (prefix in listOf("sim", "SI", "SIMS", "S1M", "")) {
            assertThrows<IllegalArgumentException>("prefix '$prefix'") { config.copy(callsignPrefix = prefix) }
        }
    }

    private companion object {
        const val GOLDEN_DIGEST_SEED_42 = "8dc18b81dc25f7f3d76df0978546a859a5919779122b5c361f45b7f294394243"
    }
}
