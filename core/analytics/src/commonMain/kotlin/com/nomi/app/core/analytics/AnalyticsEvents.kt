package com.nomi.app.core.analytics

/**
 * Every event name the app reports. Centralised so a typo can't silently create a second,
 * near-identical event name in GA4 — once a bad name is recorded it cannot be deleted, only
 * ignored, so the constant is the only sanctioned way to name an event.
 *
 * Naming rules being followed here (GA4 limits): snake_case, at most 40 characters, and never the
 * reserved `firebase_` / `google_` / `ga_` prefixes. Where GA4 defines a recommended event with
 * the same meaning ([LOGIN], [SIGN_UP], [TUTORIAL_BEGIN], [TUTORIAL_COMPLETE]) its name is reused,
 * because that is what unlocks the prebuilt reports.
 */
object AnalyticsEvents {

    // --- Deck & card management ------------------------------------------------------------

    /** A creation method was picked, before any work happens — the top of the creation funnel. */
    const val DECK_CREATION_STARTED = "deck_creation_started"
    const val DECK_CREATED = "deck_created"
    const val DECK_CREATION_FAILED = "deck_creation_failed"

    /** Cards actually landed in a deck; carries the added/skipped split from `ImportResult`. */
    const val CARDS_GENERATED = "cards_generated"

    /** A non-manual method was tapped while offline and refused — demand the product discards. */
    const val IMPORT_BLOCKED_OFFLINE = "import_blocked_offline"

    const val CARD_ADDED_MANUALLY = "card_added_manually"
    const val CARD_EDITED = "card_edited"
    const val CARD_DELETED = "card_deleted"
    const val CARDS_REMOVED = "cards_removed"
    const val DECK_EDITED = "deck_edited"
    const val DECK_DELETED = "deck_deleted"
    const val DECK_ARCHIVED = "deck_archived"
    const val DECK_UNARCHIVED = "deck_unarchived"
    const val DECK_SORT_CHANGED = "deck_sort_changed"

    /** A word's status was set by hand from the deck's word list, outside a study session. */
    const val CARD_STATUS_CHANGED = "card_status_changed"

    /** Learning progress wiped for one deck; review history is kept, so statistics survive. */
    const val DECK_PROGRESS_RESET = "deck_progress_reset"

    /** Learning progress wiped for every deck at once, from Settings. */
    const val ALL_PROGRESS_RESET = "all_progress_reset"

    // --- Study & practice -------------------------------------------------------------------

    const val STUDY_SESSION_STARTED = "study_session_started"
    const val STUDY_STAGE_COMPLETED = "study_stage_completed"
    const val STUDY_SESSION_COMPLETED = "study_session_completed"

    /** Left mid-session; [AnalyticsParams.PROGRESS_PERCENT] is the drop-off point. */
    const val STUDY_SESSION_ABANDONED = "study_session_abandoned"
    const val STUDY_CONTINUED_REMAINING = "study_continued_remaining"

    const val PRACTICE_STARTED = "practice_started"
    const val PRACTICE_COMPLETED = "practice_completed"

    const val LEARNING_MODE_CHANGED = "learning_mode_changed"
    const val TTS_PLAYED = "tts_played"
    const val DAILY_GOAL_REACHED = "daily_goal_reached"

    // --- AI generation & content import -----------------------------------------------------

    const val AI_GENERATION_REQUESTED = "ai_generation_requested"
    const val AI_GENERATION_SUCCEEDED = "ai_generation_succeeded"
    const val AI_GENERATION_FAILED = "ai_generation_failed"

    const val CONTENT_IMPORT_STARTED = "content_import_started"
    const val CONTENT_IMPORT_SUCCEEDED = "content_import_succeeded"
    const val CONTENT_IMPORT_FAILED = "content_import_failed"
    const val OCR_SCAN_COMPLETED = "ocr_scan_completed"

    // --- Onboarding & auth ------------------------------------------------------------------

    /** GA4 recommended event. */
    const val TUTORIAL_BEGIN = "tutorial_begin"
    const val ONBOARDING_STEP_COMPLETED = "onboarding_step_completed"

    /** GA4 recommended event. */
    const val TUTORIAL_COMPLETE = "tutorial_complete"

    /** The interest-driven starter decks generated at the end of onboarding. */
    const val STARTER_DECKS_GENERATED = "starter_decks_generated"

    /** GA4 recommended event. */
    const val LOGIN = "login"

    /** GA4 recommended event. */
    const val SIGN_UP = "sign_up"
    const val SIGN_IN_FAILED = "sign_in_failed"
    const val ANONYMOUS_UPGRADED = "anonymous_upgraded"
    const val SIGN_OUT = "sign_out"

    /** The learner deleted their own account in-app (App Store guideline 5.1.1(v)). */
    const val ACCOUNT_DELETED = "account_deleted"
    const val ACCOUNT_DELETE_FAILED = "account_delete_failed"

    // --- Retention --------------------------------------------------------------------------

    const val NOTIFICATION_PERMISSION_PROMPTED = "notification_permission_prompted"
    const val NOTIFICATION_PERMISSION_RESULT = "notification_permission_result"
    const val REMINDER_SETTINGS_CHANGED = "reminder_settings_changed"
    const val NOTIFICATION_OPENED = "notification_opened"
    const val STREAK_FREEZE_USED = "streak_freeze_used"

    // No streak_broken event: nothing persists the previous streak, so detecting the drop would
    // mean adding a stored value purely for reporting. The same question is answerable from the
    // streak_bucket user property's distribution over time.
    /**
     * The store review sheet was requested. There is no matching "accepted" event: neither Play
     * In-App Review nor StoreKit reports whether the sheet appeared or what the learner did.
     */
    const val REVIEW_PROMPT_SHOWN = "review_prompt_shown"

    // No widget event: WidgetUpdater.refresh() runs after every single review, so counting it
    // would measure study volume under a misleading name rather than widget usage. Real widget
    // engagement needs a signal from the widget process itself, which neither platform sends today.

    // --- Settings & informational screens ---------------------------------------------------

    /** One event for every toggle in the app; the knob is named by [AnalyticsParams.SETTING_NAME]. */
    const val SETTING_CHANGED = "setting_changed"
    const val HELP_EMAIL_OPENED = "help_email_opened"

    // No user_guide_opened / privacy_opened: both are routes, so screen_view already counts them.
    // About is a dialog and Help leaves the app entirely, which is why those two need events.
    const val ABOUT_OPENED = "about_opened"
    const val STATISTICS_RANGE_CHANGED = "statistics_range_changed"
    const val STREAK_PILL_TAPPED = "streak_pill_tapped"
}

/**
 * Every event parameter and user-property name. Each one that should be visible in GA4 reports
 * must additionally be registered as a custom dimension in the GA4 console — unregistered
 * parameters are collected but only ever appear in DebugView and Realtime.
 */
object AnalyticsParams {

    // --- Deck & card ------------------------------------------------------------------------

    /** `DeckCreationMethod` lowercased: manual, photo, text, file, url, youtube, pdf, ai. */
    const val CREATION_METHOD = "creation_method"

    /**
     * [ORIGIN_USER] or [ORIGIN_ONBOARDING]. Onboarding generates one AI deck per chosen interest,
     * so without this split every new user inflates the "AI is the most popular method" figure by
     * up to ten decks they never asked for. Method-demand reports must filter on [ORIGIN_USER].
     */
    const val ORIGIN = "origin"
    const val ENTRY_POINT = "entry_point"
    const val CARD_COUNT = "card_count"
    const val IS_FIRST_DECK = "is_first_deck"
    const val ADDED = "added"
    const val SKIPPED = "skipped"
    const val COUNT = "count"
    const val TRIGGER = "trigger"
    const val SORT_ORDER = "sort_order"
    const val STATUS_FROM = "status_from"
    const val STATUS_TO = "status_to"

    // --- Study & practice -------------------------------------------------------------------

    /** [SCOPE_ALL] when studying every deck at once, [SCOPE_SINGLE] for one deck. */
    const val DECK_SCOPE = "deck_scope"
    const val LEARNING_MODE = "learning_mode"
    const val CARDS_DUE = "cards_due"
    const val STAGE = "stage"
    const val CARDS_REVIEWED = "cards_reviewed"
    const val CORRECT_COUNT = "correct_count"
    const val DURATION_SEC = "duration_sec"
    const val COMPLETION_TYPE = "completion_type"

    /** Whether the learner mostly swiped or mostly tapped the rating buttons. */
    const val PRIMARY_INPUT = "primary_input"
    const val PROGRESS_PERCENT = "progress_percent"
    const val PRACTICE_MODE = "practice_mode"
    const val ACCURACY_BUCKET = "accuracy_bucket"
    const val MODE_FROM = "mode_from"
    const val MODE_TO = "mode_to"
    const val SCOPE = "scope"
    const val SCREEN = "screen"
    const val DAILY_TARGET = "daily_target"
    const val STREAK_DAYS = "streak_days"

    // --- AI & import ------------------------------------------------------------------------

    const val REQUESTED_COUNT = "requested_count"
    const val GENERATED_COUNT = "generated_count"
    const val DURATION_MS = "duration_ms"
    const val SOURCE = "source"
    const val CHAR_COUNT_BUCKET = "char_count_bucket"
    const val WORDS_DETECTED = "words_detected"

    /** Mirrors the `ContentImportError` entries, so failure reasons stay the product's own vocabulary. */
    const val ERROR_TYPE = "error_type"

    // --- Onboarding & auth ------------------------------------------------------------------

    const val STEP = "step"
    const val LEARNING_LANGUAGE = "learning_language"
    const val NATIVE_LANGUAGE = "native_language"
    const val LANGUAGE_LEVEL = "language_level"
    const val INTERESTS_COUNT = "interests_count"
    const val DECK_COUNT = "deck_count"
    const val FAILED_COUNT = "failed_count"
    const val METHOD = "method"

    // --- Retention & settings ---------------------------------------------------------------

    const val GRANTED = "granted"
    const val ENABLED = "enabled"
    const val MODE = "mode"
    const val TIME_BUCKET = "time_bucket"
    const val MESSAGE_KIND = "message_kind"
    const val SETTING_NAME = "setting_name"
    const val NEW_VALUE = "new_value"
    const val RANGE = "range"

    // --- Shared parameter values ------------------------------------------------------------

    const val ORIGIN_USER = "user"
    const val ORIGIN_ONBOARDING = "onboarding"
    const val SCOPE_ALL = "all"
    const val SCOPE_SINGLE = "single"
}

/**
 * User-scoped properties. GA4 allows 25 per project, names up to 24 characters and values up to
 * 36; numeric facts are bucketed by [AnalyticsBuckets] because user properties are string-only and
 * raw counts would explode the cardinality without telling us anything extra.
 */
object AnalyticsUserProps {
    const val LEARNING_LANGUAGE = "learning_language"
    const val NATIVE_LANGUAGE = "native_language"
    const val LANGUAGE_LEVEL = "language_level"
    const val LEARNING_MODE = "learning_mode"
    const val DAILY_TARGET_BUCKET = "daily_target_bucket"
    const val INTERESTS_COUNT = "interests_count"
    const val APP_THEME = "app_theme"
    const val APP_LANGUAGE = "app_language"
    const val REMINDERS_ENABLED = "reminders_enabled"
    const val REMINDER_MODE = "reminder_mode"
    const val DECK_COUNT_BUCKET = "deck_count_bucket"
    const val CARD_COUNT_BUCKET = "card_count_bucket"
    const val STREAK_BUCKET = "streak_bucket"
    const val AUTH_METHOD = "auth_method"
}
