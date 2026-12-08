# Traditional radar dashboard and WebSocket API

ADR-013, 019, 027. Proposed React + TypeScript + Canvas. UI is a projection; no domain decisions.

Layout: central radar with range rings, heading vectors, selected callsign, altitude/speed, simplified trails, runway and airport labels; side panel for mode, arrival/departure queues, runway state, weather and alerts; bottom communication log; session controls (start, pause, resume, speed, stop); explicit SIMULATION / LIVE OBSERVATION labels. Live observation disables all command controls and has no command route. Use pan/zoom, keyboard-accessible controls, textual aircraft list and distinguish alerts by shape/text not colour alone.

Gateway maintains read projections from Kafka independent consumer group. On connect, send versioned snapshot then deltas; coordinate snapshot/delta boundary with monotonic gateway stream sequence and connection epoch. On gap, reconnect/resnapshot. Track event age and display stale/disconnected state. UI may interpolate display only, never infer authority. Coalesce latest telemetry per aircraft at configurable cadence (initial 5 Hz flush, 1 Hz aircraft reports). Preserve significant message outcomes via bounded queue; on overflow disconnect with resync requirement, expose metrics. No unbounded per-client buffers. Keep bounded communication history in MVP.

Suggested WebSocket JSON contract:
```json
{"type":"snapshot","sessionId":"sim-1","streamEpoch":"g-1","seq":10,"payload":{"tracks":[],"tower":{},"weather":{},"status":"RUNNING"}}
```
```json
{"type":"command","commandId":"c-1","sessionId":"sim-1","action":"submitDecision","payload":{"requestId":"r-1","decision":"APPROVE","expectedControlEpoch":2,"expectedAirportVersion":15}}
```
Server frames: snapshot, trackDelta, towerDelta, communication, alert, weatherDelta, commandReceipt, commandOutcome, resyncRequired. Receipt acknowledges ingress only; outcome comes from authoritative domain. Validate message sizes, session, identity, permission and schema. HTTP health and bootstrap optional, no CRUD. Bind local-only initially; before public access add authentication, authorization, TLS, origin validation and rate limits.

Tests: render known fixture, zoom/pan, reconnect gap, slow client, stale tracks, disabled observation controls, manual command outcome, mode change invalidates stale UI submission. Canvas animation must not drive simulation ticks. Performance target measured with one local browser first.
