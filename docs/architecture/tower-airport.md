# Simulated tower and airport decision engine

ADR-005, 007, 024. This is a toy resource-allocation model, not an aviation procedure.

Modes: AUTO (policy submits candidates), MANUAL (human submits decisions), ASSISTED (V2, policy recommends, human commits). Mode changes enter the same airport mailbox as all decisions. Increment controlEpoch on accepted change. A candidate carries expected epoch and airport state version. Reject if mode/authority/version changed; do not revoke already committed permissions merely because mode changes. UI waits for authoritative outcome, not optimistic grant.

One AirportDecisionState owns both arrival/departure queues and one runway in MVP. All mutations serialized. Queue records have requestId, aircraftId, type, arrival order, status. Start with deterministic FIFO among eligible requests and explicit fairness between two queues; later experiment with priorities and starvation. Policy is replaceable; domain validation is mandatory in every mode.

Runway toy state: AVAILABLE → RESERVED → OCCUPIED → AVAILABLE. CLOSED is separate administrative state (V2). Reservation ID uniquely links grant and occupancy/release. On a matching valid request, if available, atomically change state and emit permission/outcome. Duplicate request returns same outcome or current status without new reservation. Busy or invalid request is queued/rejected according to policy. Release only matching reservation and occupant. Unknown/stale report rejected. Timeout marks uncertainty, not availability; pause/fail session if invariant cannot be established. Never make the radar view authoritative.

Manual commands: select existing queued request, approve/deny, switch controller mode, inspect status. Server validates actor identity, session, target, request, mode, epoch and expected version. Avoid free-form commands in MVP. All tower-to-aircraft messages use Kafka. Weather service publishes to tower; tower sends addressed weather reports. Conflict engine provides versioned observations; tower forwards simulated warnings, never turns a stale computation into an unchecked state mutation.

Tests: two simultaneous requests for one runway; duplicate grant; delayed release for prior reservation; manual vs auto mode race; queue fairness; stale UI command; lost acknowledgement; uncertain occupancy; weather message round-trip. Multi-airport ownership, handover, multiple runways, emergency priority and assisted mode deferred.
