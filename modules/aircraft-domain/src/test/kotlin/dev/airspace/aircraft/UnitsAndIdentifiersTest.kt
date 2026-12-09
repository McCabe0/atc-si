package dev.airspace.aircraft

import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

/**
 * P1-01 acceptance: invalid units and values are rejected.
 * Remove @Disabled as you implement. Tip: `assertThrows<IllegalArgumentException> { ... }`
 * (org.junit.jupiter.api.assertThrows), and test the boundary on BOTH sides (e.g. 0 ok, -1 rejected).
 * For many similar cases consider @ParameterizedTest with @ValueSource(doubles = [...]).
 */
class UnitsAndIdentifiersTest {

    @Test
    fun `blank identifiers are rejected`() {
        assertThrows<IllegalArgumentException> { AircraftId("") }
        assertThrows<IllegalArgumentException> { AircraftId("   ") }
        assertThrows<IllegalArgumentException> { AircraftId("A".repeat(21)) }
        assertThrows<IllegalArgumentException> { SimulationId("") }
        assertThrows<IllegalArgumentException> { RequestId("") }
        assertThrows<IllegalArgumentException> { Callsign("   ") }
    }

    @Test
    fun `callsign must match the agreed format`() {
        assertThrows<IllegalArgumentException> { Callsign("ABC12") }
        assertThrows<IllegalArgumentException> { Callsign("abc123") }
        assertThrows<IllegalArgumentException> { Callsign("AbC123") }

    }

    @Test
    fun `position rejects NaN and infinite components`() {
        val nonFinite = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        for (bad in nonFinite) {
            assertThrows<IllegalArgumentException>("x = $bad") { Position(bad, 0.0, 0.0) }
            assertThrows<IllegalArgumentException>("y = $bad") { Position(0.0, bad, 0.0) }
            assertThrows<IllegalArgumentException>("altitude = $bad") { Position(0.0, 0.0, bad) }
        }
    }

    @Test
    fun `position rejects negative altitude and accepts zero`() {
        assertThrows<IllegalArgumentException> { Position(0.0, 0.0, -0.1) }
        assertThrows<IllegalArgumentException> { Position(0.0, 0.0, -Double.MAX_VALUE) }

        assertDoesNotThrow { Position(0.0, 0.0, 0.0) }
        assertDoesNotThrow { Position(-5000.0, -2500.0, 0.0) }
        assertDoesNotThrow { Position(3000.0, 2000.0, 10_000.0) }
    }

    @Test
    fun `velocity rejects negative ground speed and non-finite values`() {
        val nonFinite = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        for (bad in nonFinite) {
            assertThrows<IllegalArgumentException>("ground speed = $bad") { Velocity(bad, 0.0, 0.0) }
            assertThrows<IllegalArgumentException>("heading = $bad") { Velocity(0.0, bad, 0.0) }
            assertThrows<IllegalArgumentException>("vertical speed = $bad") { Velocity(0.0, 0.0, bad) }
        }

        assertThrows<IllegalArgumentException> { Velocity(-0.1, 90.0, 0.0) }

        // Boundary on the valid side: stationary (parked) and a typical cruise speed.
        assertDoesNotThrow { Velocity(0.0, 90.0, 0.0) }
        assertDoesNotThrow { Velocity(230.0, 90.0, 0.0) }
        assertDoesNotThrow { Velocity.STATIONARY }
    }

    @Test
    fun `heading accepts 0 and just below 360 but rejects 360 and negatives`() {
        for (valid in listOf(0.0, 90.0, 137.5, 359.999)) {
            assertDoesNotThrow("heading = $valid") { Velocity(100.0, valid, 0.0) }
        }
        // 360 points the same way as 0, so only one of them is allowed.
        for (invalid in listOf(360.0, 360.1, -0.1, -90.0)) {
            assertThrows<IllegalArgumentException>("heading = $invalid") { Velocity(100.0, invalid, 0.0) }
        }
    }

    @Test
    fun `vertical speed may be negative`() {
        // Negative = descending, zero = level, positive = climbing: all legal.
        assertDoesNotThrow { Velocity(200.0, 180.0, -10.0) }
        assertDoesNotThrow { Velocity(200.0, 180.0, 0.0) }
        assertDoesNotThrow { Velocity(200.0, 180.0, 15.0) }
    }

    @Test
    fun `logical tick rejects negative index`() {
        assertThrows<IllegalArgumentException> { LogicalTick(-1) }
        assertThrows<IllegalArgumentException> { LogicalTick(Long.MIN_VALUE) }

        // Sessions start at tick 0.
        assertDoesNotThrow { LogicalTick(0) }
        assertDoesNotThrow { LogicalTick(1_000_000) }
    }
}
