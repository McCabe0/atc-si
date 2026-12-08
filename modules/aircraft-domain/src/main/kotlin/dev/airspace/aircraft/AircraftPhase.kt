package dev.airspace.aircraft

/**
 * Fictional lifecycle phases (ADR-004, domain-model.md). Not a real aviation procedure.
 * Legal moves between phases are defined only by [AircraftReducer], not here.
 */
enum class AircraftPhase {
    PARKED,
    TAXIING,
    AWAITING_TAKEOFF,
    TAKING_OFF,
    CLIMBING,
    CRUISING,
    DESCENDING,
    APPROACHING,
    AWAITING_LANDING,
    LANDING,
    LANDED,
}
