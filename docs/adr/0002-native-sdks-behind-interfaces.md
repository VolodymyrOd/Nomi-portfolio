# 0002. Use native SDKs from Swift behind Kotlin interfaces

**Status:** accepted

## Context

Auth, the model, analytics and store reviews come from vendor SDKs (Firebase, Google Sign-In,
Sign in with Apple, StoreKit, Play). Kotlin wrappers for the Firebase iOS SDK exist but trail the
official SDK, and sign-in flows need a view controller to present from.

## Decision

Each capability is a small Kotlin interface in a core module: `AuthProvider`, `DeckGenerator`,
`AnalyticsService`, `AppReviewLauncher`. Android implements it in Kotlin; iOS implements the exported
Objective-C protocol in Swift with the official SDKs. The platform entry point injects the
implementation into Koin. The interfaces use callbacks rather than `suspend` so Swift can implement
them without coroutine interop; Kotlin call sites use `suspend` extensions over them.

## Consequences

- iOS uses vendor SDKs exactly as their documentation describes, with no wrapper lag.
- Each capability is implemented twice, and the Swift half is outside Kotlin's tests.
- The interfaces are the seam for fakes and for the demo build (0006).
