# Architecture decision records

Short notes on the choices that shape the codebase: the context, what was decided, and what it
costs. A record is not rewritten when a decision changes; a new one supersedes it.

| # | Decision |
|---|---|
| [0001](0001-shared-compose-ui.md) | Share the UI with Compose Multiplatform, not only the logic |
| [0002](0002-native-sdks-behind-interfaces.md) | Use native SDKs from Swift behind Kotlin interfaces |
| [0003](0003-koin.md) | Koin for dependency injection |
| [0004](0004-room-single-source-of-truth.md) | Room KMP as the single source of truth |
| [0005](0005-navigation-per-feature.md) | Navigation 3 with keys owned by each feature |
| [0006](0006-demo-build.md) | A demo build instead of committed backend config |
