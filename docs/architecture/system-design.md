# System architecture

Status: proposed. See ADR-001, 020, 021, 030. All behaviour below is simulated.

## Context (C4 level 1)
```mermaid
flowchart LR
  H[Human controller] -->|Simulated commands| S[AIRSPACE simulator]
  O[Observer] -->|Read only| S
  F[External flight observations] -->|Read only| S
  W[Weather / geography sources] -->|Read only| S
```

## Container view (C4 level 2, MVP)
```mermaid
flowchart TB
  UI[React radar] <-->|WebSocket / bootstrap HTTP| G[Radar gateway]
  G <-->|Events / validated ingress| K[(Kafka)]
  S[Simulation service] <-->|Aircraft commands / events| K
  T[Air traffic service] <-->|Tower commands / events| K
  S --> M[Metrics]
  T --> M
  G --> M
```

| Deployable | Owned modules | Responsibility |
|---|---|---|
| simulation-service | clock, scenario, aircraft, execution engine, synthetic weather | Own aircraft state and movement; publish telemetry; consume addressed commands; generate synthetic weather |
| air-traffic-service | airspace tracking, conflict engine, tower and airport | Own tower/airport aggregate; maintain derived tracks; publish simulated decisions and warnings |
| radar-gateway | command ingress, read projections, WebSocket | Validate user inputs; submit commands; expose derived views; never decide runway ownership |
| web-dashboard | radar, controls, messages | Render and interact, no domain decisions |
| Kafka | partitioned topics | Asynchronous transport; retained logs, later snapshots |

Initial single instance of each service. Only scale replicas after ownership and recovery are implemented. Modules inside an app can use typed local interfaces, except aircraft-to-tower interactions must always cross Kafka. No distributed RPC needed for MVP. HTTP only for health/bootstrap, WebSocket for UI. Future standalone clock, tracking, conflict, weather and replay services are extraction candidates, not initial deployment requirements.

## Data flows
1. Session starts, scheduler creates ticks and scenario generator registers fictional aircraft.
2. Each actor processes ticks and incoming messages sequentially; aircraft publish latest telemetry to Kafka.
3. Tracker consumes telemetry into versioned read state; conflict engine computes from immutable snapshots and sends results to tower aggregate via local command ingress or Kafka if extracted.
4. Aircraft publish requests to airport-keyed tower command topic. Tower serializes manual/automatic decisions and airport reservation updates. It publishes directed aircraft commands and decision events.
5. Synthetic weather emits events; tower validates region and broadcasts addressed weather messages. Aircraft never call tower directly.
6. Gateway consumes separate projections/events and streams a bounded UI feed; user input goes back to Kafka as a command, not direct state mutation.
7. V2 external adapters publish separate observation data, or normalized weather/geography inputs. No route from observation to aircraft command topics.

## Internal module architecture (C4 level 3)
- Domain: pure Kotlin types, reducers, policies, invariants, no Spring/Kafka.
- Application: use cases, orchestration, mailbox dispatch, ports.
- Adapters: Kafka codecs/listeners, executors, HTTP/WebSocket, external APIs, instrumentation.
- Bootstrap: wiring and configuration. Domain dependencies point inward. Shared event-contracts module contains wire DTOs and versions; do not share mutable domain aggregates across applications.

## Deployment and failure boundaries
Docker Compose for local Kafka and optional monitoring, with apps runnable via Gradle or containers. Create topics explicitly. Keep credentials and config outside source; bind local-only until secured. MVP session fails visibly on authoritative service loss, and new session IDs prevent stale inputs affecting reset. V2 adds replay and recovery before failover. Kubernetes, global networking, multi-region storage, authentication providers and exact dependency versions remain deferred.
