# Home-Screen Widgets

Both platforms show the same two numbers — **cards due today** and the **current
streak** — sourced from the same shared logic (`WidgetSnapshotProvider`), so the
widget always agrees with the app's statistics screen and with the reminder
notifications.

```
core/widget/
├── WidgetSnapshot.kt            (commonMain)  snapshot model + provider + expect WidgetUpdater
├── WidgetUpdater.android.kt     (androidMain) re-renders the Glance widget
├── NomiGlanceWidget.kt          (androidMain) Glance UI + manifest receiver
└── WidgetUpdater.ios.kt         (iosMain)     writes the snapshot to App Group defaults
```

**Refresh triggers** (shared, both platforms):
- every recorded review (`StudyViewModel.applyRating`)
- every practice answer (`PracticeViewModel.applyRating`) — practice never moves SRS progress, but it can still change the due/streak numbers the widget quotes
- switching a deck's learning mode mid-session (`StudyViewModel.setLearningMode`)
- every app open (`HomeViewModel.init`)

## Android (Glance) — works out of the box

`NomiGlanceWidget` runs in the app process and recomputes its numbers straight
from the repositories via Koin on every render. Beyond the shared triggers, the
provider's `updatePeriodMillis` (30 min, the OS minimum) keeps the due count
honest across midnight without the app being opened.

Pieces:
- receiver declaration: `androidApp/src/main/AndroidManifest.xml`
- provider metadata: `androidApp/src/main/res/xml/nomi_widget_info.xml`
- dependency: `androidx.glance:glance-appwidget` (shared androidMain)

Nothing to configure — install the app and add the widget from the launcher.

## iOS (WidgetKit) — one-time Xcode setup required

A widget extension is a separate process that cannot open the app's database, so
the hand-off is: Kotlin `WidgetUpdater.ios.kt` writes a JSON `WidgetSnapshot`
into the **App Group** defaults (`group.com.nomi.app`) on every refresh trigger,
and `iOSApp.swift` calls `WidgetCenter.reloadAllTimelines()` when the app leaves
the foreground. The extension only reads that JSON.

The Swift source is ready at `iosApp/NomiWidget/NomiWidget.swift`; the extension
**target** has to be created once in Xcode (target creation is not scriptable
from the repo):

1. Open `iosApp/iosApp.xcodeproj` → File → New → Target… → **Widget Extension**.
   Name it `NomiWidget`, uncheck *Include Configuration App Intent*, don't
   activate the scheme if asked about ad-hoc runs.
2. Delete the generated `NomiWidget/NomiWidget.swift` contents and use the file
   already in `iosApp/NomiWidget/NomiWidget.swift` (add it to the new target if
   Xcode created the target folder elsewhere).
3. Signing & Capabilities → add **App Groups** with `group.com.nomi.app` to
   **both** the `iosApp` target and the `NomiWidget` target. The group id must
   match `WidgetUpdater.APP_GROUP_ID` in `WidgetUpdater.ios.kt`.
4. Build & run the app once, study a card, then add the widget from the home
   screen.

Until the target is added, everything still compiles and runs — the snapshot is
simply written with no reader.

## Testing

- Shared numbers: `ReminderPlannerTest`, `StreakFreezeTest` (the widget quotes
  the same context values).
- Manual: study a few cards → widget updates immediately (Android) / after
  backgrounding the app (iOS); cross midnight → due count grows without opening
  the app.
