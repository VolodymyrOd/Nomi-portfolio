package com.nomi.app.core.analytics

import com.nomi.app.core.model.CardSortOrder
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.ContentImportError
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.model.ReminderMessageKind
import com.nomi.app.core.model.StudyStage

/**
 * Typed front door to [AnalyticsService]. Call sites use these helpers and never assemble a
 * parameter map by hand, so an event's shape is defined in exactly one place and the compiler —
 * not a GA4 report weeks later — catches a missing or misnamed parameter.
 *
 * The helpers deliberately take domain types ([DeckCreationMethod], [LearningMode], …) and do the
 * string conversion themselves via `AnalyticsValues.kt`.
 */

/** Convenience for the many events that carry no parameters. */
fun AnalyticsService.logEvent(name: String) = logEvent(name, emptyMap())

// --- Deck & card management -----------------------------------------------------------------

fun AnalyticsService.logDeckCreationStarted(
    method: DeckCreationMethod,
    entryPoint: String
) = logEvent(
    AnalyticsEvents.DECK_CREATION_STARTED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.ENTRY_POINT to entryPoint
    )
)

/**
 * [origin] must be [AnalyticsParams.ORIGIN_ONBOARDING] for the starter decks generated from the
 * learner's interests — see the note on [AnalyticsParams.ORIGIN] for why the split matters.
 */
fun AnalyticsService.logDeckCreated(
    method: DeckCreationMethod,
    cardCount: Int,
    isFirstDeck: Boolean,
    origin: String = AnalyticsParams.ORIGIN_USER
) = logEvent(
    AnalyticsEvents.DECK_CREATED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.CARD_COUNT to cardCount.toLong(),
        AnalyticsParams.IS_FIRST_DECK to isFirstDeck,
        AnalyticsParams.ORIGIN to origin
    )
)

fun AnalyticsService.logDeckCreationFailed(
    method: DeckCreationMethod,
    errorType: String
) = logEvent(
    AnalyticsEvents.DECK_CREATION_FAILED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.ERROR_TYPE to errorType
    )
)

fun AnalyticsService.logCardsGenerated(
    method: DeckCreationMethod,
    added: Int,
    skipped: Int,
    durationMs: Long
) = logEvent(
    AnalyticsEvents.CARDS_GENERATED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.ADDED to added.toLong(),
        AnalyticsParams.SKIPPED to skipped.toLong(),
        AnalyticsParams.DURATION_MS to durationMs
    )
)

fun AnalyticsService.logImportBlockedOffline(method: DeckCreationMethod) = logEvent(
    AnalyticsEvents.IMPORT_BLOCKED_OFFLINE,
    mapOf(AnalyticsParams.CREATION_METHOD to method.analyticsValue())
)

fun AnalyticsService.logCardsRemoved(count: Int) = logEvent(
    AnalyticsEvents.CARDS_REMOVED,
    mapOf(AnalyticsParams.COUNT to count.toLong())
)

/** [trigger] is `swipe` for the Home gesture, `auto_all_learned` when the deck archives itself. */
fun AnalyticsService.logDeckArchived(trigger: String) = logEvent(
    AnalyticsEvents.DECK_ARCHIVED,
    mapOf(AnalyticsParams.TRIGGER to trigger)
)

fun AnalyticsService.logDeckSortChanged(order: CardSortOrder) = logEvent(
    AnalyticsEvents.DECK_SORT_CHANGED,
    mapOf(AnalyticsParams.SORT_ORDER to order.analyticsValue())
)

/**
 * A hand-set word status. Worth the two dimensions: a lot of "learned" set by hand means
 * generated decks are full of words the learner already knows.
 */
fun AnalyticsService.logCardStatusChanged(from: CardStatus, to: CardStatus) = logEvent(
    AnalyticsEvents.CARD_STATUS_CHANGED,
    mapOf(
        AnalyticsParams.STATUS_FROM to from.analyticsValue(),
        AnalyticsParams.STATUS_TO to to.analyticsValue()
    )
)

// --- Study & practice -----------------------------------------------------------------------

fun AnalyticsService.logStudySessionStarted(
    isAllDecks: Boolean,
    mode: LearningMode,
    cardsDue: Int
) = logEvent(
    AnalyticsEvents.STUDY_SESSION_STARTED,
    mapOf(
        AnalyticsParams.DECK_SCOPE to deckScope(isAllDecks),
        AnalyticsParams.LEARNING_MODE to mode.analyticsValue(),
        AnalyticsParams.CARDS_DUE to cardsDue.toLong()
    )
)

fun AnalyticsService.logStudyStageCompleted(
    stage: StudyStage,
    mode: LearningMode
) = logEvent(
    AnalyticsEvents.STUDY_STAGE_COMPLETED,
    mapOf(
        AnalyticsParams.STAGE to stage.analyticsValue(),
        AnalyticsParams.LEARNING_MODE to mode.analyticsValue()
    )
)

/**
 * [completionType] is the `StudyViewModel.Completion` branch reached: `remaining`,
 * `cards_stage_done` or `all_done`. [primaryInput] is `swipe` or `buttons`, whichever the learner
 * used for most ratings in the session — the signal for whether the swipe stack earns its keep.
 */
fun AnalyticsService.logStudySessionCompleted(
    mode: LearningMode,
    cardsReviewed: Int,
    correctCount: Int,
    durationSec: Long,
    completionType: String,
    primaryInput: String
) = logEvent(
    AnalyticsEvents.STUDY_SESSION_COMPLETED,
    mapOf(
        AnalyticsParams.LEARNING_MODE to mode.analyticsValue(),
        AnalyticsParams.CARDS_REVIEWED to cardsReviewed.toLong(),
        AnalyticsParams.CORRECT_COUNT to correctCount.toLong(),
        AnalyticsParams.DURATION_SEC to durationSec,
        AnalyticsParams.COMPLETION_TYPE to completionType,
        AnalyticsParams.PRIMARY_INPUT to primaryInput
    )
)

fun AnalyticsService.logStudySessionAbandoned(
    stage: StudyStage,
    cardsReviewed: Int,
    progressPercent: Int
) = logEvent(
    AnalyticsEvents.STUDY_SESSION_ABANDONED,
    mapOf(
        AnalyticsParams.STAGE to stage.analyticsValue(),
        AnalyticsParams.CARDS_REVIEWED to cardsReviewed.toLong(),
        AnalyticsParams.PROGRESS_PERCENT to progressPercent.toLong()
    )
)

/**
 * No `entry_point` here, unlike deck creation: practice is only ever reachable from the study
 * screen, so the parameter would be a constant.
 */
fun AnalyticsService.logPracticeStarted(
    mode: PracticeMode,
    cardCount: Int
) = logEvent(
    AnalyticsEvents.PRACTICE_STARTED,
    mapOf(
        AnalyticsParams.PRACTICE_MODE to mode.analyticsValue(),
        AnalyticsParams.CARD_COUNT to cardCount.toLong()
    )
)

fun AnalyticsService.logPracticeCompleted(
    mode: PracticeMode,
    cardCount: Int,
    correctCount: Int
) = logEvent(
    AnalyticsEvents.PRACTICE_COMPLETED,
    mapOf(
        AnalyticsParams.PRACTICE_MODE to mode.analyticsValue(),
        AnalyticsParams.CARD_COUNT to cardCount.toLong(),
        AnalyticsParams.ACCURACY_BUCKET to AnalyticsBuckets.accuracy(correctCount, cardCount)
    )
)

/** [scope] distinguishes the in-session toggle from the per-deck and app-default settings. */
fun AnalyticsService.logLearningModeChanged(
    from: LearningMode,
    to: LearningMode,
    scope: String
) = logEvent(
    AnalyticsEvents.LEARNING_MODE_CHANGED,
    mapOf(
        AnalyticsParams.MODE_FROM to from.analyticsValue(),
        AnalyticsParams.MODE_TO to to.analyticsValue(),
        AnalyticsParams.SCOPE to scope
    )
)

fun AnalyticsService.logTtsPlayed(screen: String) = logEvent(
    AnalyticsEvents.TTS_PLAYED,
    mapOf(AnalyticsParams.SCREEN to screen)
)

fun AnalyticsService.logDailyGoalReached(dailyTarget: Int, streakDays: Int) = logEvent(
    AnalyticsEvents.DAILY_GOAL_REACHED,
    mapOf(
        AnalyticsParams.DAILY_TARGET to dailyTarget.toLong(),
        AnalyticsParams.STREAK_DAYS to streakDays.toLong()
    )
)

// --- AI generation & content import ----------------------------------------------------------

fun AnalyticsService.logAiGenerationRequested(
    method: DeckCreationMethod,
    requestedCount: Int
) = logEvent(
    AnalyticsEvents.AI_GENERATION_REQUESTED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.REQUESTED_COUNT to requestedCount.toLong()
    )
)

fun AnalyticsService.logAiGenerationSucceeded(
    method: DeckCreationMethod,
    generatedCount: Int,
    durationMs: Long
) = logEvent(
    AnalyticsEvents.AI_GENERATION_SUCCEEDED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.GENERATED_COUNT to generatedCount.toLong(),
        AnalyticsParams.DURATION_MS to durationMs
    )
)

fun AnalyticsService.logAiGenerationFailed(
    method: DeckCreationMethod,
    errorType: String
) = logEvent(
    AnalyticsEvents.AI_GENERATION_FAILED,
    mapOf(
        AnalyticsParams.CREATION_METHOD to method.analyticsValue(),
        AnalyticsParams.ERROR_TYPE to errorType
    )
)

fun AnalyticsService.logContentImportStarted(source: DeckCreationMethod) = logEvent(
    AnalyticsEvents.CONTENT_IMPORT_STARTED,
    mapOf(AnalyticsParams.SOURCE to source.analyticsValue())
)

fun AnalyticsService.logContentImportSucceeded(
    source: DeckCreationMethod,
    charCount: Int,
    durationMs: Long
) = logEvent(
    AnalyticsEvents.CONTENT_IMPORT_SUCCEEDED,
    mapOf(
        AnalyticsParams.SOURCE to source.analyticsValue(),
        AnalyticsParams.CHAR_COUNT_BUCKET to AnalyticsBuckets.charCount(charCount),
        AnalyticsParams.DURATION_MS to durationMs
    )
)

fun AnalyticsService.logContentImportFailed(
    source: DeckCreationMethod,
    error: ContentImportError
) = logEvent(
    AnalyticsEvents.CONTENT_IMPORT_FAILED,
    mapOf(
        AnalyticsParams.SOURCE to source.analyticsValue(),
        AnalyticsParams.ERROR_TYPE to error.analyticsValue()
    )
)

/**
 * How much text a scan actually yielded — the number that says whether photo import is useful or
 * merely available.
 *
 * No `capture_source` (camera vs gallery): `PhotoCaptureArea` hands both launchers the same
 * `onImagePicked` callback, so the two are indistinguishable by the time the bytes reach a
 * ViewModel. Adding it would mean threading a new callback through the shared components; worth
 * doing only if the camera's value comes into question.
 */
fun AnalyticsService.logOcrScanCompleted(wordsDetected: Int) = logEvent(
    AnalyticsEvents.OCR_SCAN_COMPLETED,
    mapOf(AnalyticsParams.WORDS_DETECTED to wordsDetected.toLong())
)

// --- Onboarding & auth ------------------------------------------------------------------------

fun AnalyticsService.logOnboardingStepCompleted(step: String) = logEvent(
    AnalyticsEvents.ONBOARDING_STEP_COMPLETED,
    mapOf(AnalyticsParams.STEP to step)
)

fun AnalyticsService.logTutorialComplete(
    learningLanguage: String,
    nativeLanguage: String,
    level: String,
    interestsCount: Int
) = logEvent(
    AnalyticsEvents.TUTORIAL_COMPLETE,
    mapOf(
        AnalyticsParams.LEARNING_LANGUAGE to learningLanguage,
        AnalyticsParams.NATIVE_LANGUAGE to nativeLanguage,
        AnalyticsParams.LANGUAGE_LEVEL to level,
        AnalyticsParams.INTERESTS_COUNT to interestsCount.toLong()
    )
)

/**
 * The interest-driven starter decks. This is the longest wait a new user ever sits through, and
 * until now neither its duration nor its failure rate was observable.
 */
fun AnalyticsService.logStarterDecksGenerated(
    deckCount: Int,
    failedCount: Int,
    durationMs: Long
) = logEvent(
    AnalyticsEvents.STARTER_DECKS_GENERATED,
    mapOf(
        AnalyticsParams.DECK_COUNT to deckCount.toLong(),
        AnalyticsParams.FAILED_COUNT to failedCount.toLong(),
        AnalyticsParams.DURATION_MS to durationMs
    )
)

/** [method] is `email`, `google` or `anonymous`. */
fun AnalyticsService.logLogin(method: String) = logEvent(
    AnalyticsEvents.LOGIN,
    mapOf(AnalyticsParams.METHOD to method)
)

fun AnalyticsService.logSignUp(method: String) = logEvent(
    AnalyticsEvents.SIGN_UP,
    mapOf(AnalyticsParams.METHOD to method)
)

fun AnalyticsService.logSignInFailed(method: String, errorType: String) = logEvent(
    AnalyticsEvents.SIGN_IN_FAILED,
    mapOf(
        AnalyticsParams.METHOD to method,
        AnalyticsParams.ERROR_TYPE to errorType
    )
)

fun AnalyticsService.logAnonymousUpgraded(method: String) = logEvent(
    AnalyticsEvents.ANONYMOUS_UPGRADED,
    mapOf(AnalyticsParams.METHOD to method)
)

/**
 * [method] is the deleted account's provider, read *before* the delete - afterwards there is no
 * user left and [com.nomi.app.core.analytics.authMethodValue] reports `signed_out`.
 */
fun AnalyticsService.logAccountDeleted(method: String) = logEvent(
    AnalyticsEvents.ACCOUNT_DELETED,
    mapOf(AnalyticsParams.METHOD to method)
)

fun AnalyticsService.logAccountDeleteFailed(method: String, errorType: String) = logEvent(
    AnalyticsEvents.ACCOUNT_DELETE_FAILED,
    mapOf(
        AnalyticsParams.METHOD to method,
        AnalyticsParams.ERROR_TYPE to errorType
    )
)

// --- Retention ---------------------------------------------------------------------------------

fun AnalyticsService.logNotificationPermissionResult(granted: Boolean) = logEvent(
    AnalyticsEvents.NOTIFICATION_PERMISSION_RESULT,
    mapOf(AnalyticsParams.GRANTED to granted)
)

/** [mode] is `auto` for the fixed 10:00/19:00/21:00 slots, `custom` for a single chosen time. */
fun AnalyticsService.logReminderSettingsChanged(
    enabled: Boolean,
    mode: String,
    reminderMinutesOfDay: Int
) = logEvent(
    AnalyticsEvents.REMINDER_SETTINGS_CHANGED,
    mapOf(
        AnalyticsParams.ENABLED to enabled,
        AnalyticsParams.MODE to mode,
        AnalyticsParams.TIME_BUCKET to AnalyticsBuckets.timeOfDay(reminderMinutesOfDay)
    )
)

fun AnalyticsService.logNotificationOpened(kind: ReminderMessageKind) = logEvent(
    AnalyticsEvents.NOTIFICATION_OPENED,
    mapOf(AnalyticsParams.MESSAGE_KIND to kind.analyticsValue())
)

fun AnalyticsService.logStreakFreezeUsed(streakDays: Int) = logEvent(
    AnalyticsEvents.STREAK_FREEZE_USED,
    mapOf(AnalyticsParams.STREAK_DAYS to streakDays.toLong())
)

// --- Settings ------------------------------------------------------------------------------------

/**
 * Every user-facing preference funnels through this one event so the taxonomy stays small; the
 * knob is identified by [settingName] and the chosen option by [newValue].
 */
fun AnalyticsService.logSettingChanged(settingName: String, newValue: String) = logEvent(
    AnalyticsEvents.SETTING_CHANGED,
    mapOf(
        AnalyticsParams.SETTING_NAME to settingName,
        AnalyticsParams.NEW_VALUE to newValue
    )
)

fun AnalyticsService.logStatisticsRangeChanged(range: String) = logEvent(
    AnalyticsEvents.STATISTICS_RANGE_CHANGED,
    mapOf(AnalyticsParams.RANGE to range)
)

private fun deckScope(isAllDecks: Boolean): String =
    if (isAllDecks) AnalyticsParams.SCOPE_ALL else AnalyticsParams.SCOPE_SINGLE
