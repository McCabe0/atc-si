package dev.airspace.scenario

import dev.airspace.aircraft.AircraftId
import dev.airspace.aircraft.AircraftPhase
import dev.airspace.aircraft.Callsign
import dev.airspace.aircraft.Position
import dev.airspace.aircraft.Velocity
import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * P1-03c: the fixture fingerprint (ADR-026 acceptance evidence). Same fixture ⇒ same digest on any
 * machine; any change at all ⇒ different digest.
 */
class ScenarioDigestTest {

    private val simulationId = SimulationId("sim-1")

    private val parked = RegisterAircraft(
        id = AircraftId("AC-0001"),
        callsign = Callsign("SIA001"),
        spawnTick = LogicalTick(3),
        phase = AircraftPhase.PARKED,
        position = Position(100.0, 200.0, 0.0),
        velocity = Velocity.STATIONARY,
    )

    private val cruising = RegisterAircraft(
        id = AircraftId("AC-0002"),
        callsign = Callsign("SIA002"),
        spawnTick = LogicalTick(5),
        phase = AircraftPhase.CRUISING,
        position = Position(-5_000.0, 0.0, 3_000.0),
        velocity = Velocity(100.0, 90.0, 0.0),
    )

    private fun fixture(vararg registrations: RegisterAircraft, id: SimulationId = simulationId) =
        ScenarioFixture.of(id, registrations.toList())

    @Test
    fun `digest is 64 lowercase hex characters`() {
        // SHA-256 is 32 bytes = 64 hex characters.
        val digest = fixture(parked, cruising).digest()

        assertTrue(Regex("[0-9a-f]{64}").matches(digest), "was '$digest'")
    }

    @Test
    fun `digest matches the canonical text format exactly`() {
        // Pins the format from the KDoc: simulation id line, then one line per aircraft in stable
        // order, fields joined by '|', every line ending in '\n' (appendLine), doubles via toString().
        // The expected value is the SHA-256 of this exact text, computed outside the code:
        //   sim-1
        //   AC-0001|SIA001|3|PARKED|100.0|200.0|0.0|0.0|0.0|0.0
        //   AC-0002|SIA002|5|CRUISING|-5000.0|0.0|3000.0|100.0|90.0|0.0
        // If this fails but the other tests pass, compare your text with the lines above
        // (field order, separator, value classes printed as "AircraftId(value=...)", '\r\n', no trailing newline).
        assertEquals(
            "0e92579a1d86d544671bf2c5fb4dda51ca91c3b5755bdd4ddbda75664a08d0bf",
            fixture(parked, cruising).digest(),
        )
    }

    @Test
    fun `equal fixtures built separately have the same digest`() {
        val first = fixture(parked, cruising)
        val second = fixture(parked.copy(), cruising.copy())

        assertEquals(first.digest(), second.digest())
    }

    @Test
    fun `digest does not depend on the input order given to of`() {
        // of() sorts, so the digest is about the scenario, not how the list was written.
        assertEquals(fixture(parked, cruising).digest(), fixture(cruising, parked).digest())
    }

    @Test
    fun `digest is the same every time it is asked for`() {
        val fixture = fixture(parked, cruising)

        assertEquals(fixture.digest(), fixture.digest())
    }

    @Test
    fun `changing any single field changes the digest`() {
        val base = fixture(parked, cruising)
        val variants = mapOf(
            "simulation id" to fixture(parked, cruising, id = SimulationId("sim-2")),
            "aircraft id" to fixture(parked, cruising.copy(id = AircraftId("AC-0003"))),
            "callsign" to fixture(parked, cruising.copy(callsign = Callsign("SIA003"))),
            "spawn tick" to fixture(parked, cruising.copy(spawnTick = LogicalTick(6))),
            "phase" to fixture(parked, cruising.copy(phase = AircraftPhase.DESCENDING)),
            "x by 1 mm" to fixture(parked, cruising.copy(position = Position(-4_999.999, 0.0, 3_000.0))),
            "y" to fixture(parked, cruising.copy(position = Position(-5_000.0, 1.0, 3_000.0))),
            "altitude" to fixture(parked, cruising.copy(position = Position(-5_000.0, 0.0, 3_001.0))),
            "ground speed" to fixture(parked, cruising.copy(velocity = Velocity(101.0, 90.0, 0.0))),
            "heading" to fixture(parked, cruising.copy(velocity = Velocity(100.0, 91.0, 0.0))),
            "vertical speed" to fixture(parked, cruising.copy(velocity = Velocity(100.0, 90.0, -1.0))),
            "one aircraft fewer" to fixture(parked),
        )

        for ((change, variant) in variants) {
            assertNotEquals(base.digest(), variant.digest(), "changing the $change must change the digest")
        }
        // And all variants differ from each other: no two different changes collide.
        assertEquals(variants.size, variants.values.map { it.digest() }.toSet().size)
    }

    @Test
    fun `swapping values between two fields changes the digest`() {
        // x=100, y=200 must not hash like x=200, y=100: field order matters.
        val swapped = parked.copy(position = Position(200.0, 100.0, 0.0))

        assertNotEquals(fixture(parked, cruising).digest(), fixture(swapped, cruising).digest())
    }
}
