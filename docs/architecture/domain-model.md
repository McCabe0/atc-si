# Domain model and aircraft lifecycle

Status: proposed. See ADR-004, 021, 024, 029.

## Identities and values
Use typed IDs: SimulationId, AircraftId, AirportId, RunwayId, RequestId, ReservationId. Use composite identity (simulationId, local ID). Callsign is a display label, not a key. ObservedAircraftId is a distinct type and cannot be converted to an AircraftId implicitly.

MVP coordinate model: fictional local Cartesian x/y/z in metres, velocity in metres/second, elapsed tick in milliseconds or Duration; heading degrees with documented zero axis and rotation. Do not mix display units and domain units. Later choose global coordinate projection/geodesy separately. Reject NaN, infinity, negative speed, invalid identifiers. Use immutable snapshots and defensive copies of collections.

| Aggregate / value | Fields (illustrative) | Owner |
|---|---|---|
| AircraftState | id, callsign, version, phase, position, velocity, flightPlan, lastTick, currentPermission, outstandingRequest | Aircraft mailbox |
| FlightPlan | origin, destination, fictional waypoints, scheduledStartTick | Aircraft |
| SimulationSession | id, seed, logicalTick, speed, status, scenarioVersion | Session coordinator |
| AirportDecisionState | airportId, mode, controlEpoch, version, request queues, runway state, dedupe records | Single airport worker |
| Runway | id, availability, reservationId, occupantId | Airport aggregate |
| AircraftTrack | id, position, velocity, sampleTick, sequence, age | Airspace read projection |
| WeatherObservation | region, source, tick/time, conditions, validity | Weather engine |
| ConflictAssessment | canonical pair, source snapshot version, status, toy score | Conflict engine; not a clearance |

## Aircraft lifecycle
```mermaid
stateDiagram-v2
  [*] --> PARKED
  PARKED --> TAXIING
  TAXIING --> AWAITING_TAKEOFF
  AWAITING_TAKEOFF --> TAKING_OFF: Valid simulated permission
  TAKING_OFF --> CLIMBING
  CLIMBING --> CRUISING
  CRUISING --> DESCENDING
  DESCENDING --> APPROACHING
  APPROACHING --> AWAITING_LANDING
  AWAITING_LANDING --> LANDING: Valid simulated permission
  LANDING --> LANDED
  LANDED --> [*]
  LANDING --> APPROACHING: Scenario reset / toy go-around
```

### Transition table (P1-01, ADR-004 accepted 2026-12-08)

Every accepted transition: `version + 1`, `lastTick = input.tick`. Any (phase, input) pair not listed is rejected with `NOT_ALLOWED_IN_PHASE` and the state is unchanged. Rejection is a returned value (`TransitionResult.Rejected`), not an exception: under at-least-once delivery, stale and duplicate inputs are expected.

| From | Trigger (input) | Guard | To | Effect / state change |
|---|---|---|---|---|
| PARKED | StartTaxi | — | TAXIING | — |
| TAXIING | ReachRunwayHold(requestId) | — | AWAITING_TAKEOFF | `outstandingRequest = requestId`; emit RequestTakeoffPermission |
| AWAITING_TAKEOFF | TakeoffPermissionGranted(requestId) | `requestId == outstandingRequest`, else `UNKNOWN_REQUEST` | TAKING_OFF | `outstandingRequest = null` |
| TAKING_OFF | LiftOff | — | CLIMBING | — |
| CLIMBING | ReachCruise | — | CRUISING | — |
| CRUISING | BeginDescent | — | DESCENDING | — |
| DESCENDING | BeginApproach | — | APPROACHING | — |
| APPROACHING | ReachLandingHold(requestId) | — | AWAITING_LANDING | `outstandingRequest = requestId`; emit RequestLandingPermission |
| AWAITING_LANDING | LandingPermissionGranted(requestId) | `requestId == outstandingRequest`, else `UNKNOWN_REQUEST` | LANDING | `outstandingRequest = null` |
| LANDING | Touchdown | — | LANDED | — |
| LANDING | GoAround | — | APPROACHING | — (a new landing request is needed) |
| any phase except LANDED | TickElapsed(clockTick) | same session, else `WRONG_SESSION`; `clockTick.index > lastTick`, else `STALE_TICK` | same phase | position moved by `Motion.advance` for `durationMillis`; ground phases kept at altitude 0; `outstandingRequest` kept |
| LANDED | — | — | — | terminal |

Invariant on every snapshot: `outstandingRequest != null` exactly in AWAITING_TAKEOFF and AWAITING_LANDING. A duplicate permission arriving after the aircraft has moved on is rejected (`NOT_ALLOWED_IN_PHASE`), so it can never cause a second transition. Movement-driven triggers (when cruise is reached etc.) arrive with P1-05.

### Tick ordering and movement (P1-02, ADR-009 accepted)

- Checked before the table: any input with `tick < lastTick` is rejected with `STALE_TICK` (INV-008). Several inputs may share one tick, so `tick == lastTick` is allowed for non-tick inputs.
- `TickElapsed` must be strictly newer than `lastTick`: a duplicate redelivery is `STALE_TICK`, and an aircraft created at tick N first moves on tick N+1 (owner decision 2026-12-09).
- Movement (`Motion.advance`): `x += speed·sin(heading)·dt`, `y += speed·cos(heading)·dt`, `alt = max(0, alt + verticalSpeed·dt)`, `dt = durationMillis / 1000` s. Floating point: tests compare within 1e-9 m.

Axis and heading convention (P1-01): +x east, +y north, altitude ≥ 0 metres up from fictional ground. Heading in degrees `[0, 360)`, 0 = +y (north), clockwise. Ground speed ≥ 0 m/s; vertical speed may be negative.

This is a fictional state machine, not a real aviation procedure. Define trigger/guard/effect for each transition and test forbidden edges. Scheduled flights start parked; inbound scenario fixtures may start in a documented airborne phase. A permission is addressed to a session/aircraft/request and versioned; reject stale, unrelated or already-consumed permissions. Reservation release requires matching event from the simulated occupant; timeout alone does not prove a runway free. An uncertain occupancy blocks new grants until reconciled or session reset.

## Suggested pure domain API
```kotlin
// Sketch, not compilable standalone; define value types in implementation.
interface AircraftReducer {
    fun apply(state: AircraftState, input: AircraftInput): Transition
}
data class Transition(val next: AircraftState, val effects: List<AircraftEffect>)
```
Effects are descriptive (publish telemetry, request permission, acknowledge), executed by application/adapters. Reducer does not call wall clock, random globals, Kafka, executors or UI. Explicit input includes logical tick/delta and seeded scenario inputs. Do not use shared mutable aircraft instances in trackers.

## Later realism
V2 fuel, fictional performance profiles, simulated failures, weather effects; V3 longer journeys and multiple sectors. Real observations never enter this reducer as commands. Do not implement detailed operational aviation procedures.
