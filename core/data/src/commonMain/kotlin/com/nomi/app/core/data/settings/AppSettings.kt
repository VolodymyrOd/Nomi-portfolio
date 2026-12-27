package com.nomi.app.core.data.settings

/**
 * Raw multiplatform key-value storage (SharedPreferences / NSUserDefaults).
 * Prefer [SettingsRepository] for typed access.
 */
object AppSettingsKeys {
    const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    const val KEY_THEME = "theme"
    const val KEY_APP_LANGUAGE = "app_language"
    const val KEY_LEARNING_LANGUAGE = "learning_language"
    const val KEY_NATIVE_LANGUAGE = "native_language"
    const val KEY_LEVEL = "level"
    const val KEY_DAILY_TARGET = "daily_target"
    const val KEY_INTERESTS = "interests"
    const val KEY_REMINDERS_ENABLED = "reminders_enabled"
    const val KEY_AUTO_REMINDERS = "auto_reminders_enabled"
    const val KEY_REMINDER_TIME_MINUTES = "reminder_time_minutes"
    const val KEY_NOTIFICATION_PROMPT_SHOWN = "notification_prompt_shown"
    const val KEY_STREAK_FREEZES_AVAILABLE = "streak_freezes_available"
    const val KEY_STREAK_FROZEN_DAYS = "streak_frozen_days"
    const val KEY_STREAK_FREEZE_LAST_EARNED = "streak_freeze_last_earned"
    const val KEY_LEARNING_MODE = "learning_mode"
    const val KEY_REVIEW_SUCCESS_COUNT = "review_success_count"
    const val KEY_REVIEW_ASK_COUNT = "review_ask_count"
    const val KEY_REVIEW_LAST_ASKED_DAY = "review_last_asked_epoch_day"

    /**
     * Every key this app owns.
     *
     * The list, not the storage, is what account deletion erases: on iOS these live in
     * `NSUserDefaults.standard`, shared with the rest of the process and with anything the system
     * writes there, so a blanket wipe is not ours to perform.
     *
     * Add every new key here - [com.nomi.app.core.settings.SettingsRepository.resetForAccountDeletion]
     * silently leaves behind anything missing from this list.
     */
    val ALL: List<String> = listOf(
        KEY_ONBOARDING_COMPLETED, KEY_THEME, KEY_APP_LANGUAGE, KEY_LEARNING_LANGUAGE,
        KEY_NATIVE_LANGUAGE, KEY_LEVEL, KEY_DAILY_TARGET, KEY_INTERESTS,
        KEY_REMINDERS_ENABLED, KEY_AUTO_REMINDERS, KEY_REMINDER_TIME_MINUTES,
        KEY_NOTIFICATION_PROMPT_SHOWN, KEY_STREAK_FREEZES_AVAILABLE, KEY_STREAK_FROZEN_DAYS,
        KEY_STREAK_FREEZE_LAST_EARNED, KEY_LEARNING_MODE, KEY_REVIEW_SUCCESS_COUNT,
        KEY_REVIEW_ASK_COUNT, KEY_REVIEW_LAST_ASKED_DAY
    )

    /**
     * Device preferences rather than account data, so they survive deletion. Resetting
     * [KEY_APP_LANGUAGE] would flip the UI to English mid-flow - `App.kt` rebuilds the whole tree
     * on `key(appLanguage)` - leaving the learner watching the confirmation they just gave change
     * language. Theme is the same argument in visual form.
     */
    val PRESERVED_ON_ACCOUNT_DELETE: Set<String> = setOf(KEY_THEME, KEY_APP_LANGUAGE)
}

expect class AppSettings {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun setBoolean(key: String, value: Boolean)
    fun getString(key: String, defaultValue: String): String
    fun setString(key: String, value: String)
    fun getInt(key: String, defaultValue: Int): Int
    fun setInt(key: String, value: Int)
    fun getLong(key: String, defaultValue: Long): Long
    fun setLong(key: String, value: Long)

    /** Drops a single key so its typed accessor falls back to its declared default. */
    fun remove(key: String)
}
