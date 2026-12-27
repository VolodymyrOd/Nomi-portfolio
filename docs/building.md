# Building Nomi

Nomi builds in two shapes. The **demo** build needs nothing beyond this repository; the **prod**
build is the one in the stores and talks to a private Firebase project.

| | demo | prod |
|---|---|---|
| Sign-in | Local guest; email accepted as-is; Google/Apple unavailable | Firebase Auth: guest, email, Google, Apple |
| Deck generation | Built-in English word list | Gemini through Firebase AI Logic |
| Analytics, Crashlytics, App Check | Off | On |
| Content import (URL, YouTube, PDF, photo OCR) | Real | Real |
| Everything else (study, statistics, reminders, widget) | Real | Real |

## Requirements

JDK 21, Android SDK (compileSdk from `gradle/libs.versions.toml`), Xcode 16+ for iOS.

## Android

```bash
./gradlew :androidApp:installDemoDebug
```

The demo flavor installs as `com.nomi.app.learning.demo`, beside a store build. The prod flavor
exists only when `androidApp/google-services.json` is present (download it from the Firebase
console, project settings, Android app `com.nomi.app.learning`); without it Gradle creates just the
demo variants.

## iOS

Open `iosApp/iosApp.xcodeproj` and run the `iosApp` scheme on a simulator. With no
`iosApp/iosApp/GoogleService-Info.plist` in the bundle the app runs as the demo build (see
`AppBackend.swift`) and needs no signing team.

For the prod build, add `GoogleService-Info.plist` from the Firebase console and copy
`iosApp/Configuration/Local.xcconfig.example` to `Local.xcconfig` with your team id and the Google
client ids. Both files are ignored by git.

## Checks

```bash
./gradlew detekt testAndroidHostTest iosSimulatorArm64Test koverHtmlReport
```

Room, migration and Compose UI tests run on the iOS simulator only (`iosSimulatorArm64Test`).
