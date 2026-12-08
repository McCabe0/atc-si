# Working with Claude

Use Claude Code in the repository root where CLAUDE.md is available, or attach relevant Markdown files in a chat/project. Do not assume a chat can access your local files. Start with only relevant docs to avoid unnecessary context. Keep the docs in Git beside implementation.

## Session prompts (copy as needed)

### Start a ticket
Read CLAUDE.md, progress.md, roadmap.md and the relevant requirements/ADRs. Inspect current code and tests. Work on [TICKET] only. Explain the problem, propose a small implementation plan and acceptance tests, identify assumptions and wait for approval before edits. Teach me the Kotlin/concurrency concepts; do not add future scope.

### Review my implementation
Review my diff for [TICKET]. Focus on thread ownership, races, lifecycle, bounded queues, message ordering, idempotency, domain invariants and test gaps. Prioritise findings by severity with file/line evidence. Do not rewrite everything; suggest the smallest fixes and explain why.

### Debug a concurrency bug
Read the engine design and failing tests. Reproduce the failure using latches, barriers or a manual clock rather than sleeps. Explain the interleaving and propose a minimal fix. Add a regression test. Show actual test output and remaining uncertainty.

### Evaluate a decision
Read the ADR and related requirements. Compare alternatives in our learning context. Do not silently change the design. Draft an ADR revision, consequences, migration and tests. Wait for my approval.

### End a session
Run relevant checks, report actual commands/results, summarize changes, update progress.md and list the next ticket. Do not mark untested work complete. Note any divergence from the ADRs.

## Learning loop
First ask for an explanation and a small example, then try implementing the core logic yourself if desired. Ask Claude to review rather than generate everything. Commit each accepted vertical slice. Use a separate experiment branch for intentionally broken concurrency examples. Avoid sending secrets or private external API credentials.
