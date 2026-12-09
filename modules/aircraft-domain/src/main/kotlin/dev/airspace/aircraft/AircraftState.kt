package dev.airspace.aircraft

import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId

/**
 * Immutable snapshot of one aircraft (ADR-004). Only the aircraft's own mailbox (P1-04) ever
 * produces the next snapshot, via [AircraftReducer]; nobody mutates one in place.
 *
 * @property version 0 for a new aircraft; increases by exactly 1 on every accepted transition; unchanged on rejection.
 *   Later used for stale-command detection and telemetry ordering.
 * @property lastTick tick of the most recent accepted input.
 * @property outstandingRequest the permission request this aircraft is waiting for, if any.
 */
data class AircraftState(
    val simulationId: SimulationId,
    val id: AircraftId,
    val callsign: Callsign,
    val version: Long,
    val phase: AircraftPhase,
    val position: Position,
    val velocity: Velocity,
    val lastTick: LogicalTick,
    val outstandingRequest: RequestId?,
) {
    init {
        require(version >= 0) { "version must be >= 0 (a new aircraft starts at 0), was $version" }
        val isAwaitingPermission = phase == AircraftPhase.AWAITING_TAKEOFF || phase == AircraftPhase.AWAITING_LANDING
        val hasOutstandingRequest = outstandingRequest != null
        require(isAwaitingPermission == hasOutstandingRequest) {
            "outstandingRequest must be set exactly in AWAITING_TAKEOFF/AWAITING_LANDING; " +
                "phase=$phase, outstandingRequest=$outstandingRequest"
        }

        // One-way rule: IF a ground phase THEN altitude 0. Other phases may be at any altitude
        // (AWAITING_TAKEOFF and TAKING_OFF are on the runway; movement arrives in P1-02).
        val isGroundPhase = phase == AircraftPhase.PARKED ||
            phase == AircraftPhase.TAXIING ||
            phase == AircraftPhase.LANDED
        require(!isGroundPhase || position.altitudeMetres == 0.0) {
            "phase $phase must be at altitude 0, was ${position.altitudeMetres}"
        }
    }
}
