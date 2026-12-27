# Manual Testing Guide

A step-by-step QA guide for verifying **Nomi** end to end on both platforms. Nomi is a Kotlin Multiplatform / Compose Multiplatform flashcard app, so the vast majority of behavior is shared — but a handful of surfaces (notifications, Google Sign-In, text-to-speech, OCR) are platform-specific and must be checked on **both Android and iOS**.

> **Legend**
> - 🟢 **Shared** — behavior lives in `commonMain`; verify once, but spot-check on both platforms.
> - 🤖 **Android-only** / 🍎 **iOS-only** — platform actuals; must be tested on that platform.
> - ⚠️ **Edge case** — easy to regress; test deliberately.

---

## 0. Test setup & preconditions

Before starting a pass, confirm:

- [ ] A debug build is installed from the current branch (`./gradlew :androidApp:assembleDebug`, or run the iOS app from Xcode).
- [ ] Valid Firebase config files are present locally (`google-services.json` for Android, `GoogleService-Info.plist` for iOS). These are git-ignored.
- [ ] A network connection is available (needed for auth and AI deck generation).
- [ ] For a **clean-install** pass: uninstall first, or clear app data, so onboarding and the first-run notification prompt trigger.

**Devices to cover:**

| Platform | Minimum | Recommended extra |
|----------|---------|-------------------|
| Android  | API 24 (minSdk) | An API 34/35 device (runtime notification permission changes) |
| iOS      | Latest stable | One older supported iOS version if available |

---

## 1. Onboarding 🟢

Onboarding runs once after a clean install and ends by creating an anonymous account plus one AI-generated starter deck per selected interest.

1. **Splash / routing** — Launch a fresh install. The splash screen should route to onboarding (not Home), because `onboardingCompleted` defaults to `false`.
2. **Language selection** — Pick a **learning language** and a **native language**. Verify all 34 languages are listed and searchable. Defaults are English (learning) / Ukrainian (native) if skipped.
3. **Level** — Select a CEFR level (A1–C2). Default is **B1**.
4. **Interests** — Select one or more interest topics. These seed AI deck generation and future deck themes.
5. **Completion** — Tap **Continue**. Expected sequence (see `OnboardingViewModel.completeOnboarding`):
   - Profile is persisted to settings.
   - An **anonymous** Firebase account is created.
   - **One deck per selected interest** is generated via Gemini and stored locally.
   - Only after all succeed is onboarding marked complete and Home shown.
6. ⚠️ **Failure/retry** — Turn off the network before tapping Continue. Expect an inline error message and onboarding to remain incomplete (relaunch should return to onboarding, not Home).
7. ⚠️ **Process death mid-generation** — Kill the app while decks are generating. On relaunch, onboarding should not be half-completed (no partial "completed" flag with zero decks).

**Post-onboarding checks:**
- [ ] Home shows the generated starter decks.
- [ ] The selected UI/learning languages are reflected throughout the app.

---

## 2. User authentication 🟢 (+ 🤖/🍎 native sign-in)

Auth is Firebase-backed and supports **email/password**, **Google Sign-In**, and **anonymous** accounts, plus **linking** an anonymous account to a real one. Android uses the Firebase Android SDK actual; iOS uses a Swift class that conforms to the `AuthProvider` protocol.

### 2.1 Anonymous → linked upgrade ⚠️
1. Complete onboarding (creates an anonymous user).
2. Create decks and study a few cards to generate local data.
3. Go to Settings/Profile and **link** the account with email/password (or Google).
4. Verify the account is upgraded **in place** — the previously created decks and progress are still present (no data reset).

### 2.2 Email / password
- [ ] **Sign up** with a new email/password succeeds and lands on Home.
- [ ] **Sign in** with those credentials on a fresh install restores the session.
- [ ] Invalid credentials show a readable error, not a crash.

### 2.3 Google Sign-In 🤖🍎
- [ ] 🤖 Android: the native Google account picker appears and returns to the app signed in.
- [ ] 🍎 iOS: the native Google flow (presented from `MainViewController`) completes and returns signed in.
- [ ] Cancel the native picker mid-flow — the app returns gracefully to the sign-in screen.

### 2.4 Session & sign-out
- [ ] Kill and relaunch the app — the session persists (auth state is read from the SDK's cached session).
- [ ] **Sign out** returns to the sign-in/onboarding entry point and does not leave stale user data on screen.

---

## 3. Core features

### 3.1 Deck creation 🟢
Nomi supports multiple creation methods (`DeckCreationMethod`: `Manual`, `Photo`, `Text`, `File`, `Url`, `YouTube`, `Pdf`, `AI`). The "Create deck" picker (`DeckCreationListScreen`) lists **seven** sources — Manual ✏️, Photo 📷, Text 📝, AI ✨, URL 🌐, YouTube ▶️, PDF 📄 — and the list **scrolls** so all seven stay reachable on a short phone at large font scales. Every source is also available as an **"add cards to an existing deck"** flow from `DeckDetailScreen`. Test each that is enabled in the current build:

| Method | Steps | Expected |
|--------|-------|----------|
| **Manual** | Create an empty deck, add cards one by one | Cards persist with word, translation, optional description, transcription, notes, picture |
| **AI (topic)** | Generate a deck from a topic prompt | A themed deck of cards is generated via Gemini and saved |
| **Text** | Paste text into the "add cards from text" flow | Cards are extracted from the pasted text (see `DeckDetailScreen`) |
| **Photo (OCR)** 🤖🍎 | Pick/take a photo containing text | Text is recognized (ML Kit on Android / Vision on iOS) and used to seed cards |
| **URL** 🌐 | Enter a web-page URL and tap **Import** | The page is downloaded and reduced to readable prose (`urlContentFetcher`), then run through the same text generator; cards are saved |
| **YouTube** ▶️ | Paste a YouTube video URL and tap **Import** | The video's caption track for the learning language is fetched (`youTubeTranscriptFetcher`) and cards are generated from it |
| **PDF** 📄 | Pick a PDF from the platform file browser and tap **Upload** | Text is extracted from the PDF (`extractPdfContent`) and cards are generated from it |

- [ ] ⚠️ **Deleted-word skipping** — Delete a card, then generate/add cards for the same deck again. The previously deleted word should be **skipped** (records survive in `DeletedWordEntity`).
- [ ] ⚠️ **External-source failure** — For URL / YouTube / PDF, feed a source that yields no usable text (unreachable URL, a video with no captions, an image-only PDF). Expect a readable inline error and no partial/empty deck — not a crash or an infinite spinner.
- [ ] **Add-to-existing parity** — Run URL, YouTube, and PDF from `DeckDetailScreen`'s "add cards" flow (not just from the create screen). New cards land in the existing deck; the source's own title is discarded (the deck keeps its name).

### 3.2 Deck & card management 🟢
- [ ] Edit a deck's name and languages.
- [ ] Edit a card (word, translation, transcription, notes, picture).
- [ ] Delete a card / delete a deck (deck deletion cascades to its cards and SRS state).
- [ ] Sort cards (verify each `CardSortOrder`).
- [ ] **Archive / restore** a deck — archived decks disappear from the Home hero count and from "study all", and can be restored.
- [ ] ⚠️ **Auto-archive** — Learn every card in a deck. The deck should auto-complete/archive once all words are `Learned`.

### 3.3 Studying 🟢
The main learning flow is **stage-based**, not a switchable "mode": every word walks through the **Cards** stage (both directions), then — only in **Hard** learning mode — a **Typing** stage. There is no mid-session mode switcher and no global "card front" setting; multiple-choice quiz only exists in the separate **Practice** screen (§3.3.4), never in the main flow. See [learning_logic.md](learning_logic.md) for the full model.

#### 3.3.1 Learning mode (Simple vs. Hard) ⚠️
Learning mode decides how many steps a word needs: **Simple** = both flashcard directions (2 steps); **Hard** = Simple + a typing stage (3 steps). It can be set in three places:

- [ ] **Settings → default learning mode** — sets what *new* decks are created with; changing it does **not** touch existing decks' modes or their progress.
- [ ] **Edit Deck → learning mode** — overrides a single deck's mode; verify it persists after leaving and re-entering the deck.
- [ ] **In-session, from the study screen's Learning Path card** — switch a single deck's mode mid-study. Verify:
  - The stage chips, progress percent, and Learned/Learning statuses for that deck update **immediately**.
  - Switching **Hard → Simple** while in the Typing stage drops the learner back into the Cards stage with whatever is still unpassed there (typing progress isn't lost, just no longer required).
  - The mode switcher is **hidden** in the mixed "Study all" (Home → Study) session — decks there each keep their own mode; there's nothing single to switch.

#### 3.3.2 Cards stage (flashcards)
A swipeable flashcard stack covering **both directions** of every word. **Swipe left = Again, swipe up = Good, swipe right = Easy** (`CardRating`).

1. **Queue composition** — Start a study session. Verify **due reviews appear before new cards**, most-overdue first, capped at the daily limits (20 new / 200 review by default).
2. **Both directions** — Every word appears once word-front and once translation-front (unless a direction was already passed). All word-front entries are shown before translation-front ones.
3. **Rating behavior:**
   - [ ] **Again** re-queues the current item at the **end** of the session for another pass; it never un-passes a direction already marked Easy.
   - [ ] **Good** advances without marking the shown direction as passed.
   - [ ] **Easy** marks the shown direction as passed and advances.
4. ⚠️ **Per-direction mastery (Simple mode)** — A word becomes **Learned** only after being rated **Easy in *both* directions**. Verify a word rated Easy in one direction only stays **Learning**.
5. **Sentence mining** — For a card with an example sentence: with the word **visible**, the sentence shows the word highlighted; with the word **hidden** (the side under test), the sentence is **cloze-masked** (`_____` in place of the word) rather than spelling out the answer. A card whose example doesn't literally contain the word (e.g. inflected) shows **no** example rather than a broken one.
6. **Text-to-speech** 🤖🍎 — Tap the audio control (word-front cards only — translations aren't spoken). Word is pronounced in the learning language (Android `TextToSpeech` / iOS `AVSpeechSynthesizer`).
7. **Stage completion** — Once every direction is passed, a dialog offers either another pass over what's left (word count shown) or — **Hard mode only** — continuing into the Typing stage.

#### 3.3.3 Typing stage (Hard mode only) ⚠️
Entered automatically once the Cards stage is exhausted (Hard mode), or via explicit "skip to typing". Always shows the **translation** as the prompt — the learner types the learning-language word.

- [ ] Typing a correct answer and tapping **Check** shows "Correct!" and auto-advances (rated **Good**, marks `typingPassed`).
- [ ] Answer matching **ignores case and extra whitespace** (e.g. "  Cat " matches "cat").
- [ ] For a card whose answer lists multiple variants separated by `,`/`;`/`/` (e.g. "дім, будинок"), typing **any one variant** counts as correct.
- [ ] A wrong answer reveals the expected answer and requires tapping **Continue** (rated **Again**, re-queued; does **not** clear an already-passed typing flag from a prior session).
- [ ] Tapping **Skip** without typing also counts as Again.
- [ ] Only once **every** word has passed typing does the word (and the deck) reach 100%/Learned under Hard mode.

#### 3.3.4 Extra practice (separate screen, doesn't move progress) ⚠️
Opened from the **✦ Practice** button in the study screen's top bar (`PracticeDialog`). This is a **different ViewModel/screen** from the main flow — verify it behaves distinctly:

- [ ] **Quiz** format is always offered: multiple-choice, front text as prompt, up to 4 choices (`QuizEngine.buildChoices`) drawn from the whole deck (not just remaining words), no duplicate choices even with a 1–2 card deck.
  - [ ] Correct choice glows green and auto-advances after a short delay.
  - [ ] Wrong choice glows red, reveals the correct one, requires tapping **Continue**.
- [ ] **Typing** format is always offered, in **both** Simple and Hard mode.
  - [ ] The prompt is always the translation and the answer is the learning-language word (never the reverse), matching the Hard-mode typing stage.
  - [ ] Correct auto-advances; wrong reveals the expected answer and needs **Continue**; **Skip** counts as an answer — and none of the three move the typing flag or deck percent.
- [ ] **Cards** (flashcard) format appears **only** once the cards stage is complete (every word passed both directions) — verify it's absent while any flashcard work is left, in Simple and Hard mode alike, and that it appears without leaving/reopening the screen once the last direction is passed.
- [ ] ⚠️ **No progress is affected** — answer several practice questions (right and wrong), then check the deck's stage chips, percent, and Learned counts: **none of them should have moved**. Only the answer counter on the practice screen itself increases.
- [ ] The practice queue **never ends** — it reshuffles indefinitely; the only way out is the back button.
- [ ] Practice answers still count toward **today's review count** and the **streak** (they don't count toward retention or "new card" stats — see [learning_statistics.md](learning_statistics.md)).

#### 3.3.5 Shared behavior
8. **Daily goal** — Study (or practice) until the daily target (default **40**) is reached. Verify the daily-goal celebration appears and the Home progress ring fills.
9. **Study all** — From Home, study across all decks (unlearned cards from non-archived decks only); each card is labeled with its deck name since the top bar can't name a single deck.
10. **Auto-archive** — Finish the last unlearned word in a deck (under its own learning mode) — a toast confirms the deck was archived, and it's removed from active study.

### 3.4 Statistics 🟢
- [ ] **Reviews today** matches the number of cards just rated.
- [ ] **Streak** increments after studying on consecutive days (see offline/time tests below).
- [ ] **Retention %** appears only after "real" reviews exist (cards whose prior interval ≥ 1 day; learning-step answers are excluded).
- [ ] **Daily activity** chart shows the last 30 days, zero-filled for inactive days.
- [ ] **Due forecast** shows upcoming review load per day; overdue cards fold into today's bucket.
- [ ] **Per-deck** stats show correct New / Learning / Learned / Due counts and mastery %.
- [ ] ⚠️ **Performance** — Open Home → Study → Statistics rapidly. Navigation transitions must stay smooth (stats aggregation runs on a background dispatcher; jank here is a regression).

#### 3.4.1 Streak freeze ⚠️ (`StreakFreezePolicy`)
A fresh profile starts with **2 freezes**; one more is earned every **7-day streak** (capped at 2). Each freeze silently covers **one** missed day so the streak survives it. The streak stat box shows the remaining count ("❄️ N").

- [ ] **Fresh install** shows 2 freezes available.
- [ ] **Skip exactly one day** after an active streak, then study again — the streak **continues** from where it left off (not reset to 1), and the freeze count drops by 1.
- [ ] **Skip two consecutive days** with only 1 freeze available — the streak **resets** to 0 on the next study (gap wider than available freezes; the freeze is kept unused for next time, not spent for nothing).
- [ ] **Skip two consecutive days** with 2 freezes available — the streak survives, and freezes drop to 0.
- [ ] **Reach a 7-day streak** — freeze count increases by 1 (unless already at the cap of 2).
- [ ] ⚠️ A freeze is only consumed to bridge a gap that has an active/frozen day **behind** it — with zero prior history, no freeze should be spent (nothing to save).

### 3.5 Settings & personalization 🟢
- [ ] **Theme** — switch Light / Dark / System; the whole UI follows immediately.
- [ ] **App language** — switch between English, Spanish, Ukrainian at runtime. The back stack and current screen survive the language switch.
- [ ] **Daily target** — change it; Home ring and reminder logic use the new value.
- [ ] **Default learning mode** (Simple/Hard) — change it and create a new deck; verify the new deck picks it up while existing decks keep their own mode (see §3.3.1).
- [ ] **Reminders** — see §5.
- [ ] **Help / contact** — verify any "email support" action opens the mail composer.

---

## 4. Offline mode 🟢 ⚠️

All core data (decks, cards, SRS state, review logs, settings) is **local** (Room + key-value storage). Only auth and AI generation require the network.

1. Enable **Airplane mode**.
2. - [ ] Existing decks, cards, and statistics load and display normally.
   - [ ] A full **study session** works offline: ratings persist, SRS state and review logs update, statistics recompute.
   - [ ] Editing/deleting decks and cards works offline.
3. - [ ] **AI generation** and **sign-in** fail gracefully with a readable error (no crash, no infinite spinner).
4. Re-enable the network.
   - [ ] Data created offline is still present and consistent.

---

## 5. Notifications (study reminders) 🤖🍎 ⚠️

> Nomi currently uses **local** study reminders only (no remote push). Architecture details are in [notifications.md](notifications.md).

**Schedule under test** (when "Automatic reminders" is ON): 10:00 (silent), 19:00 (sound), 21:00 (sound). When OFF: a single custom reminder (default 17:00). Reminders are only shown while today's review count is **below the daily target**.

### 5.0 Smart message selection 🟢 (`ReminderPlanner.messageKind`)
The reminder body/title picks the most motivating true story available, in priority order:

| Priority | Condition | Message |
|---|---|---|
| 1 | Streak > 0 **and** nothing studied today | "🔥 Your N-day streak is at risk" (+ due count if any) |
| 2 | Cards due today (streak safe or zero) | "N cards are due for review — about 5 minutes" |
| 3 | Neither of the above | Generic nudge |

- [ ] With an active streak and 0 reviews today, the fired reminder shows the **streak-at-risk** title with the current streak number.
- [ ] With no streak but cards due, the reminder shows the **due-count** message with the correct number.
- [ ] With no streak and nothing due, the reminder shows the **generic** message.
- [ ] Numbers quoted in the reminder match the Statistics screen at the same moment (both derive from the same `ReminderContextProvider`, including the freeze-aware streak).
- [ ] 🍎 iOS only: **today's** pre-scheduled slot reflects the live streak/due story; slots for **future** days only ever show the due-count or generic story (the streak's future is unknowable at schedule time) — verify a far-future pending notification never claims a streak is at risk.

### 5.1 Permission
- [ ] **First Home visit after onboarding** prompts for notification permission (one-shot gate). Grant it.
- [ ] Deny it, then re-enable notifications from Settings — the permission flow re-triggers.

### 5.2 Android 🤖
- [ ] With auto reminders ON and **0 reviews today**, a reminder fires at a slot time.
- [ ] After **meeting the daily target**, the next slot should **not** notify (target check happens at run time in `ReminderWorker`).
- [ ] The **10:00** reminder is silent; **19:00/21:00** play sound (separate notification channels).
- [ ] ⚠️ **Reboot** the device — reminders still fire afterward (WorkManager persists its queue across reboots; no boot receiver involved).
- [ ] ⚠️ **Timing** — WorkManager delivery is not to-the-minute; a reminder may arrive a few minutes after the slot time (Doze can defer it further). Verify it arrives, not that it is exact.
- [ ] Change a reminder setting — old work is replaced/cancelled and re-armed (no duplicate notifications).
- [ ] ⚠️ **Quiet hours (00:00–07:00)** — set a custom reminder time inside the window (e.g. 02:30); verify it's actually scheduled for **07:00**, not 02:30. With auto reminders on, none of the three fixed slots fall in the window by default, so nothing should shift there.

### 5.3 iOS 🍎
- [ ] With reminders enabled, background the app; a reminder is delivered at a slot time.
- [ ] ⚠️ iOS runs **no app code at delivery**, so the daily-target skip is applied when the app is **foregrounded / on settings change** (`refresh` rebuilds the rolling 14-day window). Meet the target, foreground the app, and confirm today's remaining reminders are dropped.
- [ ] Disable notifications in iOS Settings, reopen the app — pending reminder requests are cleared (they'd never display).
- [ ] Toggle sound on/off (auto vs custom) — the delivered reminder's sound matches.

---

## 6. Home-screen widgets 🤖🍎 ⚠️

> Both platforms show the same two numbers — **cards due today** and the **current streak** — sourced from the shared `WidgetSnapshotProvider`. Architecture details are in [widgets.md](widgets.md).

**Refresh triggers:** every recorded review, and every app open (Home screen).

### 6.1 Android 🤖 (Glance — works out of the box)
- [ ] Long-press the home screen → Widgets → add the **Nomi** widget. It shows a due-today count and streak immediately.
- [ ] Study a card in the app, return to the home screen — the widget's numbers update within a few seconds.
- [ ] Tapping the widget opens the app.
- [ ] ⚠️ **Day rollover without opening the app** — leave the app closed overnight (or advance the clock past midnight); within ~30 minutes (the widget's `updatePeriodMillis`) the due count reflects the new day.

### 6.2 iOS 🍎 (WidgetKit — requires one-time Xcode setup)
> If the `NomiWidget` extension target hasn't been added to the Xcode project yet (see [widgets.md](widgets.md) §"one-time Xcode setup"), skip this subsection — there is nothing to test until it exists.

- [ ] Long-press the home screen → **+** → find **Nomi** → add the widget (small or medium size).
- [ ] Study a card, then background the app (swipe up / press home) — the widget updates shortly after (the app calls `WidgetCenter.reloadAllTimelines()` on leaving the foreground).
- [ ] Tapping the widget opens the app.
- [ ] ⚠️ **Fresh install, widget added before first app launch** — the widget shows placeholder/zero values without crashing (no snapshot written to the App Group yet).

---

## 7. Platform-specific edge cases (Android vs iOS)

| Area | Android 🤖 | iOS 🍎 |
|------|-----------|--------|
| **Config/lifecycle** | Rotate device & toggle dark mode mid-study — nav back stack and study session survive (saveable back stack). | Backgrounding/foregrounding mid-study preserves session; verify no state reset. |
| **Back navigation** | Hardware/gesture **back** pops the back stack correctly from every screen; back from Home/root exits the app. | Swipe-back / nav bar back behaves consistently with Android. |
| **Notifications** | WorkManager delayed unique work; persists across reboot; timezone/clock re-arm receiver. | Pre-scheduled 14-day window; target skip applied on foreground. |
| **Widgets** | Glance, runs in-process, re-renders on demand + 30-min period. | WidgetKit extension process; reads a JSON snapshot from App Group defaults, reloaded on backgrounding. |
| **Google Sign-In** | Native account picker (Activity-hosted). | Native flow presented from `MainViewController`. |
| **OCR** | ML Kit Text Recognition. | Vision framework. |
| **TTS** | `TextToSpeech`. | `AVSpeechSynthesizer`. |
| **Permissions** | Runtime `POST_NOTIFICATIONS` (API 33+); camera/photos for OCR. | Notification authorization; photo/camera for OCR. |

### Timezone & clock edge cases ⚠️ (both platforms)
- [ ] **Timezone change** — Study, then change the device timezone. "Reviews today", streak, and due buckets still align to the local day boundary.
- [ ] **Manual clock forward** — Advance the clock past a card's `dueAt`; the card appears as due on next study.
- [ ] **Streak across midnight** — Study just before midnight and just after; the streak counts consecutive local days correctly.

---

## 8. Regression sanity checklist (quick pass)

- [ ] Clean install → onboarding → Home with starter decks.
- [ ] Create a deck (any method) and add cards.
- [ ] Full study session through the Cards stage (and, on a Hard-mode deck, the Typing stage); ratings persist; a word reaches **Learned** only once every required step is passed. Also run a Practice (quiz) round and confirm it doesn't move progress.
- [ ] Statistics reflect the session (reviews today, streak, retention, streak freezes available).
- [ ] Offline study works; sign-in/AI fail gracefully offline.
- [ ] A reminder fires on each platform, tells the correct story (streak-at-risk / due / generic), and respects the daily-target skip.
- [ ] Home-screen widget (Android at minimum) shows correct due/streak numbers and updates after a review.
- [ ] Theme + app-language switches apply live and survive relaunch.
- [ ] No crashes logged in Crashlytics during the pass.
