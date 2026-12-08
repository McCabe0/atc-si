package dev.airspace.aircraft

/** Outcome of applying one input. Rejection is a normal result, not an exception (owner decision P1-01). */
sealed interface TransitionResult {
    /** The input was valid: [next] replaces the old snapshot and [effects] should be carried out. */
    data class Accepted(val next: AircraftState, val effects: List<AircraftEffect>) : TransitionResult

    /** The input was not valid here; the caller keeps the old snapshot. Nothing else happens. */
    data class Rejected(val reason: RejectionReason) : TransitionResult
}

/** Why an input was rejected. Low-cardinality on purpose: it may become a metric tag later. */
enum class RejectionReason {
    /** The input is not a legal trigger in the current phase (e.g. LiftOff while PARKED). */
    NOT_ALLOWED_IN_PHASE,

    /** A permission whose requestId does not match the outstanding request (unrelated or duplicate). */
    UNKNOWN_REQUEST,
}

/**
 * The aircraft lifecycle as a pure function (ADR-004): same state + same input = same result.
 * No clock, randomness, I/O or shared mutable state.
 */
object AircraftReducer {

    // Transition table: docs/architecture/domain-model.md. One branch per input type; each branch is one table row.
    fun apply(state: AircraftState, input: AircraftInput): TransitionResult =
        when (input) {
            is AircraftInput.StartTaxi ->
                if (state.phase == AircraftPhase.PARKED) advance(state, input, to = AircraftPhase.TAXIING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.ReachRunwayHold ->
                if (state.phase == AircraftPhase.TAXIING) {
                    advance(
                        state, input,
                        to = AircraftPhase.AWAITING_TAKEOFF,
                        outstandingRequest = input.requestId,
                        effects = listOf(AircraftEffect.RequestTakeoffPermission(state.id, input.requestId)),
                    )
                } else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            // Phase is checked first: a duplicate permission arriving after the aircraft moved on is
            // NOT_ALLOWED_IN_PHASE. UNKNOWN_REQUEST means "right phase, wrong request". Either way no
            // second transition happens, which is what at-least-once delivery needs.
            is AircraftInput.TakeoffPermissionGranted -> when {
                state.phase != AircraftPhase.AWAITING_TAKEOFF -> rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)
                input.requestId != state.outstandingRequest -> rejected(RejectionReason.UNKNOWN_REQUEST)
                else -> advance(state, input, to = AircraftPhase.TAKING_OFF)
            }

            is AircraftInput.LiftOff ->
                if (state.phase == AircraftPhase.TAKING_OFF) advance(state, input, to = AircraftPhase.CLIMBING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.ReachCruise ->
                if (state.phase == AircraftPhase.CLIMBING) advance(state, input, to = AircraftPhase.CRUISING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.BeginDescent ->
                if (state.phase == AircraftPhase.CRUISING) advance(state, input, to = AircraftPhase.DESCENDING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.BeginApproach ->
                if (state.phase == AircraftPhase.DESCENDING) advance(state, input, to = AircraftPhase.APPROACHING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.ReachLandingHold ->
                if (state.phase == AircraftPhase.APPROACHING) {
                    advance(
                        state, input,
                        to = AircraftPhase.AWAITING_LANDING,
                        outstandingRequest = input.requestId,
                        effects = listOf(AircraftEffect.RequestLandingPermission(state.id, input.requestId)),
                    )
                } else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            is AircraftInput.LandingPermissionGranted -> when {
                state.phase != AircraftPhase.AWAITING_LANDING -> rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)
                input.requestId != state.outstandingRequest -> rejected(RejectionReason.UNKNOWN_REQUEST)
                else -> advance(state, input, to = AircraftPhase.LANDING)
            }

            // LANDED is a ground phase, so the aircraft must be at altitude 0 (AircraftState invariant).
            is AircraftInput.Touchdown ->
                if (state.phase == AircraftPhase.LANDING) {
                    advance(state, input, to = AircraftPhase.LANDED, position = state.position.copy(altitudeMetres = 0.0))
                } else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)

            // Toy go-around: back to APPROACHING with no request; a new landing request is needed.
            is AircraftInput.GoAround ->
                if (state.phase == AircraftPhase.LANDING) advance(state, input, to = AircraftPhase.APPROACHING)
                else rejected(RejectionReason.NOT_ALLOWED_IN_PHASE)
        }

    private fun advance(
        state: AircraftState,
        input: AircraftInput,
        to: AircraftPhase,
        outstandingRequest: RequestId? = null,
        position: Position = state.position,
        effects: List<AircraftEffect> = emptyList(),
    ): TransitionResult = TransitionResult.Accepted(
        next = state.copy(
            phase = to,
            version = state.version + 1,
            lastTick = input.tick,
            outstandingRequest = outstandingRequest,
            position = position,
        ),
        effects = effects,
    )

    /** Rejection carries no new state: the caller keeps the old snapshot. */
    private fun rejected(reason: RejectionReason): TransitionResult = TransitionResult.Rejected(reason)
}
