# 0004. Room KMP as the single source of truth

**Status:** accepted

## Context

All learning data is local; the app must work offline and every screen shows figures derived from
the same reviews. SQLDelight and Room both support KMP.

## Decision

Room 3 with the bundled SQLite driver. Repositories expose `Flow`s from DAO queries, so screens
update when the data changes rather than when someone remembers to refresh them. Statistics are
never stored: they are derived from an append-only review log. DAOs are grouped by transaction:
everything a single review writes is one `@Transaction`.

## Consequences

- Annotation-based DAOs familiar to Android developers, with compile-time query checks and
  exported schemas for migrations.
- KSP runs per target, which adds to build time.
- The bundled driver has no JVM native library in host tests, so database tests run on the iOS
  simulator.
