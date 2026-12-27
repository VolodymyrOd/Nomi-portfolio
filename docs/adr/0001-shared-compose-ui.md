# 0001. Share the UI with Compose Multiplatform, not only the logic

**Status:** accepted

## Context

Nomi is built and maintained by one developer for two platforms. Most of its value is in
interaction - swiping cards, reveal states, stage dialogs, charts - which would otherwise be
written twice and drift apart.

## Decision

Screens are written once in Compose Multiplatform in `commonMain`. Native code is limited to what
the platform owns: the entry point, widgets (Glance, WidgetKit), notification delivery, and SDKs
that are best used natively (see 0002).

## Consequences

- One implementation of every screen, previewed and UI-tested once.
- iOS look and feel is Nomi's own design rather than UIKit's; system-specific behaviour (keyboard,
  safe areas, back gesture) needs explicit care and testing on both platforms.
- Some Compose APIs reach iOS later than Android; navigation transitions, for example, use explicit
  slide-and-fade specs because the platform default stalled on iOS.
