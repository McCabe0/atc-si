package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId

/**
 * Small known fixtures (simulation-clock.md) for tests and demos. Scheduled ones are written by
 * hand as a list of [RegisterAircraft] passed to [ScenarioFixture.of]. Weather fixture comes with
 * the weather tickets.
 *
 * Ticket: docs/implementation/tickets/P1-03-scenario-generator.md, sub-ticket P1-03e.
 */
object Fixtures {

    /** Two PARKED aircraft spawning at the same tick: they will compete for the runway (P2). */
    fun twoCompetingDepartures(simulationId: SimulationId): ScenarioFixture =
        ScenarioFixture.of(
            simulationId,
            listOf(
                parked(1, Position(0.0, 0.0, 0.0)),
                parked(2, Position(50.0, 0.0, 0.0)),
            ),
        )

    /**
     * Two CRUISING aircraft at 3000 m on crossing headings (toy conflict input, P3): A flies east
     * from (-5000, 0), B flies north from (0, -5000), both at 100 m/s, so both reach the origin
     * after exactly 50 s.
     */
    fun crossingPaths(simulationId: SimulationId): ScenarioFixture =
        ScenarioFixture.of(
            simulationId,
            listOf(
                cruising(1, Position(-5_000.0, 0.0, 3_000.0), headingDegrees = 90.0),
                cruising(2, Position(0.0, -5_000.0, 3_000.0), headingDegrees = 0.0),
            ),
        )

    /** The MVP acceptance population: 100 aircraft, mixed departures and arrivals, from [seed]. */
    fun mixed100(simulationId: SimulationId, seed: Long): ScenarioFixture =
        RandomScenario.generate(
            simulationId,
            ScenarioConfig(population = 100, spawnWindowTicks = 60, departureShare = 0.5),
            seed,
        )

    private fun parked(number: Int, position: Position) =
        RegisterAircraft(idOf(number), callsignOf(number), LogicalTick(0), AircraftPhase.PARKED, position, Velocity.STATIONARY)

    private fun cruising(number: Int, position: Position, headingDegrees: Double) =
        RegisterAircraft(
            idOf(number), callsignOf(number), LogicalTick(0), AircraftPhase.CRUISING, position,
            Velocity(groundSpeedMetresPerSecond = 100.0, headingDegrees = headingDegrees, verticalSpeedMetresPerSecond = 0.0),
        )

    private fun idOf(number: Int) = AircraftId("AC-" + number.toString().padStart(4, '0'))

    private fun callsignOf(number: Int) = Callsign("FIX" + number.toString().padStart(3, '0'))
}
