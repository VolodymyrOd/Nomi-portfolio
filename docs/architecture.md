# Architecture

Nomi follows Google's [guide to app architecture](https://developer.android.com/topic/architecture)
- UI, domain and data layers with unidirectional data flow - and the modularization approach of
[Now in Android](https://github.com/android/nowinandroid), applied to a Kotlin Multiplatform
project where almost everything, UI included, lives in `commonMain`.

## Modules

| Module | Holds | May depend on |
|---|---|---|
| `androidApp` | `Application`, `Activity`, the `prod` / `demo` flavors | `shared` |
| `iosApp` | SwiftUI entry point; Firebase, Google and Apple sign-in in Swift | the `Shared` framework |
| `shared` | App shell: `NavDisplay`, tab back stacks, Koin wiring, the iOS framework | everything below |
| `feature:home`, `deck`, `study`, `statistics`, `profile`, `onboarding` | Screens, ViewModels, nav keys, a Koin module | `core:domain`, `core:model`, `core:ui`, `core:designsystem`, `core:analytics`, `core:common`, plus the service modules a feature needs |
| `core:domain` | Repository contracts, use cases, the learning algorithms | `core:model`, `core:common`, `core:analytics` |
| `core:model` | Plain data: `Deck`, `Card`, `CardSrsState`, `ReviewLog`... | nothing |
| `core:data` | Repository implementations, settings storage | `core:domain`, `core:database`, `core:platform` |
| `core:database` | Room entities, DAOs, migrations, exported schemas | `core:common` |
| `core:platform` | `expect`/`actual` and interface-backed device services | `core:domain`, `core:model` |
| `core:network` | Ktor client; page, transcript and PDF readers | `core:model` |
| `core:auth`, `core:ai`, `core:analytics` | Contracts for the backend, Android Firebase implementations, demo implementations | `core:common`, `core:model` |
| `core:ui`, `core:designsystem`, `core:resources` | Shared composables, theme and components, strings | `core:model` |
| `core:testing` | Fakes, `runViewModelTest`, test dispatchers | the contracts it fakes |

The rules a feature lives by are written once, in the `nomi.kmp.feature` convention plugin: it gets
the domain, the UI kit and analytics, and nothing else by default. A feature cannot import another
feature or `core:data` because the dependency does not exist. `ArchitectureTest` (Konsist) restates
the rules against the sources and also covers what Gradle cannot, such as Compose imports creeping
into `core:domain`.

## A screen, end to end

```
XxxRoute(viewModel, navigation callbacks)        <- stateful: collects state, observes effects
  └─ XxxScreen(state: XxxUiState, onAction)      <- stateless: previews and UI tests use this
        │ onAction(XxxAction)
        ▼
XxxViewModel                                     <- StateFlow<XxxUiState>, Flow<XxxEffect>
        │ use cases / repository contracts
        ▼
core:domain  ──implemented by──  core:data  ──>  Room / settings / platform services
```

- `UiState` is an `@Immutable` data class. Derived values (counts, sort order, progress) are
  computed in the ViewModel, off the main thread, so recomposition stays cheap.
- `Action` is a `sealed interface`; the ViewModel exposes a single `onAction`.
- One-off effects - "deck created, open it", "ask for notification permission" - go through a
  `Channel` exposed as a `Flow` and are collected with `ObserveEffects`, so they are never replayed
  on recomposition.
- ViewModels receive use cases and interfaces only; no ViewModel sees Room, Ktor or Firebase.

## Domain

The learning policy is the most valuable code in the app and is deliberately boring: pure functions
and small classes, no clock and no I/O.

- `SrsScheduler` - the next state of a card after a rating.
- `StageQueueBuilder`, `StudySessionController` - what to study now, and when a stage is done.
- `StatisticsCalculator`, `StreakFreezePolicy` - every figure on the statistics screen, derived
  from the review log.
- `ReminderPlanner` - which reminder to send, and when.

Use cases exist where there is orchestration to share, not as pass-throughs. `RecordReviewUseCase`
is the canonical one: write the review, check the daily goal, refresh the reminder and the widget,
archive a deck that was just finished.

## Data

The database is the single source of truth; repositories expose `Flow`s that re-emit on every
change. DAOs are drawn around transactions, not tables: `StudyProgressDao` owns everything a review
touches (SRS state, the review log, the status snapshot on the card) so that one answer is one
transaction. Schema changes ship with a migration and an exported schema, and `MigrationTest`
upgrades a first-release database to the current version.

## Platform seams

Two techniques, chosen per case:

- **Interfaces injected at the entry point** for anything that needs an `Activity`, a
  `UIViewController` or a native SDK best used from Swift: `AuthProvider`, `DeckGenerator`,
  `AnalyticsService`, `AppReviewLauncher`. On iOS these are implemented in Swift against the
  exported Objective-C protocols.
- **`expect`/`actual`** for small, stateless platform calls (text recognition, locale switching,
  database builders), and interfaces with `Android*`/`Ios*` classes where tests need to substitute
  them (`ConnectivityChecker`, `TextToSpeechService`).

The same seams give the demo build: `DemoAuthProvider`, `DemoDeckGenerator` and
`NoOpAnalyticsService` replace the Firebase-backed implementations. Android selects them with a
product flavor, iOS when the Firebase config is absent from the bundle.

## Navigation

Navigation 3. Every feature declares `@Serializable` keys implementing `AppNavKey` - which forces
each key to name itself for `screen_view` analytics - plus an `EntryProviderScope` extension that
renders them and a function that registers them for saved-state serialization. Features navigate
to each other only through callbacks the shell passes in.

`AppNavigation` keeps one back stack per bottom tab and hands `NavDisplay` the concatenation, so a
tab's screens and ViewModels survive a switch to another tab.

## Dependency injection

Koin. Each module contributes its own Koin module; `appModule` in `shared` only includes them.
Bindings that need an `Activity` live in a module loaded and unloaded with that Activity. Koin's
`verify()` checks the whole graph in a unit test.

## Quality gates

- detekt with the ktlint rule set, a per-module baseline for legacy findings, none for new code.
- Kover across all modules, merged at the root.
- CI: static analysis, JVM tests, the demo APKs, iOS simulator tests, and a secret scan.
