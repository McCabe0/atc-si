package dev.airspace.aircraft

import dev.airspace.clock.LogicalTick
import dev.airspace.clock.Tick

/**
 * Everything that can happen to an aircraft, as data (ADR-004). Each input carries the logical
 * tick it belongs to. Sealed: `when (input)` must handle every case, and the compiler checks it.
 *
 * In P1-01 these are explicit triggers. Later, movement (P1-02/P1-05) decides when e.g.
 * [ReachCruise] happens, and Kafka replies (P2) produce the permission inputs.
 */
sealed interface AircraftInput {
    val tick: LogicalTick

    data class StartTaxi(override val tick: LogicalTick) : AircraftInput

    /** Arrived at the runway hold; asks for takeoff permission under [requestId]. */
    data class ReachRunwayHold(override val tick: LogicalTick, val requestId: RequestId) : AircraftInput

    /** Simulated tower reply. Valid only if [requestId] matches the outstanding request. */
    data class TakeoffPermissionGranted(override val tick: LogicalTick, val requestId: RequestId) : AircraftInput

    data class LiftOff(override val tick: LogicalTick) : AircraftInput

    data class ReachCruise(override val tick: LogicalTick) : AircraftInput

    data class BeginDescent(override val tick: LogicalTick) : AircraftInput

    data class BeginApproach(override val tick: LogicalTick) : AircraftInput

    /** Arrived at the landing hold point; asks for landing permission under [requestId]. */
    data class ReachLandingHold(override val tick: LogicalTick, val requestId: RequestId) : AircraftInput

    /** Simulated tower reply. Valid only if [requestId] matches the outstanding request. */
    data class LandingPermissionGranted(override val tick: LogicalTick, val requestId: RequestId) : AircraftInput

    data class Touchdown(override val tick: LogicalTick) : AircraftInput

    /** Toy go-around (domain-model.md): LANDING back to APPROACHING. */
    data class GoAround(override val tick: LogicalTick) : AircraftInput

    /**
     * P1-02: simulated time passed. Moves the aircraft by its velocity for [clockTick].durationMillis;
     * does not change the phase. Rejected if older than lastTick (STALE_TICK) or from another
     * session (WRONG_SESSION).
     */
    data class TickElapsed(val clockTick: Tick) : AircraftInput {
        override val tick: LogicalTick get() = clockTick.index
    }
}
