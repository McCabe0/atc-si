package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.AircraftState
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId

data class RegisterAircraft(
    val id: AircraftId,
    val callsign: Callsign,
    val spawnTick: LogicalTick,
    val phase: AircraftPhase,
    val position: Position,
    val velocity: Velocity,
) {
    init {
        require(phase in STARTING_PHASES) { "phase $phase is not a starting phase" }
        require(phase != AircraftPhase.PARKED || position.altitudeMetres == 0.0) {
            "a PARKED aircraft must be at altitude 0, was ${position.altitudeMetres}"
        }
    }

    /**
     * The aircraft's first snapshot: version 0, no outstanding request, lastTick = [spawnTick].
     * With the P1-02 rule (TickElapsed must be > lastTick) it first moves on spawnTick + 1.
     */
    fun toInitialState(simulationId: SimulationId): AircraftState =
        AircraftState(
            simulationId = simulationId,
            id = id,
            callsign = callsign,
            version = 0,
            position = position,
            velocity = velocity,
            phase = phase,
            lastTick = spawnTick,
            outstandingRequest = null,
        )

    companion object {
        val STARTING_PHASES: Set<AircraftPhase> = setOf(
            AircraftPhase.PARKED,
            AircraftPhase.CRUISING,
            AircraftPhase.DESCENDING,
            AircraftPhase.APPROACHING,
        )
    }
}
