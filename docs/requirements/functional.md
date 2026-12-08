# Functional requirements

M = MVP, V2 = second release, V3 = distributed expansion. Each row is a stable requirement ID; acceptance examples appear in roadmap and test strategy.

| ID | Requirement | Release |
|---|---|---|
| ACR-001 | Generate autonomous fictional aircraft | M |
| ACR-002 | Maintain independent owned aircraft state | M |
| ACR-003 | Follow simplified configured routes | M |
| ACR-004 | Model position, altitude, speed and heading | M |
| ACR-005 | Publish sequenced telemetry | M |
| ACR-006 | Communicate with tower only via asynchronous messages | M |
| ACR-007 | Request simulated takeoff/landing permission and react to replies | M |
| ACR-008 | Generate random and scheduled flights | M |
| ACR-009 | Model fuel consumption | V2 |
| ACR-010 | Model differing fictional aircraft performance | V2 |
| ACR-011 | Model mechanical failure states | V2 |
| ACR-012 | Model simplified weather-dependent behaviour | V2 |
| ACR-013 | Support long-distance simulated journeys | V3 |
| ATC-001 | Automatically manage simulated traffic | M |
| ATC-002 | Allow human tower control | M |
| ATC-003 | Switch controller modes with explicit authority fencing | M |
| ATC-004 | Manage arrival requests | M |
| ATC-005 | Manage departure requests | M |
| ATC-006 | Accept or reject simulated requests with reason | M |
| ATC-007 | Track runway occupancy and reservations | M |
| ATC-008 | Show tower communication history | M |
| ATC-009 | Detect toy simulated trajectory conflicts | M |
| ATC-010 | Send simulated traffic warnings via tower | M |
| ATC-011 | Model fictional emergency request priority | V2 |
| ATC-012 | Recommend decisions for human approval | V2 |
| ATC-013 | Coordinate simulated towers | V3 |
| ATC-014 | Transfer sector ownership | V3 |
| APT-001 | Support fictional airports | M |
| APT-002 | Support exclusive simulated runway reservations | M |
| APT-003 | Maintain airport operational state | M |
| APT-004 | Import real airport geography for simulation | V2 |
| APT-005 | Support multiple runways | V2 |
| APT-006 | Simulate runway closures | V2 |
| APT-007 | Simulate gates/taxiways | V3 |
| APT-008 | Support worldwide simulated airports | V3 |
| WTH-001 | Generate synthetic weather | M |
| WTH-002 | Publish weather to tower | M |
| WTH-003 | Tower communicates weather to simulated aircraft | M |
| WTH-004 | Retrieve real aviation weather as observation | V2 |
| WTH-005 | Simulate evolving weather | V2 |
| WTH-006 | Simulate severe weather scenarios | V2 |
| WTH-007 | Model regional simulated weather | V3 |
| RAD-001 | Render traditional ATC-style radar | M |
| RAD-002 | Show callsign, position, altitude, speed, heading | M |
| RAD-003 | Show simplified trajectories | M |
| RAD-004 | Display potential conflict alerts | M |
| RAD-005 | Show tower communication log | M |
| RAD-006 | Display arrival/departure queues | M |
| RAD-007 | Select and inspect aircraft | M |
| RAD-008 | Zoom and pan radar | M |
| RAD-009 | Submit human simulated tower commands | M |
| RAD-010 | Display historical tracks | V2 |
| RAD-011 | Display airspace sectors | V3 |
| RAD-012 | Support multiple airport views | V3 |
| SIM-001 | Start and stop session | M |
| SIM-002 | Pause and resume logical time | M |
| SIM-003 | Change simulation speed | M |
| SIM-004 | Configure aircraft population | M |
| SIM-005 | Seed scenario generation and reproduce controlled tests | M |
| SIM-006 | Support isolated live read-only observation | V2 |
| SIM-007 | Record and replay authoritative simulation events | V2 |
| SIM-008 | Inject simulated and infrastructure faults in local tests | V2 |
| SIM-009 | Run independent sessions | V3 |
| SIM-010 | Support distributed worldwide simulation | V3 |

## MVP acceptance scenario
Launch one fictional airport with one runway and 100 aircraft (some queued, some airborne). Observe moving targets and communications. Switch from auto to manual and back; a pending request can be answered in manual mode without bypassing runway invariants. Inject a toy conflicting trajectory and observe a warning. Change synthetic weather and see a tower message delivered to aircraft. Pause and resume; no domain motion while paused. Demonstrate bounded multithreaded execution and asynchronous Kafka communication, plus invalid and duplicate command tests. No external API or relational database is required.
