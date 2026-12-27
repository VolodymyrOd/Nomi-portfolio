# 0006. A demo build instead of committed backend config

**Status:** accepted

## Context

The store build needs a Firebase project. Committing its config files would publish project
identifiers and still not give a reviewer a working backend; leaving them out would make the
repository unbuildable.

## Decision

A `demo` build that needs nothing private. On Android it is a product flavor; on iOS the app
selects it when `GoogleService-Info.plist` is not in the bundle. It binds `DemoAuthProvider`,
`DemoDeckGenerator` and `NoOpAnalyticsService` in place of the Firebase implementations. Private
files are git-ignored and documented in [building.md](../building.md).

## Consequences

- `git clone` and one Gradle command give a running app, and CI builds the same thing.
- The demo generator answers from a fixed word list, so card content in the demo is not tailored
  to the topic.
- The Firebase SDKs are still linked into the demo build, only never initialized.
