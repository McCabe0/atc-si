# P1-03: Seeded random and scheduled scenario generator

**Branch:** `p1-03-scenario-generator` · **Module:** `modules/scenario-engine` (`dev.airspace.scenario`)
**Roadmap acceptance:** same controlled input produces same fixture; cap and validate population.
**Requirements:** ACR-001, ACR-008, SIM-004, SIM-005, NFR-009. **ADR:** ADR-026 (accepted 2026-12-09).
**Owner decisions:** population cap 999 (3-digit callsign numbers); per-aircraft seeded streams (`java.util.SplittableRandom`).
**Out of scope:** routes/waypoints (ACR-003), aircraft types, running aircraft (P1-04/P1-05), weather fixture, Spring/Kafka.

**Who writes what:** planned: owner writes every sub-ticket. Actual: owner wrote P1-03a code; Claude wrote all tests and the code for P1-03b–e at the owner's request (2026-12-09).
types and TODOs, reviews each sub-ticket with file:line evidence, runs the build and updates docs.

Each sub-ticket has matching `TODO(P1-03x)` comments with hints in the code. Work in order: each one builds on the last.
Tests go in `modules/scenario-engine/src/test/kotlin/dev/airspace/scenario/`. Use `assertThrows<IllegalArgumentException> { ... }` for rejections.

---

## P1-03a: Registration (`RegisterAircraft.kt`)

**Goal:** one validated "aircraft enters the scenario" value, and its first snapshot.

**Acceptance criteria**
- [x] Only PARKED, CRUISING, DESCENDING, APPROACHING are accepted as starting phases.
- [x] Decided and tested: a ground phase above altitude 0 fails at registration, or only at `toInitialState()`.
- [x] `toInitialState(simulationId)` gives version 0, `lastTick = spawnTick`, no outstanding request, same id/callsign/phase/position/velocity.

**Tests** (`RegisterAircraftTest.kt`)
- every starting phase accepted; every other phase rejected (loop over `AircraftPhase.entries`)
- initial state fields as above
- the ground-altitude decision

**Suggested helper:** `fun departure(n: Int, tick: Long = 0) = RegisterAircraft(AircraftId("AC-%04d".format(n)), Callsign("SIM%03d".format(n)), LogicalTick(tick), AircraftPhase.PARKED, Position(0.0, 0.0, 0.0), Velocity.STATIONARY)`. You will reuse it in P1-03b/c.

---

## P1-03b: Fixture validation and ordering (`ScenarioFixture.kt`)

**Goal:** one place that enforces the population cap, uniqueness and a stable order.

**Acceptance criteria**
- [x] `STABLE_ORDER` comparator in the companion: spawn tick, then aircraft id.
- [x] Constructor rejects: 0 registrations; more than 999; duplicate id; duplicate callsign; out-of-order list.
- [x] `of()` sorts with `STABLE_ORDER`, then validates via the constructor.

**Tests** (`ScenarioFixtureTest.kt`)
- `of()` with a shuffled list returns them sorted by (tick, id); equal ticks ordered by id
- constructor with an unsorted list throws (`of()` with the same list does not)
- 0 and 1000 registrations rejected; 1 and 999 accepted (boundaries)
- duplicate id rejected; duplicate callsign (different ids) rejected

---

## P1-03c: Digest (`ScenarioFixture.digest()`)

**Goal:** a fingerprint that proves "same input, same fixture" across runs and machines (ADR-026 evidence).

**Acceptance criteria**
- [x] SHA-256, lowercase hex, 64 characters, over the canonical text in the KDoc.
- [x] Equal fixtures give equal digests; changing any single field changes the digest.

**Tests** (add to `ScenarioFixtureTest.kt`)
- two separately built equal fixtures: same digest
- digest is 64 chars of `[0-9a-f]`
- change one thing at a time (a position by 0.001 m, a tick, the simulation id): digest differs

---

## P1-03d: Config and random generation (`RandomScenario.kt`)

**Goal:** seeded, reproducible random scenarios with a validated config.

**Acceptance criteria**
- [x] `ScenarioConfig` rejects every invalid value in its KDoc (including NaN, single-value ranges, lowercase prefix).
- [x] `streamFor(seed, index)` depends only on `(seed, index)`.
- [x] `generate` uses one stream per aircraft, draws in a fixed order, and returns `ScenarioFixture.of(...)`.
- [x] No unseeded randomness anywhere in the module.

**Tests** (`RandomScenarioTest.kt`)
| Test | How |
|---|---|
| Same input, same fixture | generate twice: `assertEquals` on fixtures and on `digest()` |
| Different seed, different fixture | digests for seed 1 and seed 2 differ |
| Growing the population does not change existing aircraft | population 10 vs 20: the first 10 aircraft equal **by id** (sort by id first; list order is by spawn tick) |
| Golden digest | run once, check the fixture looks sane, paste the digest into the test; from then on it catches accidental changes |
| Values in range | every registration: spawn tick < window; departures PARKED, altitude 0, stationary; arrivals in altitude/speed ranges, heading in [0, 360) |
| Every aircraft is valid | `registrations.forEach { it.toInitialState(simulationId) }` does not throw |
| `departureShare` 1.0 and 0.0 | all PARKED / none PARKED |
| Bad config rejected | population 0, 1000, -1; window 0; share -0.1, 1.1, NaN; reversed or single-value range; NaN in a range; prefix `"sim"`, `"SI"` |

---

## P1-03e: Named fixtures (`Fixtures.kt`)

**Goal:** small known scenarios for later tickets (runway competition in P2, toy conflicts in P3, the 100-aircraft MVP run in P1-05).

**Acceptance criteria**
- [x] `twoCompetingDepartures`: two PARKED aircraft at tick 0.
- [x] `crossingPaths`: two CRUISING aircraft at the same altitude whose paths cross at the origin after 50 s.
- [x] `mixed100(seed)`: 100 aircraft with both departures and arrivals; same seed, same digest.

**Tests** (`FixturesTest.kt`)
- departures: size 2, both PARKED, both tick 0
- crossing: apply `Motion.advance(position, velocity, 50.0)` to each; both end at about (0, 0) within 1e-9 m
- mixed100: size 100, contains at least one PARKED and one airborne, digest stable for one seed

---

## Done when
- [x] All sub-tickets ticked; `gradlew build` green.
- [x] Reviewed: P1-03a owner code reviewed; b–e written by Claude at owner request.
- [x] `simulation-clock.md` "Implemented (P1-03)" added (Claude); domain-model.md needed no change.
- [x] `progress.md` P1-03 entry with exact test counts and the golden digest seed.
- [ ] Owner can explain: why one stream per aircraft, why a digest beats `equals` for cross-machine proof, and why the seed alone does not make the distributed system deterministic.
