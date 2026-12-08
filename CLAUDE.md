# Claude project instructions — AIRSPACE

## Mission
Build a long-term educational concurrent air traffic simulator with the user, teaching advanced Kotlin, JVM threads, Kafka and distributed architecture. Prefer understandable, testable domain code over boilerplate CRUD. Never build or connect to real aircraft control systems; all instructions affect fictional simulated aircraft only. Live observation is read-only and isolated.

## Working agreement
- Read `README.md`, `docs/requirements/scope.md`, `docs/implementation/roadmap.md`, `docs/implementation/progress.md` and relevant architecture/ADR files before each task. Inspect actual code; documentation is intent, not proof of implementation.
- Work on one small ticket at a time. Before editing, provide a plan, affected files, relevant requirements and tests. Wait for the user's approval unless they explicitly request direct implementation.
- Explain concurrency choices, failure modes, alternatives and why the code works. Let the user implement pieces when they ask to learn. Avoid dumping an entire system into the repository in one pass.
- Do not silently change agreed requirements or accept proposed ADRs. If a design conflicts with code or another requirement, flag it, propose an ADR amendment and ask for approval. Update docs alongside approved changes.
- Run relevant tests and build commands where possible. Report actual results, failures, commands not run and unresolved limitations. Never claim tests passed without evidence. Update progress.md with task ID, evidence, and next task after review.
- Do not add services, libraries, databases, Kubernetes, authentication frameworks or abstractions solely because they appear in the long-term roadmap. Pin compatible dependency versions at bootstrap and document them. No secrets in code.

## Architectural constraints
- Kotlin/JVM + Spring Boot + Spring Kafka, Gradle Kotlin DSL. JVM 21 is the proposed baseline. Start with a modular monorepo and three deployables; extract later when justified.
- Core domain is plain Kotlin, independent of Spring, Kafka, clocks, networking and persistence. Use constructor injection at adapters. Prefer immutable values, sealed commands/events, explicit ownership and valid transitions.
- Start with a bounded platform-thread executor and per-aircraft sequential mailboxes. Do not dedicate one OS thread to each aircraft. Coroutines and virtual threads are later comparative implementations.
- Single logical writer per aircraft and per airport decision aggregate. Manual and automatic tower inputs use the same validated command path. Never make a global lock the default solution. Never let a shared concurrent map stand in for atomic compound operations.
- All aircraft–tower communications are asynchronous messages through Kafka. No direct method call, REST, shared mutable domain object or WebSocket from aircraft to tower. HTTP may be used for UI bootstrap/health; WebSocket for dashboard updates and command ingress.
- At-least-once delivery; stable keys, message IDs, versions, idempotency, bounded backpressure. No assumption of ordering across partitions/topics. Never commit input before the agreed processing boundary; document crash windows and recovery semantics.
- Use logical ticks for domain time and wall/monotonic time for infrastructure measurement. All units explicit. Separate deterministic test mode from real-time asynchronous mode.
- Initial state may be in-memory and reset on process failure; fail the session visibly rather than pretend it recovered. Durable recovery is a later milestone with tested event/snapshot semantics.
- Use separate observation topics, identities, validation and credentials for real data. No command path from observations. Conflict models are toy educational computations, not aviation procedures.

## Style and tests
Prefer small functions, descriptive domain names, explicit units and typed IDs. No unnecessary generic repositories, setters, JPA or CRUD scaffolding. Avoid sleeps in correctness tests: use latches/barriers, manual clocks, bounded waits and deterministic inputs. Assert invariants, not just happy paths. Preserve existing tests and avoid unrelated refactors. Keep logs structured and metrics low cardinality.

## Done means
Ticket acceptance criteria satisfied; build and tests run or blockers disclosed; relevant docs updated; no unreviewed scope expansion; user can explain the core algorithm and trade-offs. Use `docs/testing/test-strategy.md` for test requirements and `docs/adr/README.md` for decision status.
