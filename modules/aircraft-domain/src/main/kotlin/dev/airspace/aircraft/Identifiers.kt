package dev.airspace.aircraft

// Typed identities (domain-model.md). Each wraps a String but is its own type, so an AircraftId
// can never be passed where a RequestId is expected. Validation checks format only: uniqueness
// is enforced where IDs are created and registered, not by the type.

private val ID_FORMAT = Regex("[A-Za-z0-9-]+")

/** One simulation session. A reset creates a new SimulationId (simulation-clock.md). */
@JvmInline
value class SimulationId(val value: String) {
    init {
        require(ID_FORMAT.matches(value)) { "SimulationId must be letters, digits or '-', was '$value'" }
    }
}

/** Stable key of one simulated aircraft within a session. Later the Kafka record key. */
@JvmInline
value class AircraftId(val value: String) {
    init {
        require(ID_FORMAT.matches(value)) { "AircraftId must be letters, digits or '-', was '$value'" }
        require(value.length <= MAX_LENGTH) { "AircraftId must be at most $MAX_LENGTH characters, was ${value.length}" }
    }

    companion object {
        const val MAX_LENGTH = 20
    }
}

/** Correlates a permission request with its reply. One per request, never reused. */
@JvmInline
value class RequestId(val value: String) {
    init {
        require(ID_FORMAT.matches(value)) { "RequestId must be letters, digits or '-', was '$value'" }
    }
}

/**
 * Display label, exactly 3 uppercase letters then 3 digits (e.g. "AIR123").
 * Not an identity: two aircraft may show the same callsign.
 */
@JvmInline
value class Callsign(val value: String) {
    init {
        require(FORMAT.matches(value)) { "Callsign must be 3 uppercase letters + 3 digits, was '$value'" }
    }

    private companion object {
        val FORMAT = Regex("[A-Z]{3}[0-9]{3}")
    }
}
