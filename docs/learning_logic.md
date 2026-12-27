# Learning Logic & Core Algorithms

This document explains Nomi's core learning engine: how a study session is structured, how a word moves through its learning steps, the spaced-repetition algorithm that schedules reviews, and how all of this is managed in the shared (`commonMain`) module.

**Design principle:** the entire learning policy is **pure Kotlin with no clock and no I/O**. Given a previous state and a rating, it deterministically returns the next state. This makes the whole spaced-repetition system unit-testable in isolation (`shared/src/commonTest`), and identical on Android and iOS.

---

## 1. The pieces (`feature/study`)

```
feature/study/
├── domain/                     ← pure, testable policy (no I/O)
│   ├── SrsScheduler.kt         SM-2 interval/ease math + per-step mastery
│   ├── CardSrsState.kt         per-card SRS tracking state
│   ├── StudyStage.kt           Cards / Typing — the stages a word goes through
│   ├── StageQueueBuilder.kt    builds stage queues; single source of truth for "learned"
│   ├── StudyItem.kt            one queue entry: a card shown with one specific front
│   ├── StudySession.kt         in-memory queue position + rating outcome
│   ├── CardFront.kt            ResolvedCardFront (Word / Translation)
│   ├── QuizEngine.kt           pure logic behind the quiz & typing recall formats
│   ├── PracticeMode.kt         Quiz / Cards / Typing — the extra-practice formats
│   ├── ExampleSentence.kt      cloze-masking for sentence-mining example sentences
│   └── ReviewLog.kt            append-only record of each answer
├── data/
│   └── SrsRepository.kt        persistence (Room) + review logging
└── ui/
    ├── StudyViewModel.kt       drives the main learning flow (stages)
    ├── StudyScreen.kt          top bar, learning-path card, stage content
    ├── tabs/                   SwipeableFlashCardStack, QuizCardView, TypingCardView
    ├── components/             LearningPathCard, StudyStageDialog, PracticeDialog, …
    └── practice/                PracticeViewModel / PracticeScreen — the extra-practice screen
```

The domain layer is the interesting part; `data` and `ui` just persist and present its output.

---

## 2. Learning modes: how much work a word takes

A deck's **learning mode** (`core/model/LearningMode`) decides how many steps a word must pass before it counts as learned:

```kotlin
enum class LearningMode {
    Simple,   // pass the flashcard in both directions — 2 steps per word
    Hard;     // Simple, plus a typing stage — 3 steps per word

    val stepsPerWord: Int get() = if (this == Hard) 3 else 2
    val requiresTyping: Boolean get() = this == Hard
}
```

- **Per-deck, not global.** Each `Deck` carries its own `learningMode`, **snapshotted from the app-wide default** (set in Settings) at deck-creation time. Changing the app-wide default afterward never touches existing decks.
- **Switchable live.** The learner can change a single deck's mode from the study screen's `LearningPathCard`, or from Edit Deck. Switching **recomputes only that deck's** Learned/Learning statuses and progress percent (`DeckRepository.setDeckLearningMode` → `StudyProgressDao.changeDeckLearningMode`, scoped to `deckId`) — other decks are untouched.
- **The mixed "Study all" session** (Home → Study, `deckId == null`) spans decks that may each run under a different mode, and gets the same learning path header and Simple/Hard switcher as a single-deck run. Three rules make it coherent:
  - **It starts in Hard if *any* deck it draws from runs Hard**, or if the app-wide default does — dropping to Simple would otherwise hide the typing step those decks genuinely require.
  - **The switcher is session-scoped here.** It reshapes this run's stages and percent only; no deck row and no app-wide default is written (`StudyViewModel.setLearningMode` persists only when `deckId != null`).
  - **Hard-mode decks' cards lead the queue** (`StageQueueBuilder`'s `priorityDeckIds`, front-loaded within each direction block, still behind words rated Again on the previous pass) — they carry an extra step, so they're worth reaching while the learner is freshest.

  As always, **each card's Learned status is derived from its own deck's mode** when a review is recorded — so the session grades every card exactly as its own deck would, whatever the switcher shows.

---

## 3. Card & word state

A card's **content** (word, translation, example sentence, picture) is stored separately from its **learning progress**. Progress lives in `CardSrsState`, one row per studied card. **A card with no `CardSrsState` row has never been studied and is implicitly `New`.**

```kotlin
data class CardSrsState(
    val cardId: String,
    val deckId: String,
    val status: CardStatus,             // New → Learning → Learned
    val easeFactor: Double,             // SM-2 ease; ≥ 1.3
    val intervalDays: Double,           // inter-review interval (fractional = same-day step)
    val repetitions: Int,               // consecutive successes since new/last lapse
    val lapses: Int,                    // times forgotten after graduating
    val dueAt: Long,                    // epoch millis when next due
    val lastReviewedAt: Long,
    val easyWordFront: Boolean = false,       // cards-stage: word-front direction passed?
    val easyTranslationFront: Boolean = false, // cards-stage: translation-front direction passed?
    val typingPassed: Boolean = false          // typing-stage passed? (only relevant in Hard mode)
)
```

Keeping progress separate from content means learning state can be **reset, analysed, or (in future) synced** without touching what the user authored, and review logs survive card deletion.

### Card status

A word is **`Learned`** once every step of its deck's `LearningMode` is passed (`StageQueueBuilder.isWordLearned` — the single source of truth for this, used identically by the scheduler and the statistics layer):

```kotlin
fun isWordLearned(mode, easyWordFront, easyTranslationFront, typingPassed) =
    easyWordFront && easyTranslationFront && (!mode.requiresTyping || typingPassed)
```

| Status | Meaning |
|--------|---------|
| **New** | No SRS state yet — never reviewed. |
| **Learning** | Reviewed at least once but not every required step is passed. |
| **Learned** | Both directions passed — plus, in **Hard** mode, the typing step too. |

Step flags are **monotonic**: only the matching stage can set one, and nothing ever clears them again (see §5). Switching a deck from Hard to Simple mid-way doesn't lose typing progress — it just stops requiring it.

---

## 4. Stages: how a session is structured

`StudyStage` is the learning path a word walks through:

```kotlin
enum class StudyStage { Cards, Typing }
```

- **Cards** is the swipeable-flashcard stage and always comes first. It covers **both directions** of every word (word-front and translation-front are two separate queue entries — see `StudyItem` below).
- **Typing** is the extra production step required only in **Hard** mode. It's entered once the Cards stage is exhausted, or explicitly skipped into from the stage-done dialog.

A word is never shown via a multiple-choice quiz as part of this main flow — quiz is an **extra-practice format**, not a stage (§7).

### `StudyItem` — one queue entry

```kotlin
data class StudyItem(val card: Card, val front: ResolvedCardFront) {
    val key: String get() = "${card.id}:${front.name}"  // e.g. same card, both directions
}
```

The same card appears **twice** in a Cards-stage queue — once per direction — so the **pair**, not the card id, identifies an entry.

### `StageQueueBuilder` — what's left to study

Pure, no clock, no I/O:

```kotlin
fun buildCardsQueue(cards, states, struggled = emptySet()): List<StudyItem> {
    // Word-front entries: every card not yet passed word-first.
    // Translation-front entries: every card not yet passed translation-first.
    // All word-front entries come before all translation-front entries, so the
    // learner finishes one direction, then the other.
    // Within each block, entries whose key is in `struggled` (rated Again on the
    // previous pass) come first; the rest are shuffled.
}

fun buildTypingQueue(cards, states): List<StudyItem> =
    // words not yet typed correctly, always shown translation-front
    // (the learner must produce the learning-language word), shuffled.
```

- **Cards queue:** up to two entries per card (one per still-unpassed direction). Ordering deliberately finishes one direction across the whole deck before starting the other, rather than interleaving.
- **Typing queue:** always translation-front — typing drills *production* of the target word, never recognition of the translation.
- **`struggled`:** a set of item keys rated **Again** during the current pass. On "continue with remaining" (`StudyViewModel.restartWithRemaining`), those words are front-loaded so the learner sees what they missed first.

`completedSteps(state, mode)` and `isWordLearned(...)` live here too, so the scheduler (§5) and the statistics layer (`learning_statistics.md`) always agree on what "learned" and "progress" mean.

---

## 5. The scheduling algorithm (`SrsScheduler`)

`SrsScheduler.schedule(...)` is a **pure function**: `(previous state, rating, front, stage, mode, now) → next state`. It combines the classic **SM-2** interval/ease math with Nomi's per-step mastery rules.

### 5.1 Ratings & swipe mapping

```kotlin
enum class CardRating { Again, Good, Easy }
```

| Rating | Swipe (Cards stage) | Intent |
|--------|----------------------|--------|
| **Again** | ← left | Forgot it / typed wrong — see it again. |
| **Good** | ↑ up | Recalled it with effort (also: any correct typed/quiz answer). |
| **Easy** | → right | Recalled it effortlessly. |

In the Typing stage, `applyRating`'s caller always passes **Good** for a correct answer and **Again** for a wrong/skipped one — Easy is a Cards-stage-only concept (see `TypingCardView`/`QuizEngine.isTypedCorrect`).

### 5.2 SM-2 constants

| Constant | Value | Role |
|----------|-------|------|
| `DEFAULT_EASE_FACTOR` | `2.5` | Starting ease. |
| `MIN_EASE_FACTOR` | `1.3` | Ease floor. |
| `AGAIN_EASE_PENALTY` | `0.2` | Ease lost on Again. |
| `EASY_EASE_BONUS` | `0.15` | Ease gained on Easy. |
| `EASY_INTERVAL_MULTIPLIER` | `1.3` | Extra growth factor for Easy. |
| `FIRST_GOOD_INTERVAL_DAYS` | `1.0` | First graduation step. |
| `SECOND_GOOD_INTERVAL_DAYS` | `6.0` | Second graduation step. |
| `FIRST_EASY_INTERVAL_DAYS` | `4.0` | Easy on a new card. |
| `RELEARN_INTERVAL_DAYS` | `10 / 1440` (~10 min) | A forgotten card returns the same session. |
| `MATURE_INTERVAL_DAYS` | `21.0` | "Mature" threshold for analytics. |

**Again:** ease → `max(1.3, ease − 0.2)`; interval → `RELEARN_INTERVAL_DAYS`; `repetitions` reset to 0; counts as a **lapse** only if the card had graduated before (`repetitions > 0`).

**Good** (interval depends on `repetitions`): `0` → **1 day**, `1` → **6 days**, else → `grow(interval, ease)`. Ease unchanged; `repetitions + 1`.

**Easy:** `repetitions == 0` → **4 days**, else → `grow(interval, ease × 1.3)`. Ease → `ease + 0.15`; `repetitions + 1`.

`grow(interval, factor) = max(round(interval × factor), interval + 1)` — always advances **at least one full day**. `dueAt = now + interval × 86_400_000ms`.

### 5.3 Per-step mastery (Nomi-specific, stage-aware)

Step flags are monotonic and **only the matching stage can set the matching flag**:

```kotlin
val easyWord = prevEasyWord ||
    (stage == Cards && rating == Easy && front == Word)
val easyTranslation = prevEasyTranslation ||
    (stage == Cards && rating == Easy && front == Translation)
val typingPassed = prevTypingPassed ||
    (stage == Typing && rating != Again)

val status = if (StageQueueBuilder.isWordLearned(mode, easyWord, easyTranslation, typingPassed))
    Learned else Learning
```

- **Cards stage:** only **Easy** marks a direction as passed, and only the direction that was on the front. **Good** and **Again** never set a direction flag — Again also **never clears** a previously-passed direction (progress in the cards stage is monotonic within a pass).
- **Typing stage:** any rating **other than Again** marks typing as passed.
- The SM-2 interval/ease math above still runs unconditionally on every rating in every stage — it's what governs `dueAt`; the step flags only decide `status`.

### 5.4 Choosing the front side

- **Cards stage:** `StageQueueBuilder.buildCardsQueue` already emits one `StudyItem` per still-unpassed direction, so the front is simply the item's `front` — no separate resolution step. There is no global "card front" preference; every word walks both directions.
- **Typing stage:** always `ResolvedCardFront.Translation` (the learner produces the word, not the translation).
- **Quiz / extra-practice:** the direction is fixed per card at queue-build time (`card.id.hashCode() % 2`), so a given practice run shows each card the same way throughout.

---

## 6. In-session state (`StudySession`)

```kotlin
data class StudySession(
    val items: List<StudyItem> = emptyList(),
    val currentIndex: Int = 0,
    val cardsStudied: Int = 0
) {
    fun rate(rating: CardRating): StudySession = when (rating) {
        Again -> copy(items = items.toMutableList().also { it.add(it.removeAt(currentIndex)) }, ...)
        Good, Easy -> copy(currentIndex = currentIndex + 1, ...)
    }
}
```

`StudySession` only tracks queue position — **Again** re-queues the current item at the end for another pass this run; **Good/Easy** advance. It does **not** decide SRS state or Learned status itself; that's `SrsScheduler`'s job, invoked separately by the ViewModel alongside `rate(...)`.

---

## 7. Extra practice: a deliberately separate concept

`PracticeMode` offers optional reinforcement over a deck's still-unlearned words, **without ever touching SRS progress**:

```kotlin
enum class PracticeMode { Quiz, Cards, Typing }
```

- **Quiz** — multiple-choice recall (`QuizEngine.buildChoices`/`isChoiceCorrect`), always available.
- **Typing** — type the word from its translation (`TypingCardView`, the same view the Hard-mode stage uses), always available, including in **Simple** mode whose path has no typing stage. Its queue always puts the translation up front, so it drills production like the stage does.
- **Cards** — flashcard review, offered only **once the cards stage is done** — every word passed in both directions (`PracticeDialog(cardsAvailable = uiState.cardsStageComplete)`). Before that the learner still has flashcards in the main flow, where they *do* move progress, and a second identical-looking deck of them that doesn't is the confusing option.

`PracticeViewModel` is **deliberately a separate ViewModel/screen** from `StudyViewModel`, not an overlay: practice has no stages, no completion state, and its queue **reshuffles forever** rather than ending. Answers are logged (`SrsRepository.recordPracticeAnswer`) purely for the streak and daily-activity count — they never write to `CardSrsStateEntity` or `CardEntity.status`. The log uses a sentinel `intervalBeforeDays/intervalAfterDays = -1.0` so a practice answer is excluded from **retention** (`≥ 1 day` filter) and from being counted as a **new-card exposure** (`== 0.0` filter) while still counting toward streak/activity (see `learning_statistics.md`).

### `QuizEngine` — shared active-recall logic

Used by both the Practice **Quiz** format and the main-flow **Typing** stage (for building the prompt and checking the typed answer):

```kotlin
object QuizEngine {
    const val CHOICE_COUNT = 4
    fun promptText(card, front): String   // the text shown as the question
    fun answerText(card, front): String   // the text the learner must recall
    fun buildChoices(card, pool, front, random): List<String>  // correct + up to 3 distractors
    fun isChoiceCorrect(card, front, choice): Boolean
    fun isTypedCorrect(card, front, typed): Boolean   // any listed variant counts
    fun answerVariants(answer): List<String>          // split on , ; /
    fun normalize(text): String                        // case/whitespace-insensitive
}
```

- **Distractors** are drawn from the whole quiz pool's same-direction answers, deduped after normalization, so no two visible choices are ever the same answer under a different casing/spacing.
- **Typed answers** accept any one of several comma/semicolon/slash-separated variants an author listed (e.g. `"дім, будинок"`), matched case- and whitespace-insensitively.

---

## 8. Sentence mining (`ExampleSentence.kt`)

Cards may carry an optional **example sentence** in the learning language (`Card.example`) showing the word in context — populated by AI generation or manual entry. Rendering it correctly depends on whether the word itself is currently hidden:

```kotlin
const val EXAMPLE_CLOZE_MASK = "_____"

fun findWordRange(sentence, word): IntRange?       // first case-insensitive match, or null
fun maskWordInExample(sentence, word): String?     // word replaced by the mask, or null if not found
```

- With the **word visible**, the sentence is shown with the occurrence highlighted.
- With the **word hidden** (i.e. it's the side being tested), the sentence is **cloze-masked** so it works as a recall cue without spelling out the answer.
- If the word can't be located verbatim in the sentence (e.g. it appears inflected), `maskWordInExample` returns `null` and callers hide the sentence entirely rather than risk leaking the answer.

---

## 9. Persistence & the answer pipeline (`SrsRepository`, Room)

```
applyRating(rating)  [StudyViewModel]
  → SrsRepository.recordReview(card, rating, front, stage, mode, now)
      → StudyProgressDao.recordReview(cardId) { previous ->
            next = SrsScheduler.schedule(cardId, deckId, previous, rating, front, stage, mode, now)  // pure
            ReviewWrite(state = next, log = ReviewLogEntity(...))
        }
        // one Room @Transaction:
        //   1. upsert CardSrsStateEntity
        //   2. insert ReviewLogEntity
        //   3. updateCardStatus(...) — refresh the denormalized snapshot on CardEntity
  → statesById[card.id] = newState        (ViewModel's in-memory mirror, for completion checks)
  → widgetUpdater.refresh()                (home-screen widget picks up the new numbers)
  → maybeAutoArchiveDeck(deckId)           (archive once every word in the deck is Learned)
```

`StudyProgressDao.recordReview` is a single `@Transaction`, so the three representations of a card's progress — `CardSrsStateEntity`, the append-only `ReviewLogEntity`, and the denormalized `status`/`nextReviewAt` snapshot on `CardEntity` (kept for cheap mastery/due-count queries without a join) — **can never drift apart**.

Every answer also appends a **`ReviewLog`** with interval snapshots (`intervalBeforeDays`, `intervalAfterDays`, `easeFactorAfter`). Logs **survive card deletion** (no FK — `ReviewLogEntity` has none) and form the raw dataset for all statistics; see [learning_statistics.md](learning_statistics.md) for how they're aggregated, including how the Practice sentinel is filtered out.

---

## 10. Why it's structured this way

- **Purity → testability.** `SrsScheduler`, `StageQueueBuilder`, `StudySession`, `QuizEngine` and `ExampleSentence` take everything they need as parameters (including `now`/`Random`). No mocking of clocks, databases, or randomness — the whole learning policy is covered by fast unit tests in `commonTest` (`SrsSchedulerTest`, `StageQueueBuilderTest`, `QuizEngineTest`, `ExampleSentenceTest`, `StudySessionTest`).
- **Content ⟂ progress.** Separating `CardSrsState` from card content makes resets and analytics clean.
- **Stages ⟂ practice.** The main learning flow (stages, moves progress) and extra practice (never moves progress) are different ViewModels precisely so a practice answer can never be mistaken for real progress in the UI or the data model.
- **Shared once, correct everywhere.** Because the policy is in `commonMain`, Android and iOS schedule and grade identically by construction.
