# Notification Architecture & Workflow

This document describes how notifications work in **Nomi**. The design follows the same principle as the rest of the app: **the scheduling *policy* is pure Kotlin in the shared module**, and only the *delivery mechanism* is platform-specific (`expect`/`actual`).

> **Scope note — local vs. remote.** Nomi today ships **local study reminders only**. There is no Firebase Cloud Messaging (FCM) or APNs integration in the codebase. The bulk of this document describes the local reminder architecture that actually exists; [§6](#6-remote-push-fcm--apns--not-yet-implemented) outlines how remote push *would* slot into the same shared/native seam if it is added later.

---

## 1. Design overview

```
                     shared / commonMain
        ┌───────────────────────────────────────────────┐
        │  ReminderPlanner (pure)                        │
        │   • AUTO_SLOTS: 10:00 silent, 19:00, 21:00     │
        │   • activeSlots(), nextOccurrenceMillis()      │
        │   • occurrencesForWindow(), shouldNotify()     │
        │   • quiet hours 00:00–07:00, messageKind()     │
        │                                                │
        │  expect class ReminderScheduler                │
        │   • refresh()   • cancelAll()                  │
        │                                                │
        │  expect NotificationPermissionRequester        │
        │  NotificationPermissionGate (Compose)          │
        └───────────────┬───────────────┬───────────────┘
                        │               │
         actual (androidMain)     actual (iosMain)
        ┌───────────────────────┐ ┌──────────────────────────────┐
        │ WorkManager unique     │ │ UNUserNotificationCenter     │
        │ one-time work per slot │ │ rolling 14-day window of      │
        │ ReminderWorker         │ │ UNCalendarNotificationTrigger │
        │ RescheduleReceiver     │ │ one-shot requests             │
        │ 2 NotificationChannels │ │                               │
        └───────────────────────┘ └──────────────────────────────┘
```

**Key idea:** every decision that can be made without a clock or OS API — *which* reminders exist, at *what* times, and *whether* one should be shown — lives in `ReminderPlanner`, a pure `object` with no I/O. Both platform schedulers call into it, so Android and iOS share one deterministic, unit-testable source of truth. This mirrors `StatisticsCalculator`: time zone and "now" are always passed in.

---

## 2. The shared policy layer (`core/notifications`)

### 2.1 `ReminderPlanner` (pure rules)

| Concept | Definition |
|---------|-----------|
| **`ReminderSlot`** | A daily reminder: stable `id`, `hour`, `minute`, `withSound`. Platforms key their work names / request identifiers off `id`. |
| **`AUTO_SLOTS`** | The fixed "Automatic reminders" schedule: `10:00` (silent), `19:00` (sound), `21:00` (sound). |
| **Custom slot** | When automatic reminders are off, a single slot (`CUSTOM_SLOT_ID = 4`) at the user's chosen minute-of-day (default 17:00), with sound. |
| **`activeSlots(...)`** | Resolves the current settings (`remindersEnabled`, `autoRemindersEnabled`, `reminderTimeMinutes`) into the list of slots that should be armed. Master switch off → empty list. |
| **`shouldNotify(reviewsToday, dailyTarget)`** | A reminder is only worth showing while the user is **below** the daily target. |
| **`nextOccurrenceMillis(...)`** | Next epoch-millis a slot fires: today if still ahead of now, else tomorrow. Used by Android. |
| **`occurrencesForWindow(...)`** | Expands slots into concrete calendar occurrences over the next `IOS_WINDOW_DAYS` (14). Drops today's already-past slots and, when `skipToday` is set, all of today's. Used by iOS. |

`startOfDayMillis(...)` uses the **same day-boundary formula as the statistics screen**, so "reviews today" in a reminder matches the Home progress ring exactly.

### 2.1a Quiet hours

Nothing is meant to be delivered from **00:00 up to 07:00** (`QUIET_START_HOUR`/`QUIET_END_HOUR`, end exclusive) — a reminder shouldn't wake anyone up.

```kotlin
fun isQuietHour(hour: Int): Boolean = hour in QUIET_START_HOUR until QUIET_END_HOUR
fun isQuietTime(nowMillis: Long, timeZone: TimeZone): Boolean   // reads the clock in `timeZone`
private fun ReminderSlot.outsideQuietHours(): ReminderSlot      // shifts an in-window slot to 07:00
```

- **At plan time**, `activeSlots(...)` runs every slot (auto or custom) through `outsideQuietHours()`: a slot that would otherwise land inside the window is **moved to 07:00**, not dropped — the user still asked to be reminded, just not while asleep. A custom reminder set for 02:30 fires at 07:00 instead; one set for 23:30 is untouched.
- **At delivery time (Android only)**, `ReminderWorker` additionally checks `isQuietTime(now, timeZone)` before notifying and bails if true. Slots are already planned outside the window, but **Doze can defer WorkManager's execution by hours** — a nudge planned for 19:00 that Doze pushes to 03:00 is dropped rather than delivered stale into the quiet window. iOS doesn't need this second guard: `UNCalendarNotificationTrigger` fires at an exact wall-clock time, so an already-quiet-hours-adjusted occurrence never drifts into the window at delivery.

---

### 2.2 `ReminderScheduler` (`expect` / `actual`)

```kotlin
expect class ReminderScheduler {
    suspend fun refresh()   // cancel + re-arm everything from current settings & today's reviews
    suspend fun cancelAll() // remove every scheduled reminder
}
```

`refresh()` is **idempotent and safe to call often**. Every trigger funnels through it: app start/foreground, settings changes, and "daily target reached". Callers never schedule individual reminders — they just call `refresh()` and let the planner decide.

### 2.3 Permission (`expect` / `actual`)

- `NotificationPermissionRequester` — an `expect @Composable` that remembers a launcher for the platform permission flow and reports whether the app may post notifications.
- `NotificationPermissionGate` — a one-shot Compose gate mounted on **Home**. Because automatic reminders default to **ON**, the first Home visit after onboarding must ask for permission and arm the schedule. After a 600 ms delay (to let the navigation transition settle), it requests permission once, records `notificationPromptShown`, and on grant calls `scheduler.refresh()`. Afterwards, Settings owns the permission flow.

### 2.4 Settings that drive reminders (`SettingsRepository`)

| Setting | Default | Meaning |
|---------|---------|---------|
| `remindersEnabled` | `true` | Master switch. Off ⇒ nothing is ever scheduled. |
| `autoRemindersEnabled` | `true` | On ⇒ fixed `AUTO_SLOTS`; off ⇒ single custom reminder. |
| `reminderTimeMinutes` | `17*60` (17:00) | Custom reminder time (used only when auto is off). |
| `dailyTarget` | `40` | Reviews needed for the day; reminders stop once met. |
| `notificationPromptShown` | `false` | Whether the one-shot Home permission prompt already ran. |

---

### 2.x Smart messages (`ReminderMessages.kt`)

A reminder tells the most motivating true story available, picked by the pure
`ReminderPlanner.messageKind(reviewsToday, dueCount, streakDays)`:

| Priority | Kind | When | Example |
|---|---|---|---|
| 1 | `StreakAtRisk` | streak > 0 and nothing studied today | "🔥 Your 12-day streak is at risk" + due count |
| 2 | `DueCards` | cards due today | "12 cards are due for review — about 5 minutes" |
| 3 | `Generic` | otherwise | the original nudge |

The numbers come from `ReminderContextProvider` (today's reviews, cards due
before tomorrow, and the freeze-aware streak — the same values the statistics
screen shows). `ReminderMessages.resolve(...)` turns a kind into localized
title/body.

- **Android** resolves the message **at fire time** in `ReminderWorker` — always fresh.
- **iOS** bakes messages **at schedule time**: today's occurrences use the full
  live context; future days can't know whether the streak will still be intact,
  so they only tell the due-count story (computed per-day from current SRS
  states) or the generic one. Every `refresh()` re-bakes the window.

## 3. Android delivery (`androidMain`)

Android uses **WorkManager**: one **unique one-time work request per active slot**, delayed until the slot's next occurrence. WorkManager persists its queue in its own database, so scheduled reminders **survive reboots and app updates** with no extra code.

### 3.1 `ReminderScheduler.android.kt`
- `refresh()` ensures the notification channels exist, cancels work for slots that are **no longer active**, then for each active slot enqueues **one `OneTimeWorkRequest`** with `initialDelay = nextOccurrenceMillis - now`.
- Each slot uses a stable **unique work name** (`reminder_slot_{id}`) with `ExistingWorkPolicy.REPLACE`, so re-calling `refresh()` re-arms in place — no duplicates, each slot independently cancellable.
- **Timing precision:** WorkManager does not guarantee to-the-minute delivery — the OS batches work, and Doze can defer it to the next maintenance window. That trade (vs. exact alarms) buys reboot persistence and removes the `SCHEDULE_EXACT_ALARM` permission entirely; a study nudge does not need minute precision.

### 3.2 `ReminderWorker` — the self-chaining run
Work requests are one-shot; the worker re-arms the schedule so slots roll day to day. A `CoroutineWorker`, on run:
1. Look up the slot (from `inputData`) in the **currently active** slots (ignore stale work left over from a settings change).
2. **`maybeNotify`**, in order:
   a. Bail if `ReminderPlanner.isQuietTime(now, timeZone)` — the Doze-deferral guard from §2.1a.
   b. Compute the live `ReminderContext` (`reviewsToday`, `dueCount`, freeze-aware `streakDays`) and bail if `shouldNotify` is false (target met).
   c. Bail if the OS reports notifications disabled.
3. Restore the in-app language (a cold worker process still has the system locale), then resolve the notification title/body via `ReminderMessages.resolve(context)` — see §2.x.
4. Post the notification on the **sound** or **silent** channel per `slot.withSound`.
5. Call `ReminderScheduler.refresh()` — re-arming the fired slot for tomorrow. (This `REPLACE`s the worker's own unique work; the notification is already posted, so the self-cancellation is harmless.)

> The **daily-target check therefore lives in the worker, at run time** — Android *can* run code at delivery, so it makes the freshest possible decision.

### 3.3 `ReminderRescheduleReceiver`
Re-arms the work after events that shift its **wall-clock target**: **timezone/clock changes** (delays are re-computed from the new "now") and **app updates** (slot definitions may change between versions). **Reboots need no handling** — WorkManager restores its persisted queue itself. Its intent filter lives in the `androidApp` manifest; it simply calls `scheduler.refresh()`.

### 3.4 `NotificationChannels`
Two channels because **sound is a channel property since API 26** and channel settings are immutable after creation:
- `reminders` — default importance, with sound (19:00 / 21:00).
- `reminders_silent` — default importance, sound/vibration off (10:00). Banner still shows, quietly.

`ensureCreated()` is idempotent (creating an existing channel id is a no-op).

### 3.5 Foreground vs. background
There is no persistent foreground service. Reminders are OS-scheduled WorkManager jobs, so they run whether the app is foregrounded, backgrounded, or killed. When the app *is* foregrounded, `refresh()` runs on start/foreground to keep the schedule current with settings and today's progress.

---

## 4. iOS delivery (`iosMain`)

iOS uses **`UNUserNotificationCenter`** with **pre-scheduled one-shot calendar notifications**, because **iOS runs no app code at delivery time** — the target check cannot happen then.

### 4.1 `ReminderScheduler.ios.kt`
- `refresh()`:
  1. If not authorized (or provisional), `cancelAll()` and return — requests added while unauthorized never display.
  2. Compute `skipToday = !shouldNotify(reviewsToday, dailyTarget)`.
  3. Resolve the localized title/body once (a later language switch triggers a `refresh` that re-bakes them).
  4. `cancelAll()`, then schedule the full window from `ReminderPlanner.occurrencesForWindow(...)`.
- **Rolling window:** `IOS_WINDOW_DAYS = 14`. With 3 auto slots that's up to `3 × 14 = 42` pending requests — safely under the iOS cap of **64 pending requests per app**.
- Each occurrence becomes a `UNNotificationRequest` with a `UNCalendarNotificationTrigger` (`repeats = false`), sound set per `slot.withSound`, and a stable identifier `com.nomi.app.reminder.s{slotId}.{date}`.
- `cancelAll()` removes **only this feature's** pending requests (filtered by the identifier prefix) so unrelated notifications are never clobbered.

### 4.2 When the target check happens
Because delivery runs no code, the "stop reminding once the target is met" behavior is applied by **rebuilding the window on every `refresh()`** — i.e. on app foreground, settings change, and target-reached. If the app is never opened, zero words were learned, so the pre-scheduled reminders are correct by definition.

### 4.3 Foreground behavior
Foregrounding the app is the primary moment iOS reconciles the schedule with reality (progress + settings). This is the counterpart to Android's fire-time check.

---

## 5. End-to-end flows

**Automatic reminder, user behind target (Android):**
```
App start / Home → refresh() → enqueue 10:00, 19:00, 21:00 work
19:00 work runs → ReminderWorker
  → reviewsToday (12) < dailyTarget (40) → shouldNotify = true
  → post "Time to study" on the sound channel
  → refresh() re-enqueues 19:00 for tomorrow
```

**Target reached (iOS):**
```
User studies 40 cards → ViewModel/app calls refresh()
  → reviewsToday (40) ≥ dailyTarget (40) → skipToday = true
  → occurrencesForWindow drops today's remaining slots
  → tomorrow's 10:00 / 19:00 / 21:00 remain scheduled
```

**Permission bootstrap (both):**
```
Onboarding done → first Home visit → NotificationPermissionGate
  → delay 600ms → request permission (once)
  → granted → refresh() arms the schedule
```

---

## 6. Remote push (FCM / APNs) — *not yet implemented*

Nomi has **no remote-push code today** (no `FirebaseMessaging`, no APNs handling). If server-driven notifications are added later, they should reuse the existing shared/native seam rather than bypass it:

- **Native token + delivery layer.** Add an `actual` for receiving push tokens and payloads — **FCM** (`FirebaseMessagingService`) on Android, **APNs** (`UNUserNotificationCenterDelegate` + `didRegisterForRemoteNotifications`) on iOS, with the Firebase project bridging both. Register the token with the backend after auth.
- **Shared handling.** Expose an `expect`/`actual` entry point that hands a decoded payload to a **shared** handler, so routing/deep-linking decisions live in `commonMain` (the same way `ReminderScheduler` keeps policy shared).
- **Foreground vs. background.** Background/killed remote messages are rendered by the OS from the notification payload; foreground messages should be surfaced through the shared handler (Android intercepts in the service; iOS via the delegate's `willPresent`).
- **Permissions.** Reuse `NotificationPermissionRequester` / `NotificationPermissionGate` — the permission model is identical to local reminders (`POST_NOTIFICATIONS` on Android 13+, `UNUserNotificationCenter` authorization on iOS).
- **Channels/categories.** Add distinct Android channels and iOS categories so remote pushes don't collide with the local `reminders` / `reminders_silent` channels.

Until that work exists, treat any reference to FCM/APNs as **planned, not present**.

---

## 7. Testing notifications

See [manual_testing.md §5](manual_testing.md#5-notifications-study-reminders--️). Pure planner rules (`activeSlots`, `shouldNotify`, `nextOccurrenceMillis`, `occurrencesForWindow`) are unit-testable with no device, since `ReminderPlanner` takes `now` and `timeZone` as parameters.
