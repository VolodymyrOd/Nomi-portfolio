# 0005. Navigation 3 with keys owned by each feature

**Status:** accepted

## Context

A single `sealed interface Route` in the app module made every feature depend on one shared file,
and moving features into their own modules would have turned that file into a cross-feature
dependency.

## Decision

Navigation 3, where the back stack is a plain list of keys. Each feature module declares its own
`@Serializable` keys implementing `AppNavKey`, an `entryProvider` block that renders them, and the
registration of its keys for saved state. Moves between features are callbacks supplied by the
shell. Each bottom tab keeps its own back stack.

## Consequences

- A feature can be added or removed by touching the shell only.
- `AppNavKey` requires an analytics screen name, so a new screen cannot ship unnamed; a test in the
  shell checks names are unique across features.
- Non-Android targets cannot serialize keys by reflection, so every feature must register its keys
  explicitly.
