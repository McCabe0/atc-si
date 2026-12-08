# Event catalogue and workflows

Payload fields below supplement the shared envelope in messaging.md. Every simulated command uses session identity; recipient and key must match. These are fictional simulator protocol messages, not aviation radio instructions.

| Message type | Class | Payload fields | Handler / topic |
|---|---|---|---|
| StartSimulation | command | seed, scenarioId, population, tickMillis | session.commands |
| PauseSimulation / ResumeSimulation / StopSimulation | command | expectedSessionVersion | session.commands |
| ChangeSimulationSpeed | command | multiplier, expectedSessionVersion | session.commands |
| SimulationStatusChanged | event | status, sessionVersion, tick, reason? | session.events |
| AircraftRegistered | event | aircraftId, callsign, flightPlan, initialPhase | aircraft.events |
| AircraftPositionUpdated | telemetry | positionMetres, velocityMps, headingDeg, phase, sampleTick, trackSequence | aircraft.telemetry |
| AircraftPhaseChanged | event | previousPhase, newPhase, trigger | aircraft.events |
| RequestTakeoff / RequestLanding | command | aircraftId, airportId, requestId, aircraftVersion | tower.commands |
| RequestQueued | event | requestId, aircraftId, queueType | tower.events |
| ChangeControllerMode | command | mode, expectedControlEpoch, actorId | tower.commands |
| SubmitControllerDecision | command | requestId, decision, expectedControlEpoch, expectedAirportVersion, actorId | tower.commands |
| ControllerModeChanged | event | mode, controlEpoch | tower.events |
| DecisionRejected | event | commandId, requestId?, reason, currentVersion | tower.events |
| ClearanceGranted / ClearanceDenied | event | requestId, aircraftId, reservationId?, reason?, airportVersion, controlEpoch | tower.events |
| ReceiveSimulatedPermission | command | requestId, reservationId?, decision, airportVersion, controlEpoch | aircraft.commands |
| AcknowledgeMessage | command | acknowledgedId, requestId?, outcome | tower.commands (reverse direction aircraft.commands if needed) |
| RunwayOccupied / RunwayReleased | command/report | runwayId, reservationId, aircraftId, aircraftVersion | tower.commands |
| RunwayStateChanged | event | runwayId, availability, reservationId?, occupantId?, airportVersion | airport.events |
| WeatherUpdated | event | region, source, conditions, validityTick | weather.events |
| ReceiveWeatherReport | command | region, conditionVersion, conditions, validityTick | aircraft.commands |
| ConflictDetected / ConflictCleared | event | pairIds, snapshotVersion, toyScore, status | airspace.conflicts |
| ReceiveTrafficWarning | command | conflictId, snapshotVersion, status | aircraft.commands |
| ObservationUpdated | observation | providerId, observedId, position, sourceTimestamp, fetchedAt, quality | observation.aircraft.telemetry |

Use explicit type names, not slash-combined names at runtime. Add tests for each individual message schema. Later add emergency, handover, failure injection, recovery and replay commands via ADRs. Heartbeats are optional liveness signals, not proof of aircraft position. No real aircraft control.

## Example request workflow
```mermaid
sequenceDiagram
  participant A as Aircraft actor
  participant K as Kafka
  participant T as Airport writer
  participant G as Radar gateway
  A->>K: RequestLanding (requestId)
  K->>T: RequestLanding
  T->>K: RequestQueued
  K->>G: RequestQueued
  Note over T: Serialized policy / manual approval, validate epoch + reservation
  T->>K: ClearanceGranted and addressed permission command
  K->>A: ReceiveSimulatedPermission
  A->>K: AcknowledgeMessage
  K->>T: AcknowledgeMessage
  Note over A,T: Later matching simulated occupancy/release reports
```

Outputs on separate topics are not globally atomic in MVP. UI tolerates partial ordering; authoritative crash gap fails session until V2 recovery. Acknowledgement means receipt/processing, not runway release. Lost/duplicate acknowledgement may cause retry with same permission identity; aircraft must not apply twice. Rejections include reason codes such as STALE_EPOCH, INVALID_STATE, UNKNOWN_REQUEST, BUSY, WRONG_SESSION, WRONG_IDENTITY, OVERLOADED. Never accept observation ID as aircraft target.
