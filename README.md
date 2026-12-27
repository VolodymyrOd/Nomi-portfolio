# Nomi

[![CI](../../actions/workflows/ci.yml/badge.svg)](../../actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.12.0-4285F4?logo=jetpackcompose&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-3DDC84)
![License](https://img.shields.io/badge/license-Apache--2.0-blue)

**Nomi turns any topic, photo, web page, YouTube video or PDF into a spaced-repetition vocabulary
course.** One Kotlin codebase - UI included - ships as a native app on Android and iOS.

It is a production app, not a sample: it is live on
[Google Play](https://play.google.com/store/apps/details?id=com.nomi.app.learning) and the
[App Store](https://apps.apple.com/us/app/nomi-learn-words-with-ai/id6796715968), and this
repository is its source, restructured to show how I build Kotlin Multiplatform apps.

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.nomi.app.learning"><img
    src="https://img.shields.io/badge/Google_Play-Get_the_app-414141?style=for-the-badge&logo=googleplay&logoColor=white"
    alt="Get Nomi on Google Play"></a>
  <a href="https://apps.apple.com/us/app/nomi-learn-words-with-ai/id6796715968"><img
    src="https://img.shields.io/badge/App_Store-Download-0D96F6?style=for-the-badge&logo=appstore&logoColor=white"
    alt="Download Nomi on the App Store"></a>
</p>

<p align="center">
  <img src="docs/images/home.png" width="22%" alt="Home: decks and today's progress">
  <img src="docs/images/study.png" width="22%" alt="Study: a flashcard with its rating buttons">
  <img src="docs/images/deck.png" width="22%" alt="Deck: mastery and the word list">
  <img src="docs/images/statistics.png" width="22%" alt="Statistics: streak and reviews per day">
</p>

## Try it in two minutes

No accounts and no keys needed. A fresh clone builds a **demo** variant that keeps everything on
the device: guest sign-in, decks from a built-in word list instead of the model, no analytics.

```bash
./gradlew :androidApp:installDemoDebug
```

On iOS, open `iosApp/iosApp.xcodeproj` and run on a simulator. The store build differs only in
what sits behind four interfaces - see [Building](docs/building.md).

## What it does

- **Decks from anything.** Type a topic, paste text, point at a web page or a YouTube video, pick a
  PDF, or photograph a page (on-device OCR). Gemini turns it into cards with transcription,
  definition and an example; words you already know are skipped.
- **Spaced repetition.** An SM-2-based scheduler with swipe ratings. A word counts as learned only
  after it is recalled in both directions on two different days; a "Pro" path adds typed recall.
- **Practice without side effects.** Quiz, typing and flashcard drills that never touch the real
  schedule.
- **Progress you can see.** Streaks with earned freezes, reviews per day, an activity calendar,
  per-deck mastery - all derived from an append-only review log, nothing stored twice.
- **Reminders and widgets.** Local notifications that pick the most useful message (streak at
  risk, cards due, a nudge), and home-screen widgets on both platforms.
- **34 learning languages**, CEFR levels, and an in-app UI language switch (English, Spanish,
  Ukrainian).

## Architecture

Six feature modules sit on a layer of core modules. Features never depend on one another or on the
data layer; the `shared` module is only the app shell that wires them together and builds the iOS
framework.

```mermaid
flowchart TB
    subgraph apps[" "]
        androidApp
        iosApp["iosApp (SwiftUI shell)"]
    end
    shared["shared<br/>NavDisplay, tab stacks, DI wiring"]
    subgraph features["feature"]
        home & deck & study & statistics & profile & onboarding
    end
    subgraph ui["UI core"]
        coreUi["core:ui"] --> designsystem["core:designsystem"]
    end
    subgraph domainLayer["domain"]
        domain["core:domain<br/>use cases, repository contracts,<br/>SRS and statistics algorithms"]
        model["core:model"]
    end
    subgraph dataLayer["data"]
        data["core:data"] --> database["core:database (Room)"]
    end
    subgraph services["platform services"]
        platform["core:platform"] & network["core:network"] & auth["core:auth"] & ai["core:ai"] & analytics["core:analytics"]
    end

    androidApp --> shared
    iosApp --> shared
    shared --> features
    shared --> data
    features --> coreUi
    features --> domain
    features -.-> services
    data --> domain
    data --> platform
    domain --> model
```

- **Unidirectional data flow on every screen.** `XxxRoute` collects a ViewModel's
  `StateFlow<UiState>` and hands it to a stateless `XxxScreen(state, onAction)` with light and dark
  previews. Events go up as a `sealed interface` of actions; one-off effects come down a `Channel`.
- **Business rules are plain Kotlin.** The scheduler, the stage queues, statistics, streak freezes
  and reminder planning take a clock and data and return data - no Android, no iOS, no I/O.
- **Platform code behind interfaces.** Auth, the model, analytics and in-app review are interfaces
  implemented with the native SDKs - in Swift on iOS - and injected at the entry point. That is
  also what makes the demo build a one-line swap.
- **Navigation per feature.** Each feature declares its own `@Serializable` keys and its
  `entryProvider` block on Navigation 3; the shell only routes between them. Every tab keeps its own
  back stack across tab switches, configuration changes and process death.
- **Convention plugins** in `build-logic` hold the KMP, Compose, feature, Room and quality setup,
  so a module's build file states only what makes it different.

More in [docs/architecture.md](docs/architecture.md); the reasoning behind the main choices is in
the [decision records](docs/adr).

## Testing

| Layer | How | Runs on |
|---|---|---|
| Algorithms and use cases | Plain unit tests on fakes from `core:testing` | JVM + iOS simulator |
| ViewModels | `runViewModelTest`, Turbine for effects | JVM + iOS simulator |
| Repositories | In-memory Room on the bundled SQLite driver | iOS simulator |
| Migrations | A first-release database upgraded to the current schema | iOS simulator |
| Compose UI | `runComposeUiTest` on stateless screens | iOS simulator |
| Architecture | Konsist rules: layering, naming, no Compose in the domain | JVM |
| DI graph | Koin `verify()` | JVM |

272 tests run on the JVM and 279 on the iOS simulator. Kover reports 38% line coverage of non-UI code (composables are measured by
the UI tests, which a JVM agent cannot see).

```bash
./gradlew detekt testAndroidHostTest iosSimulatorArm64Test koverHtmlReport
```

## Tech stack

| | |
|---|---|
| Language and UI | Kotlin 2.4, Compose Multiplatform 1.12, Material 3 |
| Navigation | Navigation 3 with type-safe keys |
| Persistence | Room 3 (KMP) with migrations; settings on SharedPreferences / NSUserDefaults |
| Async | Coroutines and Flow |
| DI | Koin 4 |
| Networking | Ktor 3 for page and transcript import |
| Backend (prod build) | Firebase Auth, Firebase AI Logic (Gemini), Analytics, Crashlytics, App Check |
| Platform | ML Kit and Vision OCR, platform TTS, WorkManager and UserNotifications, Glance and WidgetKit |
| Quality | detekt with ktlint rules, Kover, Konsist, Turbine, GitHub Actions |

## Further reading

- [Learning logic](docs/learning_logic.md) - the scheduler and the mastery rules
- [Statistics](docs/learning_statistics.md) - streaks, retention and forecasts from the review log
- [Notifications](docs/notifications.md) - from the shared planner to native delivery
- [Widgets](docs/widgets.md) - one snapshot feeding Glance and WidgetKit
- [Manual testing](docs/manual_testing.md) - the QA playbook

## License

[Apache License 2.0](LICENSE). The Nomi name and icon are not covered by the license; see [NOTICE](NOTICE).
