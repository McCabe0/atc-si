package dev.airspace.aircraft

// Fictional local Cartesian frame (domain-model.md). Units live in the property names so a
// reader never has to guess: metres, metres/second, degrees. No display units in the domain.
//
// Axis convention: +x east, +y north, altitude up from 0 (fictional ground level).
// Heading: degrees in [0, 360), 0 = +y (north), increasing clockwise (90 = +x, east).

/** A point in the fictional local frame. */
data class Position(
    val xMetres: Double,
    val yMetres: Double,
    val altitudeMetres: Double,
) {
    init {
        require(xMetres.isFinite()) { "xMetres must be finite, was $xMetres" }
        require(yMetres.isFinite()) { "yMetres must be finite, was $yMetres" }
        require(altitudeMetres.isFinite()) { "altitudeMetres must be finite, was $altitudeMetres" }
        require(altitudeMetres >= 0.0) { "altitudeMetres must not be negative, was $altitudeMetres" }
    }
}

data class Velocity(
    val groundSpeedMetresPerSecond: Double,
    val headingDegrees: Double,
    val verticalSpeedMetresPerSecond: Double,
) {
    init {
        require(groundSpeedMetresPerSecond.isFinite()) { "groundSpeedMetresPerSecond must be finite, was $groundSpeedMetresPerSecond" }
        require(groundSpeedMetresPerSecond >= 0.0 ) { "groundSpeedMetresPerSecond must be Positive, was $groundSpeedMetresPerSecond" }
        require(headingDegrees.isFinite()) { "headingDegrees must be finite, was $headingDegrees" }
        require(verticalSpeedMetresPerSecond.isFinite()) { "verticalSpeedMetresPerSecond must be finite, was $verticalSpeedMetresPerSecond" }
        require(headingDegrees in 0.0..<360.0) { "headingDegrees must between 0 - 360 excluding 360 , was $headingDegrees" }
    }

    companion object {
        val STATIONARY = Velocity(0.0, 0.0, 0.0)
    }
}

/**
 * Logical simulation time (ADR-009): a tick index, not wall-clock time. The domain never reads a clock.
 * Tick duration and ordering rules (old tick ignored) arrive in P1-02.
 */
@JvmInline
value class LogicalTick(val index: Long) {
    init {
        require(index >= 0) { "index must be positive, was $index" }
    }
}
