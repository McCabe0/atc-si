package dev.airspace.aircraft

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Pure movement (P1-02), using the axis/heading convention in Units.kt:
 *   x' = x + groundSpeed * sin(heading) * seconds
 *   y' = y + groundSpeed * cos(heading) * seconds
 *   alt' = max(0, alt + verticalSpeed * seconds)     (owner decision: clamp at ground)
 * Ground phases (PARKED, TAXIING, LANDED) stay at altitude 0 whatever the vertical speed
 * (applied by the reducer, which knows the phase).
 * sin/cos are not exact in floating point: compare results with a small tolerance.
 */
object Motion {
    fun advance(position: Position, velocity: Velocity, seconds: Double): Position {
        require(seconds.isFinite() && seconds >= 0.0) { "seconds must be finite and >= 0, was $seconds" }
        val headingRadians = Math.toRadians(velocity.headingDegrees)
        val distanceMetres = velocity.groundSpeedMetresPerSecond * seconds
        return Position(
            xMetres = position.xMetres + distanceMetres * sin(headingRadians),
            yMetres = position.yMetres + distanceMetres * cos(headingRadians),
            altitudeMetres = max(0.0, position.altitudeMetres + velocity.verticalSpeedMetresPerSecond * seconds),
        )
    }
}
