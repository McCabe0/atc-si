package dev.airspace.aircraft

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.sqrt

/**
 * P1-02: movement per tick is exact (within floating-point tolerance: sin/cos are not exact,
 * e.g. cos(90°) ≈ 6e-17). Axis convention: +x east, +y north, heading 0 = north, clockwise.
 */
class MotionTest {

    private val tolerance = 1e-9
    private val origin = Position(1_000.0, 2_000.0, 500.0)

    private fun assertPosition(expected: Position, actual: Position) {
        assertEquals(expected.xMetres, actual.xMetres, tolerance, "x")
        assertEquals(expected.yMetres, actual.yMetres, tolerance, "y")
        assertEquals(expected.altitudeMetres, actual.altitudeMetres, tolerance, "altitude")
    }

    private fun level(speed: Double, heading: Double) = Velocity(speed, heading, 0.0)

    @Test
    fun `cardinal headings move along one axis by speed times seconds`() {
        // 100 m/s for 2 s = 200 m.
        assertPosition(Position(1_000.0, 2_200.0, 500.0), Motion.advance(origin, level(100.0, 0.0), 2.0))
        assertPosition(Position(1_200.0, 2_000.0, 500.0), Motion.advance(origin, level(100.0, 90.0), 2.0))
        assertPosition(Position(1_000.0, 1_800.0, 500.0), Motion.advance(origin, level(100.0, 180.0), 2.0))
        assertPosition(Position(800.0, 2_000.0, 500.0), Motion.advance(origin, level(100.0, 270.0), 2.0))
    }

    @Test
    fun `45 degrees splits the distance equally between east and north`() {
        val each = 100.0 / sqrt(2.0)
        assertPosition(Position(1_000.0 + each, 2_000.0 + each, 500.0), Motion.advance(origin, level(100.0, 45.0), 1.0))
    }

    @Test
    fun `vertical speed climbs and descends`() {
        assertPosition(Position(1_000.0, 2_000.0, 530.0), Motion.advance(origin, Velocity(0.0, 0.0, 15.0), 2.0))
        assertPosition(Position(1_000.0, 2_000.0, 470.0), Motion.advance(origin, Velocity(0.0, 0.0, -15.0), 2.0))
    }

    @Test
    fun `descending past the ground stops at altitude 0`() {
        val low = Position(0.0, 0.0, 10.0)
        assertEquals(0.0, Motion.advance(low, Velocity(0.0, 0.0, -20.0), 1.0).altitudeMetres)
    }

    @Test
    fun `zero speed or zero time means no movement`() {
        assertEquals(origin, Motion.advance(origin, Velocity.STATIONARY, 5.0))
        assertEquals(origin, Motion.advance(origin, Velocity(250.0, 33.0, 10.0), 0.0))
    }

    @Test
    fun `seconds must be finite and not negative`() {
        assertThrows<IllegalArgumentException> { Motion.advance(origin, Velocity.STATIONARY, -1.0) }
        assertThrows<IllegalArgumentException> { Motion.advance(origin, Velocity.STATIONARY, Double.NaN) }
    }
}
