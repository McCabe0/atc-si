package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import java.util.SplittableRandom

/**
 * Settings for [RandomScenario]. Units in the names (metres, metres/second, ticks).
 *
 * @property population number of aircraft, 1..[ScenarioFixture.MAX_POPULATION].
 * @property spawnWindowTicks aircraft spawn at a tick in [0, spawnWindowTicks); must be > 0.
 * @property departureShare fraction in [0.0, 1.0] that start PARKED; the rest start airborne.
 * @property areaHalfWidthMetres x and y are drawn from [-half, +half); must be finite and > 0.
 * @property airborneAltitudeMetres altitude range for arrivals; finite, >= 0, start < end.
 * @property airborneSpeedMetresPerSecond ground-speed range for arrivals; finite, >= 0, start < end.
 * @property callsignPrefix 3 uppercase letters; callsign = prefix + 3-digit aircraft number (e.g. SIM001).
 *
 * Ticket: docs/implementation/tickets/P1-03-scenario-generator.md, sub-ticket P1-03d.
 */
data class ScenarioConfig(
    val population: Int,
    val spawnWindowTicks: Long,
    val departureShare: Double,
    val areaHalfWidthMetres: Double = 20_000.0,
    val airborneAltitudeMetres: ClosedFloatingPointRange<Double> = 1_000.0..10_000.0,
    val airborneSpeedMetresPerSecond: ClosedFloatingPointRange<Double> = 100.0..250.0,
    val callsignPrefix: String = "SIM",
) {
    init {
        require(population in 1..ScenarioFixture.MAX_POPULATION) {
            "population must be in 1..${ScenarioFixture.MAX_POPULATION}, was $population"
        }
        require(spawnWindowTicks > 0) { "spawnWindowTicks must be > 0, was $spawnWindowTicks" }
        // `in` is false for NaN, so NaN is rejected here too.
        require(departureShare in 0.0..1.0) { "departureShare must be in [0.0, 1.0], was $departureShare" }
        require(areaHalfWidthMetres.isFinite() && areaHalfWidthMetres > 0.0) {
            "areaHalfWidthMetres must be finite and > 0, was $areaHalfWidthMetres"
        }
        requireDrawableRange("airborneAltitudeMetres", airborneAltitudeMetres)
        requireDrawableRange("airborneSpeedMetresPerSecond", airborneSpeedMetresPerSecond)
        require(PREFIX_FORMAT.matches(callsignPrefix)) {
            "callsignPrefix must be 3 uppercase letters, was '$callsignPrefix'"
        }
    }

    private companion object {
        val PREFIX_FORMAT = Regex("[A-Z]{3}")

        /**
         * Finite, not negative, and start strictly below end: SplittableRandom.nextDouble(origin, bound)
         * throws when origin == bound, so a single-value range would pass a `<=` check and then crash
         * generate(). NaN fails every comparison, so it is rejected by `isFinite()`.
         */
        fun requireDrawableRange(name: String, range: ClosedFloatingPointRange<Double>) {
            require(range.start.isFinite() && range.endInclusive.isFinite()) { "$name must be finite, was $range" }
            require(range.start >= 0.0) { "$name must not be negative, was $range" }
            require(range.start < range.endInclusive) { "$name must have start < end, was $range" }
        }
    }
}

/**
 * Seeded random generation (ADR-026, SIM-005). Same (simulationId, config, seed) ⇒ equal fixture
 * and equal digest, on any machine.
 *
 * Rules:
 *  - No unseeded randomness: never `Random.Default`, `Math.random()` or a no-arg SplittableRandom.
 *  - One stream per aircraft ([streamFor]), not one shared stream: then aircraft #7's values do
 *    not change when the population grows or the generation order changes.
 *  - Aircraft number n (1-based) gets id `AC-nnnn` and callsign `prefix + nnn`, zero-padded with
 *    padStart, not String.format: format uses the default locale, which can change the digits.
 *  - Departures: PARKED, altitude 0, Velocity.STATIONARY. Arrivals: CRUISING, DESCENDING or
 *    APPROACHING, altitude/speed from the config ranges, any heading in [0, 360).
 *  - Return [ScenarioFixture.of], so the result is sorted and validated like a scheduled one.
 *
 * Ticket: docs/implementation/tickets/P1-03-scenario-generator.md, sub-ticket P1-03d.
 */
object RandomScenario {

    /** 0x9E3779B97F4A7C15 as a signed Long: the golden-ratio constant SplittableRandom uses internally. */
    private const val GOLDEN_GAMMA = -0x61c8864680b583ebL

    private val ARRIVAL_PHASES = listOf(AircraftPhase.CRUISING, AircraftPhase.DESCENDING, AircraftPhase.APPROACHING)

    fun generate(simulationId: SimulationId, config: ScenarioConfig, seed: Long): ScenarioFixture =
        ScenarioFixture.of(simulationId, (1..config.population).map { number -> aircraft(number, config, seed) })

    /**
     * Aircraft [number] from its own stream. The draws below happen in a FIXED order; reordering
     * them (or adding one in the middle) changes every generated scenario and the golden digest.
     * The two branches draw different amounts, which is fine: it is still the same per aircraft.
     */
    private fun aircraft(number: Int, config: ScenarioConfig, seed: Long): RegisterAircraft {
        val random = streamFor(seed, number)
        val spawnTick = LogicalTick(random.nextLong(config.spawnWindowTicks))
        val isDeparture = random.nextDouble() < config.departureShare
        val half = config.areaHalfWidthMetres
        val x = random.nextDouble(-half, half)
        val y = random.nextDouble(-half, half)

        val id = AircraftId("AC-" + number.toString().padStart(4, '0'))
        val callsign = Callsign(config.callsignPrefix + number.toString().padStart(3, '0'))

        if (isDeparture) {
            return RegisterAircraft(id, callsign, spawnTick, AircraftPhase.PARKED, Position(x, y, 0.0), Velocity.STATIONARY)
        }
        val phase = ARRIVAL_PHASES[random.nextInt(ARRIVAL_PHASES.size)]
        val altitude = random.nextDouble(config.airborneAltitudeMetres.start, config.airborneAltitudeMetres.endInclusive)
        val speed = random.nextDouble(
            config.airborneSpeedMetresPerSecond.start,
            config.airborneSpeedMetresPerSecond.endInclusive,
        )
        // [0, 360): exactly the range Velocity accepts. Vertical speed 0 for now; movement-driven
        // climb/descent profiles arrive with P1-05.
        val heading = random.nextDouble(0.0, 360.0)
        return RegisterAircraft(id, callsign, spawnTick, phase, Position(x, y, altitude), Velocity(speed, heading, 0.0))
    }

    /**
     * The independent random stream for aircraft [index] in a scenario seeded with [seed].
     * Depends only on (seed, index). SplittableRandom scrambles its seed, so neighbouring indices
     * still give unrelated streams.
     */
    internal fun streamFor(seed: Long, index: Int): SplittableRandom =
        SplittableRandom(seed xor (index.toLong() * GOLDEN_GAMMA))
}
