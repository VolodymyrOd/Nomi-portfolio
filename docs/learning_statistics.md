# Learning Statistics & Data Tracking

This document describes how Nomi tracks, aggregates, and stores learning statistics: the raw data model, the pure calculation logic behind each metric (including streak freezes), how metrics are computed reactively, and how the output is shaped for the statistics UI and the home-screen widget.

**Design principle (same as the learning engine):** all aggregation is a **pure function** of raw data. `StatisticsCalculator` takes review logs, SRS states, `now`, and a `timeZone` as parameters and returns plain data classes — so every metric is deterministic and unit-testable, with no clock or database access baked in.

---

## 1. Data sources

Statistics are **derived, not stored**. There is no "statistics" table — every number is recomputed from raw sources persisted via **Room** (`core/database`: `NomiDatabase`, `Entities.kt`, `DeckDao` and `StudyProgressDao`):

| Source | Table | Role |
|--------|-------|------|
| **Review logs** | `ReviewLogEntity` | Append-only history of every answered card — both real study answers and extra-practice answers. The raw dataset for activity, retention, and streaks. |
| **SRS state** | `CardSrsStateEntity` | Current per-card scheduling state, including per-step mastery flags. Drives status counts, stage-based mastery, and the due forecast. |
| **Streak-freeze settings** | key-value (`AppSettings`) | Banked freezes and which days they've bridged; see §4. |

### `ReviewLogEntity` — the event log

```kotlin
@Entity(indices = [Index("reviewedAt"), Index("deckId")])
data class ReviewLogEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val deckId: String,
    val rating: String,              // Again / Good / Easy
    val reviewedAt: Long,            // epoch millis
    val intervalBeforeDays: Double,  // interval the card carried when shown (0.0 = first exposure)
    val intervalAfterDays: Double,   // interval assigned by this answer
    val easeFactorAfter: Double
)
```

Two deliberate design choices make analytics robust:

- **Append-only, no foreign key.** Logs have no FK to cards, so **statistics survive card and deck deletion**. History is never rewritten.
- **Interval snapshots.** `intervalBeforeDays` lets analytics distinguish *learning-step* answers (interval `< 1` day), *practice* answers (see below), and *real memory tests* — **without replaying the scheduler**.

### The practice sentinel

Extra-practice answers (`PracticeViewModel`, never SRS-affecting) are still logged — they count toward streak and daily activity — but with `intervalBeforeDays = intervalAfterDays = -1.0` (`SrsRepository.recordPracticeAnswer`, `PRACTICE_INTERVAL_SENTINEL`):

- `retentionPercent`'s filter is `intervalBeforeDays >= 1.0`, so `-1.0` is **excluded** — practice performance never pollutes retention.
- `dailyActivity`'s "new cards studied" filter is `intervalBeforeDays == 0.0`, so `-1.0` is **excluded** there too — practice never counts as a first exposure.
- Nothing needs to special-case the sentinel for streak or reviews-today — those only check `reviewedAt`, which a practice log has like any other.

> **Key–value storage** (`AppSettings` → SharedPreferences / NSUserDefaults) holds **preferences that shape** statistics — e.g. `dailyTarget` (default 40), the learner's per-deck `learningMode`, and the streak-freeze bookkeeping below — but never the metrics themselves. Metrics always come from Room.

---

## 2. The calculation layer (`StatisticsCalculator`)

A pure `object` in `feature/statistics/domain`. Time zone and `now` are always passed in, so day boundaries are computed in the **device's local time** and results are fully deterministic. It produces two aggregates:

- **`DeckStatistics`** — one deck's breakdown, mode-aware.
- **`OverallStatistics`** — the cross-deck overview, freeze-aware.

---

## 3. Metrics & how they're calculated

### 3.1 Per-deck status counts & stage-based mastery — `deckStatistics(...)`

```kotlin
fun deckStatistics(deckId, cards, states, logs, dueCutoff, mode: LearningMode): DeckStatistics
```

Walks the deck's cards, classifying each by its SRS state, **and** sums each card's completed steps via `StageQueueBuilder.completedSteps(state, mode)` — the same step-counting logic the study screen uses:

| Field | Rule |
|-------|------|
| `newCount` | No SRS state row (`state == null`). |
| `learnedCount` | `state.status == Learned`. |
| `learningCount` | Everything else with a state. |
| `dueCount` | Cards with `state.dueAt <= dueCutoff` (already-studied only; new cards excluded). |
| `masteryPercent` | **Stage-based**, not card-count-based: `doneSteps * 100 / (totalCards * mode.stepsPerWord)`. A Simple-mode deck's percent moves in halves per word (2 steps); a Hard-mode deck's in thirds (3 steps). |
| `retentionPercent` | See §3.2. |

The caller passes the **deck's own `learningMode`**, not the app-wide default (`StatisticsRepository.observeDeckStatistics` reads `deck.learningMode`), so a deck's percent always matches exactly how *that* deck is being studied — even if the app-wide default has since changed, or a mixed "study all" session is running decks under different modes.

`Room`'s `DeckDao.observeDecksWithStats()` query additionally returns per-deck step sums (`wordFrontPassedCount`, `translationFrontPassedCount`, `typingPassedCount` — see `DeckWithStats`) for screens that need the deck-list progress bar without pulling every card into memory.

### 3.2 Retention — `retentionPercent(logs)`

The share of **real** reviews answered correctly:

```kotlin
private const val RETENTION_MIN_INTERVAL_DAYS = 1.0

fun retentionPercent(logs): Int? {
    val real = logs.filter { it.intervalBeforeDays >= RETENTION_MIN_INTERVAL_DAYS }
    if (real.isEmpty()) return null
    return real.count { it.rating != Again } * 100 / real.size
}
```

- **Only "real" reviews count.** Answers whose prior interval was `< 1 day` are learning-step answers within a session, not tests of long-term memory — and the practice sentinel (`-1.0`) falls into the same excluded bucket. This is why `intervalBeforeDays` is snapshotted in the log.
- **`null` until data exists.** With no real reviews yet, retention is `null` and the UI hides it rather than showing a misleading `0%`.
- **Correct = not `Again`.** Good and Easy both count as recall.

### 3.3 Daily activity — `dailyActivity(logs, days, now, timeZone)`

Per-day counts for the last `days` days (default 30), **oldest first, zero-filled** so inactive days render as gaps:

```kotlin
DailyActivity(
    dayStartMillis = date.atStartOfDayIn(timeZone).toEpochMilliseconds(),
    reviewCount    = dayLogs.size,                       // includes practice answers
    newCardsStudied = dayLogs.filter { it.intervalBeforeDays == 0.0 }
                             .distinctBy { it.cardId }.size  // first-ever exposures; excludes practice
)
```

Logs are grouped by **local date**; `newCardsStudied` counts distinct cards seen for the very first time.

### 3.4 Streak — `streakDays(logs, now, timeZone, frozenDays)`

Consecutive days with **at least one review or freeze-covered gap**, counting back from today:

```kotlin
fun streakDays(logs, now, timeZone, frozenDays: Set<LocalDate> = emptySet()): Int {
    val activeDays = logs.mapTo(mutableSetOf()) { localDate(it.reviewedAt, timeZone) }
    if (activeDays.isEmpty()) return 0
    val coveredDays = activeDays + frozenDays
    var day = localDate(now, timeZone)
    if (day !in coveredDays) day = day.minus(1, DAY)   // today-not-done-yet ≠ broken streak
    var streak = 0
    while (day in coveredDays) { streak++; day = day.minus(1, DAY) }
    return streak
}
```

- A day with no reviews **yet today** does **not** break the streak — it only breaks once that day is over.
- `frozenDays` (days a banked streak freeze covered — §4) count as covered **for the walk**, but a learner with zero actual review history still gets a streak of `0` even if freezes exist (`activeDays.isEmpty()` short-circuits), so freezes alone can never manufacture a streak from nothing.

### 3.5 Reviews today & due today — `overallStatistics(...)`

- `reviewsToday` — logs with `reviewedAt >= startOfToday` (local), **including practice answers**. Matches the reminder/widget "reviews today" number exactly (same day-boundary formula, same source).
- `dueTodayCount` — SRS states with `dueAt < startOfTomorrow` (**includes overdue**).

### 3.6 Due forecast — `dueForecast(states, days, now, timeZone)`

Upcoming review load per day for the next `days` days (default 7), one bucket per day:

- **Day 0 (today)** folds in everything overdue: `dueAt < endOfToday`.
- **Later days** count `dueAt in [dayStart, dayEnd)`.

---

## 4. Streak freezes (`StreakFreezePolicy` + `StreakFreezeManager`)

A streak freeze silently covers **one missed day** so a single off day doesn't zero the streak — the same churn-mitigation idea Duolingo-style apps use. The rules are pure (`StreakFreezePolicy`, no clock/I/O); persistence is a separate class (`StreakFreezeManager`, in `feature/statistics/data`) that syncs them into `SettingsRepository` on every statistics recomputation.

### 4.1 The pure rules

```kotlin
object StreakFreezePolicy {
    const val MAX_FREEZES = 2            // cap on banked, unused freezes
    const val EARN_EVERY_STREAK_DAYS = 7 // one more freeze every 7-day streak (if below cap)
    const val INITIAL_FREEZES = 2        // a brand-new profile starts with 2

    fun bridgeGap(activeDays, frozenDays, freezesAvailable, today): BridgeResult
    fun earnsFreeze(streakDays, lastEarnedStreak, freezesAvailable): Boolean
}
```

**`bridgeGap`** walks back from **yesterday** (today is never covered — the day isn't over) over days that are neither active nor already frozen:

- If that run of missed days is **non-empty**, **ends at a day that was already active/frozen** (so there's a real streak worth saving on the other side of the gap), and **fits within the freezes available**, those days are consumed as newly frozen.
- Otherwise **nothing changes** — freezes are deliberately kept rather than burned on a gap with nothing behind it to save, or a gap too wide to fully bridge.

**`earnsFreeze`** pays out a new freeze once `streakDays` is a positive multiple of 7, only if that exact streak length hasn't already paid out (`lastEarnedStreak`), and only while `freezesAvailable < MAX_FREEZES`.

### 4.2 Persistence (`StreakFreezeManager.sync`)

```kotlin
class StreakFreezeManager(private val settings: SettingsRepository) {
    fun sync(logs: List<ReviewLog>, now: Long, timeZone: TimeZone): FreezeState
}
```

Called on **every** `observeOverallStatistics` emission (idempotent — a bridged day is recorded as frozen, so re-running with the same input changes nothing):

1. Load previously-frozen days from `settings.streakFrozenEpochDays`, **pruning** any older than 400 days (safely past the 365-day streak-history window `StudyViewModel`/`ReminderContextProvider` use — keeps the stored set from growing forever).
2. Run `bridgeGap` with the current `activeDays`, those frozen days, and `settings.streakFreezesAvailable`.
3. Persist the (possibly grown) frozen-day set and the freezes-left count.
4. Recompute the streak with the now-current frozen days, and if `earnsFreeze` fires, increment `streakFreezesAvailable` and record `streakFreezeLastEarned`.

### 4.3 Settings backing it

| Setting | Default | Meaning |
|---------|---------|---------|
| `streakFreezesAvailable` | `2` | Unused, banked freezes. |
| `streakFrozenEpochDays` | `""` (empty) | Days a freeze has already covered, as epoch-day numbers. |
| `streakFreezeLastEarned` | `0` | Streak length a freeze last paid out at, so one crossing can't pay twice. |

### 4.4 Where it surfaces

- **Statistics screen** — `OverallStatistics.streakFreezesLeft`, shown ("❄️ N") only on a day with no reviews yet (once you've studied today, the freeze count is moot for today).
- **Reminders** — `ReminderContextProvider` runs the same `sync` before computing the streak it quotes, so a "your streak is at risk" notification and the in-app streak number **never disagree**.
- **Widget** — same context provider, same numbers (see below).

---

## 5. Output shapes (for the UI)

```kotlin
data class OverallStatistics(
    val reviewsToday: Int,
    val dueTodayCount: Int,             // includes overdue
    val streakDays: Int,                // freeze-aware
    val retentionPercent: Int?,         // null until real reviews exist
    val dailyActivity: List<DailyActivity>,   // oldest first, zero-filled
    val dueForecast: List<DueForecastDay>,    // one per upcoming day
    val streakFreezesLeft: Int = 0
)

data class DeckStatistics(
    val deckId: String,
    val totalCards: Int,
    val newCount: Int, val learningCount: Int, val learnedCount: Int,
    val dueCount: Int,
    val masteryPercent: Int,       // stage-based, mode-aware, 0–100
    val retentionPercent: Int?     // null until any exist
)

data class DailyActivity(val dayStartMillis: Long, val reviewCount: Int, val newCardsStudied: Int)
data class DueForecastDay(val dayStartMillis: Long, val dueCount: Int)
```

---

## 6. Reactive delivery (`StatisticsRepository`)

The repository turns the raw Room flows into ready-to-render statistics and **re-runs the calculator on every change**, so a `StatisticsScreen` just collects one flow. It holds **no state of its own** beyond the injected `StreakFreezeManager`.

```kotlin
class StatisticsRepository(
    private val deckRepository: DeckRepository,
    private val srsRepository: SrsRepository,
    private val streakFreezeManager: StreakFreezeManager,
    ...
) {
    fun observeOverallStatistics(activityDays: Int = 30): Flow<OverallStatistics> =
        combine(srsRepository.observeReviewLogsSince(since), srsRepository.observeAllSrsStates()) { logs, states ->
            val freeze = streakFreezeManager.sync(logs, now, zone)   // bridge/earn before computing streak
            StatisticsCalculator.overallStatistics(
                logs, states, now, zone, activityDays,
                frozenDays = freeze.frozenDays,
                streakFreezesLeft = freeze.freezesLeft
            )
        }.flowOn(Dispatchers.Default)

    fun observeDeckStatistics(deckId: String): Flow<DeckStatistics> =
        combine(deckRepository.observeDeck(deckId), /* cards, states, logs */) { deck, cards, states, logs ->
            StatisticsCalculator.deckStatistics(
                deckId, cards, states, logs, dueCutoff = endOfToday(),
                mode = deck?.learningMode ?: LearningMode.Simple   // the deck's own mode
            )
        }.flowOn(Dispatchers.Default)
}
```

- **`combine` + recompute:** any new review log, SRS-state change, or deck-mode switch re-emits fresh statistics automatically.
- **`flowOn(Dispatchers.Default)` — a deliberate performance fix.** `combine`'s transform runs in the collector's context, which for a ViewModel is `Main`. Aggregating a year of review logs there **froze navigation transitions on Android** (Home, Study, and Statistics all spin these flows up as their screen enters). Pushing the CPU-bound aggregation onto a background dispatcher keeps transitions smooth.
- **Per-deck** stats now also observe the deck itself (not just its cards/states/logs), since the deck's `learningMode` is now an input to the calculation.

---

## 7. Beyond the statistics screen: reminders & the widget

`reviewsToday`, `dueCount`, and the freeze-aware `streakDays` are needed in three places — the statistics screen, a study-reminder notification's text, and the home-screen widget — and all three must **agree**. Rather than duplicate the query logic, all three go through one shared gatherer:

```kotlin
class ReminderContextProvider(srsRepository: SrsRepository, streakFreezeManager: StreakFreezeManager) {
    suspend fun context(now: Long, timeZone: TimeZone): ReminderContext  // { reviewsToday, dueCount, streakDays }
}
```

- **Notifications** (`ReminderMessages`) pick which story to tell (streak-at-risk / due-cards / generic) from this context — see [notifications.md](notifications.md).
- **Widget** (`WidgetSnapshotProvider`) wraps the same context plus `dailyTarget` into a `WidgetSnapshot` — see [widgets.md](widgets.md).

Because all three read through `ReminderContextProvider` (which itself runs `StreakFreezeManager.sync` before computing the streak), a learner never sees the app, a notification, and the widget disagree about how many cards are due or whether today's streak is intact.

## 8. Data-flow summary

```
Study or practice answer
   │
   ├─► SrsRepository.recordReview() / .recordPracticeAnswer()
   │      ──►  CardSrsStateEntity (study only) + ReviewLogEntity  (Room, one @Transaction)
   │
   ▼  reactive flows
StatisticsRepository.combine(...)
   │  ├─► StreakFreezeManager.sync()   (bridge gaps / earn freezes, persisted to settings)
   │  └─► StatisticsCalculator (pure)
   │        flowOn(Dispatchers.Default)
   ▼
DeckStatistics / OverallStatistics  ──►  StatisticsScreen
                                     ╲
                                      ╲─► ReminderContextProvider ──► ReminderMessages / WidgetSnapshotProvider
```

Because every metric is a pure function of the append-only log plus current SRS state (plus the small, equally pure freeze ledger), statistics are always **reproducible**, **survive deletions**, **agree across every surface that quotes them**, and are **covered by unit tests** in `shared/src/commonTest` (`StatisticsCalculatorTest`, `StreakFreezeTest`).
