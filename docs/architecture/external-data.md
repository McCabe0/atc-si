# External observations, weather and airport geography

ADR-014, 020, 029. V2 integrations only; synthetic inputs first.

Potential sources (not verified for current access/pricing): OpenSky Network flight observations (https://openskynetwork.github.io/opensky-api/), Aviation Weather Center (https://aviationweather.gov/data/api/), and an airport geography dataset to be chosen. Review API terms, quotas, coverage, authentication, redistribution and data retention before implementing. Live feeds may be delayed, incomplete or stale. No operational claims.

Flight adapter: poll within provider limits, normalize identifiers and units, preserve provider source timestamp and fetchedAt, validate missing/invalid coordinates, mark stale or unavailable. Publish only to observation.aircraft.telemetry.v1, using distinct ObservedAircraftId and separate credentials. Observation dashboard is read-only. Any use of observed data to seed a toy scenario creates new fictional identities and copies permitted static inputs into a separate session; never a direct control link.

Weather: MVP synthetic deterministic conditions (wind, visibility, temperature, condition label), versioned by region and tick. WeatherUpdated is consumed by tower which broadcasts addressed reports to simulated aircraft. V2 normalized real weather adapter may supply scenario inputs after explicit selection; track source, validity and age. Unknown/stale status must be visible, not invented as a fresh observation. External failures use timeout, bounded retry/backoff, rate limits and circuit breaker. Isolate I/O pool from movement computation.

Airport geography: start with fictional configuration files, then import real-world geographic metadata as scenery only. Validate license, units and coordinate references. No runway clearance algorithms based on real airport operational data. Worldwide coordinate handling requires separate ADR and tests near poles/date line; local Cartesian model remains MVP.
