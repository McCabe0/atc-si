package dev.airspace.aircraft

/**
 * Something the outside world should do because of a transition (ADR-004: effects described,
 * not performed). The reducer only returns these; an adapter later turns them into Kafka messages.
 * Keeping the reducer free of I/O is what makes it deterministic and trivially testable.
 */
sealed interface AircraftEffect {
    data class RequestTakeoffPermission(val aircraftId: AircraftId, val requestId: RequestId) : AircraftEffect

    data class RequestLandingPermission(val aircraftId: AircraftId, val requestId: RequestId) : AircraftEffect
}
