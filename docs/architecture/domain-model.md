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
