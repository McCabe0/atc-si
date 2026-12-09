package dev.airspace.scenario

import dev.airspace.clock.SimulationId
import java.security.MessageDigest

/**
 * A validated set of aircraft registrations for one session, in a stable order (NFR-009):
 * by spawnTick, then aircraft id. Build one with [of], which sorts; the constructor only checks.
 *
 * Both a hand-written scheduled list and [RandomScenario] end up here, so validation lives in one place.
 *
 * Ticket: docs/implementation/tickets/P1-03-scenario-generator.md, sub-tickets P1-03b (validation,
 * ordering) and P1-03c (digest).
 */
data class ScenarioFixture(
    val simulationId: SimulationId,
    val registrations: List<RegisterAircraft>,
) {
    init {
        require(registrations.isNotEmpty()) { "a scenario needs at least one aircraft" }
        require(registrations.size <= MAX_POPULATION) {
            "a scenario can have at most $MAX_POPULATION aircraft, got ${registrations.size}"
        }

        val duplicateIds = duplicatesOf(registrations.map { it.id.value })
        require(duplicateIds.isEmpty()) { "aircraft ids must be unique, duplicated: $duplicateIds" }

        val duplicateCallsigns = duplicatesOf(registrations.map { it.callsign.value })
        require(duplicateCallsigns.isEmpty()) { "callsigns must be unique, duplicated: $duplicateCallsigns" }

        val outOfOrder = registrations.zipWithNext().firstOrNull { (a, b) -> STABLE_ORDER.compare(a, b) >= 0 }
        require(outOfOrder == null) {
            "registrations must be ordered by spawn tick, then id (use ScenarioFixture.of to sort); " +
                "${outOfOrder?.first?.id?.value} comes before ${outOfOrder?.second?.id?.value}"
        }
    }

    /**
     * SHA-256 (lowercase hex) of a canonical text form: the proof that "same input, same fixture"
     * holds across runs and machines (ADR-026 acceptance evidence), not just within one JVM.
     *
     * Canonical form: first line the simulation id; then one line per registration, in list order,
     * fields separated by '|':
     *   id|callsign|spawnTick|phase|x|y|alt|speed|heading|verticalSpeed
     * Doubles via `toString()` (exact round-trip on the JVM), so the digest changes if any value changes.
     */
    fun digest(): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(canonicalText().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /** The text [digest] hashes. Every line ends in '\n' (appendLine), on every OS. */
    private fun canonicalText(): String = buildString {
        appendLine(simulationId.value)
        for (r in registrations) {
            // `.value` / `.index`, not the value classes: their toString() is "AircraftId(value=...)".
            val fields = listOf(
                r.id.value,
                r.callsign.value,
                r.spawnTick.index,
                r.phase.name,
                r.position.xMetres,
                r.position.yMetres,
                r.position.altitudeMetres,
                r.velocity.groundSpeedMetresPerSecond,
                r.velocity.headingDegrees,
                r.velocity.verticalSpeedMetresPerSecond,
            )
            appendLine(fields.joinToString("|"))
        }
    }

    companion object {
        /** SIM-004 cap. Also the limit of 3-digit callsign numbers (owner decision 2026-12-09). */
        const val MAX_POPULATION: Int = 999

        /**
         * The one definition of "stable order": spawn tick, then aircraft id. Used by both `init` and
         * [of]. Lives in the companion so it exists before any instance: a class property declared
         * below `init` would still be null when `init` runs.
         */
        private val STABLE_ORDER: Comparator<RegisterAircraft> =
            compareBy<RegisterAircraft>({ it.spawnTick.index }, { it.id.value })

        /** Sorts into the stable order, then validates via the constructor. */
        fun of(simulationId: SimulationId, registrations: List<RegisterAircraft>): ScenarioFixture =
            ScenarioFixture(simulationId, registrations.sortedWith(STABLE_ORDER))

        /** Values that appear more than once in [values], each listed once. */
        private fun duplicatesOf(values: List<String>): Set<String> =
            values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    }
}
