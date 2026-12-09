package dev.airspace.aircraft

import dev.airspace.clock.LogicalTick
import dev.airspace.clock.SimulationId
import dev.airspace.clock.Tick

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import kotlin.reflect.KClass

/**
 * P1-01 acceptance: allowed and forbidden transitions, tested without Spring (ADR-004 evidence:
 * legal and forbidden edges, duplicate permission). Table: docs/architecture/domain-model.md.
 */
class AircraftReducerTest {

    private val simulationId = SimulationId("sim-1")
    private val aircraftId = AircraftId("AC-0001")
    private val request = RequestId("AC-0001-R1")
    private val otherRequest = RequestId("AC-0001-R2")
    private val tick = LogicalTick(5)

    private val awaitingPhases = setOf(AircraftPhase.AWAITING_TAKEOFF, AircraftPhase.AWAITING_LANDING)

    /** The legal edges, written independently of the reducer: (from, input type) -> to. */
    private val legalEdges: Map<Pair<AircraftPhase, KClass<out AircraftInput>>, AircraftPhase> = mapOf(
        (AircraftPhase.PARKED to AircraftInput.StartTaxi::class) to AircraftPhase.TAXIING,
        (AircraftPhase.TAXIING to AircraftInput.ReachRunwayHold::class) to AircraftPhase.AWAITING_TAKEOFF,
        (AircraftPhase.AWAITING_TAKEOFF to AircraftInput.TakeoffPermissionGranted::class) to AircraftPhase.TAKING_OFF,
        (AircraftPhase.TAKING_OFF to AircraftInput.LiftOff::class) to AircraftPhase.CLIMBING,
        (AircraftPhase.CLIMBING to AircraftInput.ReachCruise::class) to AircraftPhase.CRUISING,
        (AircraftPhase.CRUISING to AircraftInput.BeginDescent::class) to AircraftPhase.DESCENDING,
        (AircraftPhase.DESCENDING to AircraftInput.BeginApproach::class) to AircraftPhase.APPROACHING,
        (AircraftPhase.APPROACHING to AircraftInput.ReachLandingHold::class) to AircraftPhase.AWAITING_LANDING,
        (AircraftPhase.AWAITING_LANDING to AircraftInput.LandingPermissionGranted::class) to AircraftPhase.LANDING,
        (AircraftPhase.LANDING to AircraftInput.Touchdown::class) to AircraftPhase.LANDED,
        (AircraftPhase.LANDING to AircraftInput.GoAround::class) to AircraftPhase.APPROACHING,
    ) + AircraftPhase.entries
        .filter { it != AircraftPhase.LANDED }
        .associate { (it to AircraftInput.TickElapsed::class) to it } // time passes; phase unchanged

    /** One sample of every input type. Permissions carry [request], which [stateIn] makes outstanding. */
    private val samples: List<AircraftInput> = listOf(
        AircraftInput.StartTaxi(tick),
        AircraftInput.ReachRunwayHold(tick, request),
        AircraftInput.TakeoffPermissionGranted(tick, request),
        AircraftInput.LiftOff(tick),
        AircraftInput.ReachCruise(tick),
        AircraftInput.BeginDescent(tick),
        AircraftInput.BeginApproach(tick),
        AircraftInput.ReachLandingHold(tick, request),
        AircraftInput.LandingPermissionGranted(tick, request),
        AircraftInput.Touchdown(tick),
        AircraftInput.GoAround(tick),
        AircraftInput.TickElapsed(Tick(simulationId, tick, durationMillis = 1_000)),
    )

    /**
     * Compile-time guard: adding an AircraftInput type breaks this `when` until it is listed here,
     * reminding you to add it to [samples] (and to the table if it has a legal edge).
     */
    @Suppress("unused")
    private fun everyInputTypeHasASample(input: AircraftInput): Unit = when (input) {
        is AircraftInput.StartTaxi, is AircraftInput.ReachRunwayHold, is AircraftInput.TakeoffPermissionGranted,
        is AircraftInput.LiftOff, is AircraftInput.ReachCruise, is AircraftInput.BeginDescent,
        is AircraftInput.BeginApproach, is AircraftInput.ReachLandingHold, is AircraftInput.LandingPermissionGranted,
        is AircraftInput.Touchdown, is AircraftInput.GoAround -> Unit
        is AircraftInput.TickElapsed -> Unit
    }

    /** A valid aircraft in [phase]: AWAITING phases get [request] as their outstanding request. */
    private fun stateIn(
        phase: AircraftPhase,
        version: Long = 0,
        altitudeMetres: Double = 0.0,
    ) = AircraftState(
        simulationId = simulationId,
        id = aircraftId,
        callsign = Callsign("AIR123"),
        version = version,
        phase = phase,
        position = Position(100.0, 200.0, altitudeMetres),
        velocity = Velocity.STATIONARY,
        lastTick = LogicalTick(0),
        outstandingRequest = if (phase in awaitingPhases) request else null,
    )

    private fun assertAccepted(result: TransitionResult): TransitionResult.Accepted =
        assertInstanceOf(TransitionResult.Accepted::class.java, result)

    private fun sampleOf(type: KClass<out AircraftInput>) = samples.single { it::class == type }

    @Test
    fun `every legal edge is accepted and moves to the expected phase`() {
        for ((edge, to) in legalEdges) {
            val (from, inputType) = edge
            val result = AircraftReducer.apply(stateIn(from), sampleOf(inputType))

            assertEquals(to, assertAccepted(result).next.phase, "$from + ${inputType.simpleName}")
        }
    }

    @Test
    fun `every other phase and input combination is rejected and leaves no new state`() {
        for (phase in AircraftPhase.entries) {
            for (input in samples) {
                if ((phase to input::class) in legalEdges) continue

                val result = AircraftReducer.apply(stateIn(phase), input)

                assertEquals(
                    TransitionResult.Rejected(RejectionReason.NOT_ALLOWED_IN_PHASE), result,
                    "$phase + ${input::class.simpleName} must be rejected",
                )
            }
        }
    }

    @Test
    fun `reaching the runway hold records the request and emits a takeoff permission request`() {
        val result = assertAccepted(
            AircraftReducer.apply(stateIn(AircraftPhase.TAXIING), AircraftInput.ReachRunwayHold(tick, otherRequest)),
        )

        assertEquals(otherRequest, result.next.outstandingRequest)
        assertEquals(listOf(AircraftEffect.RequestTakeoffPermission(aircraftId, otherRequest)), result.effects)
    }

    @Test
    fun `reaching the landing hold records the request and emits a landing permission request`() {
        val result = assertAccepted(
            AircraftReducer.apply(stateIn(AircraftPhase.APPROACHING), AircraftInput.ReachLandingHold(tick, otherRequest)),
        )

        assertEquals(otherRequest, result.next.outstandingRequest)
        assertEquals(listOf(AircraftEffect.RequestLandingPermission(aircraftId, otherRequest)), result.effects)
    }

    @Test
    fun `permission is accepted only for the outstanding request and then cleared`() {
        val takeoff = assertAccepted(
            AircraftReducer.apply(stateIn(AircraftPhase.AWAITING_TAKEOFF), AircraftInput.TakeoffPermissionGranted(tick, request)),
        )
        assertEquals(null, takeoff.next.outstandingRequest)
        assertEquals(emptyList<AircraftEffect>(), takeoff.effects)

        val landing = assertAccepted(
            AircraftReducer.apply(stateIn(AircraftPhase.AWAITING_LANDING), AircraftInput.LandingPermissionGranted(tick, request)),
        )
        assertEquals(null, landing.next.outstandingRequest)
    }

    @Test
    fun `permission with a different request id is rejected`() {
        val unknown = TransitionResult.Rejected(RejectionReason.UNKNOWN_REQUEST)

        assertEquals(
            unknown,
            AircraftReducer.apply(stateIn(AircraftPhase.AWAITING_TAKEOFF), AircraftInput.TakeoffPermissionGranted(tick, otherRequest)),
        )
        assertEquals(
            unknown,
            AircraftReducer.apply(stateIn(AircraftPhase.AWAITING_LANDING), AircraftInput.LandingPermissionGranted(tick, otherRequest)),
        )
    }

    @Test
    fun `duplicate permission after takeoff does not cause a second transition`() {
        // At-least-once delivery: the same reply can arrive twice.
        val permission = AircraftInput.TakeoffPermissionGranted(tick, request)
        val afterFirst = assertAccepted(AircraftReducer.apply(stateIn(AircraftPhase.AWAITING_TAKEOFF), permission)).next

        val second = AircraftReducer.apply(afterFirst, permission)

        assertEquals(AircraftPhase.TAKING_OFF, afterFirst.phase)
        assertEquals(TransitionResult.Rejected(RejectionReason.NOT_ALLOWED_IN_PHASE), second)
    }

    @Test
    fun `version increases by one only on accepted transitions`() {
        val parked = stateIn(AircraftPhase.PARKED, version = 7)

        val accepted = assertAccepted(AircraftReducer.apply(parked, AircraftInput.StartTaxi(tick)))
        val rejected = AircraftReducer.apply(parked, AircraftInput.LiftOff(tick))

        assertEquals(8, accepted.next.version)
        // A rejection carries no state: the caller keeps `parked`, still at version 7.
        assertInstanceOf(TransitionResult.Rejected::class.java, rejected)
        assertEquals(7, parked.version)
    }

    @Test
    fun `accepted transition records the input tick and keeps identity and motion`() {
        val parked = stateIn(AircraftPhase.PARKED)

        val next = assertAccepted(AircraftReducer.apply(parked, AircraftInput.StartTaxi(LogicalTick(42)))).next

        assertEquals(LogicalTick(42), next.lastTick)
        assertEquals(parked.simulationId, next.simulationId)
        assertEquals(parked.id, next.id)
        assertEquals(parked.callsign, next.callsign)
        assertEquals(parked.position, next.position)
        assertEquals(parked.velocity, next.velocity)
    }

    @Test
    fun `touchdown puts an airborne aircraft on the ground`() {
        val landing = stateIn(AircraftPhase.LANDING, altitudeMetres = 50.0)

        val next = assertAccepted(AircraftReducer.apply(landing, AircraftInput.Touchdown(tick))).next

        assertEquals(AircraftPhase.LANDED, next.phase)
        assertEquals(0.0, next.position.altitudeMetres)
        assertEquals(landing.position.xMetres, next.position.xMetres)
        assertEquals(landing.position.yMetres, next.position.yMetres)
    }

    @Test
    fun `landed is terminal`() {
        for (input in samples) {
            assertEquals(
                TransitionResult.Rejected(RejectionReason.NOT_ALLOWED_IN_PHASE),
                AircraftReducer.apply(stateIn(AircraftPhase.LANDED), input),
                "LANDED + ${input::class.simpleName}",
            )
        }
    }

    @Test
    fun `same state and input always give the same result`() {
        // Pure function: no clock, randomness or hidden state.
        val state = stateIn(AircraftPhase.TAXIING)
        val input = AircraftInput.ReachRunwayHold(tick, request)

        assertEquals(AircraftReducer.apply(state, input), AircraftReducer.apply(state, input))
    }

    @Test
    fun `full departure-to-arrival sequence reaches landed`() {
        val secondLandingRequest = RequestId("AC-0001-R3")
        val inputs = listOf(
            AircraftInput.StartTaxi(LogicalTick(1)),
            AircraftInput.ReachRunwayHold(LogicalTick(2), request),
            AircraftInput.TakeoffPermissionGranted(LogicalTick(3), request),
            AircraftInput.LiftOff(LogicalTick(4)),
            AircraftInput.ReachCruise(LogicalTick(5)),
            AircraftInput.BeginDescent(LogicalTick(6)),
            AircraftInput.BeginApproach(LogicalTick(7)),
            AircraftInput.ReachLandingHold(LogicalTick(8), otherRequest),
            AircraftInput.LandingPermissionGranted(LogicalTick(9), otherRequest),
            AircraftInput.GoAround(LogicalTick(10)),
            AircraftInput.ReachLandingHold(LogicalTick(11), secondLandingRequest),
            AircraftInput.LandingPermissionGranted(LogicalTick(12), secondLandingRequest),
            AircraftInput.Touchdown(LogicalTick(13)),
        )

        var state = stateIn(AircraftPhase.PARKED)
        val effects = mutableListOf<AircraftEffect>()
        for (input in inputs) {
            val accepted = assertAccepted(AircraftReducer.apply(state, input))
            state = accepted.next
            effects += accepted.effects
        }

        assertEquals(AircraftPhase.LANDED, state.phase)
        assertEquals(inputs.size.toLong(), state.version)
        assertEquals(LogicalTick(13), state.lastTick)
        assertEquals(null, state.outstandingRequest)
        assertEquals(
            listOf(
                AircraftEffect.RequestTakeoffPermission(aircraftId, request),
                AircraftEffect.RequestLandingPermission(aircraftId, otherRequest),
                AircraftEffect.RequestLandingPermission(aircraftId, secondLandingRequest),
            ),
            effects,
        )
    }

    // ---- P1-02: movement per tick and tick ordering (INV-007, INV-008) ----

    private fun clockTick(index: Long, durationMillis: Long = 1_000, session: SimulationId = simulationId) =
        AircraftInput.TickElapsed(Tick(session, LogicalTick(index), durationMillis))

    /** Cruising east at 200 m/s, climbing at 5 m/s, last updated at tick 0. */
    private fun cruisingEast() = stateIn(AircraftPhase.CRUISING, altitudeMetres = 3_000.0)
        .copy(velocity = Velocity(200.0, 90.0, 5.0))

    @Test
    fun `one tick moves the aircraft by velocity times tick duration and keeps its phase`() {
        val state = cruisingEast()

        val next = assertAccepted(AircraftReducer.apply(state, clockTick(1, durationMillis = 2_000))).next

        // 2 s at 200 m/s east = +400 m x; 2 s at +5 m/s = +10 m altitude.
        assertEquals(500.0, next.position.xMetres, 1e-9)
        assertEquals(200.0, next.position.yMetres, 1e-9)
        assertEquals(3_010.0, next.position.altitudeMetres, 1e-9)
        assertEquals(AircraftPhase.CRUISING, next.phase)
        assertEquals(LogicalTick(1), next.lastTick)
        assertEquals(state.version + 1, next.version)
    }

    @Test
    fun `consecutive ticks accumulate movement`() {
        var state = cruisingEast()
        for (index in 1L..10L) state = assertAccepted(AircraftReducer.apply(state, clockTick(index))).next

        assertEquals(100.0 + 10 * 200.0, state.position.xMetres, 1e-9)
        assertEquals(LogicalTick(10), state.lastTick)
    }

    @Test
    fun `a duplicate or older tick is ignored`() {
        val afterTick3 = assertAccepted(AircraftReducer.apply(cruisingEast(), clockTick(3))).next
        val stale = TransitionResult.Rejected(RejectionReason.STALE_TICK)

        assertEquals(stale, AircraftReducer.apply(afterTick3, clockTick(3)), "duplicate redelivery")
        assertEquals(stale, AircraftReducer.apply(afterTick3, clockTick(2)), "older tick")
    }

    @Test
    fun `the tick the aircraft was last updated at does not move it again`() {
        // stateIn() is at lastTick 0, so clock tick 0 is already accounted for.
        assertEquals(
            TransitionResult.Rejected(RejectionReason.STALE_TICK),
            AircraftReducer.apply(cruisingEast(), clockTick(0)),
        )
    }

    @Test
    fun `a tick from another session is rejected`() {
        assertEquals(
            TransitionResult.Rejected(RejectionReason.WRONG_SESSION),
            AircraftReducer.apply(cruisingEast(), clockTick(1, session = SimulationId("sim-old"))),
        )
    }

    @Test
    fun `any input older than the last tick is stale but the same tick is allowed`() {
        val parkedAtTick5 = stateIn(AircraftPhase.PARKED).copy(lastTick = LogicalTick(5))

        assertEquals(
            TransitionResult.Rejected(RejectionReason.STALE_TICK),
            AircraftReducer.apply(parkedAtTick5, AircraftInput.StartTaxi(LogicalTick(3))),
        )
        assertAccepted(AircraftReducer.apply(parkedAtTick5, AircraftInput.StartTaxi(LogicalTick(5))))
    }

    @Test
    fun `a ground phase stays at altitude 0 even with a vertical speed`() {
        val taxiing = stateIn(AircraftPhase.TAXIING).copy(velocity = Velocity(10.0, 0.0, 3.0))

        val next = assertAccepted(AircraftReducer.apply(taxiing, clockTick(1))).next

        assertEquals(0.0, next.position.altitudeMetres)
        assertEquals(210.0, next.position.yMetres, 1e-9)
    }

    @Test
    fun `a tick keeps the outstanding request while awaiting permission`() {
        val waiting = stateIn(AircraftPhase.AWAITING_TAKEOFF)

        val next = assertAccepted(AircraftReducer.apply(waiting, clockTick(1))).next

        assertEquals(request, next.outstandingRequest)
        assertEquals(emptyList<AircraftEffect>(), assertAccepted(AircraftReducer.apply(waiting, clockTick(1))).effects)
    }

    @Test
    fun `no ticks while paused means no movement`() {
        // Pause is the session refusing AdvanceTick (SessionReducerTest). Here: ticks 1, 2, then a
        // pause (nothing delivered), then 3. Movement equals exactly three ticks, with no catch-up.
        var state = cruisingEast()
        for (index in listOf(1L, 2L, 3L)) state = assertAccepted(AircraftReducer.apply(state, clockTick(index))).next

        assertEquals(100.0 + 3 * 200.0, state.position.xMetres, 1e-9)
    }
}
