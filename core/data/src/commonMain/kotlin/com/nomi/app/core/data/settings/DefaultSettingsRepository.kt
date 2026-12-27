package com.nomi.app.core.data.settings

import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.review.ReviewPromptPolicy
import com.nomi.app.core.model.AppLanguage
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Typed access to user preferences on top of [AppSettings].
 * The theme is exposed reactively so the whole UI can follow changes.
 */
class DefaultSettingsRepository(private val settings: AppSettings) : SettingsRepository {

    private val _theme = MutableStateFlow(readTheme())
    override val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private fun readTheme(): AppTheme = AppTheme.entries.find {
        it.name == settings.getString(AppSettingsKeys.KEY_THEME, AppTheme.System.name)
    } ?: AppTheme.System

    override fun setTheme(theme: AppTheme) {
        settings.setString(AppSettingsKeys.KEY_THEME, theme.name)
        _theme.value = theme
    }

    private val _appLanguage = MutableStateFlow(
        AppLanguage.fromCode(
            settings.getString(AppSettingsKeys.KEY_APP_LANGUAGE, AppLanguage.Default.code)
        )
    )
    override val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    override fun setAppLanguage(language: AppLanguage) {
        settings.setString(AppSettingsKeys.KEY_APP_LANGUAGE, language.code)
        _appLanguage.value = language
    }

    override var onboardingCompleted: Boolean
        get() = settings.getBoolean(AppSettingsKeys.KEY_ONBOARDING_COMPLETED, false)
        set(value) = settings.setBoolean(AppSettingsKeys.KEY_ONBOARDING_COMPLETED, value)

    override var learningLanguage: Language
        get() = Language.all.find {
            it.code == settings.getString(AppSettingsKeys.KEY_LEARNING_LANGUAGE, Language.English.code)
        } ?: Language.English
        set(value) = settings.setString(AppSettingsKeys.KEY_LEARNING_LANGUAGE, value.code)

    override var nativeLanguage: Language
        get() = Language.all.find {
            it.code == settings.getString(AppSettingsKeys.KEY_NATIVE_LANGUAGE, Language.Ukrainian.code)
        } ?: Language.Ukrainian
        set(value) = settings.setString(AppSettingsKeys.KEY_NATIVE_LANGUAGE, value.code)

    override var level: LanguageLevel
        get() = LanguageLevel.entries.find {
            it.name == settings.getString(AppSettingsKeys.KEY_LEVEL, LanguageLevel.B1.name)
        } ?: LanguageLevel.B1
        set(value) = settings.setString(AppSettingsKeys.KEY_LEVEL, value.name)

    override var dailyTarget: Int
        get() = settings.getInt(AppSettingsKeys.KEY_DAILY_TARGET, 40)
        set(value) = settings.setInt(AppSettingsKeys.KEY_DAILY_TARGET, value)

    override var interests: Set<Interest>
        get() = settings.getString(AppSettingsKeys.KEY_INTERESTS, "")
            .split(',')
            .mapNotNull { name -> Interest.entries.find { it.name == name } }
            .toSet()
        set(value) = settings.setString(
            AppSettingsKeys.KEY_INTERESTS,
            value.joinToString(",") { it.name },
        )

    override var remindersEnabled: Boolean
        get() = settings.getBoolean(AppSettingsKeys.KEY_REMINDERS_ENABLED, true)
        set(value) = settings.setBoolean(AppSettingsKeys.KEY_REMINDERS_ENABLED, value)

    override var autoRemindersEnabled: Boolean
        get() = settings.getBoolean(AppSettingsKeys.KEY_AUTO_REMINDERS, true)
        set(value) = settings.setBoolean(AppSettingsKeys.KEY_AUTO_REMINDERS, value)

    override var reminderTimeMinutes: Int
        get() = settings.getInt(AppSettingsKeys.KEY_REMINDER_TIME_MINUTES, 17 * 60)
        set(value) = settings.setInt(AppSettingsKeys.KEY_REMINDER_TIME_MINUTES, value)

    override var notificationPromptShown: Boolean
        get() = settings.getBoolean(AppSettingsKeys.KEY_NOTIFICATION_PROMPT_SHOWN, false)
        set(value) = settings.setBoolean(AppSettingsKeys.KEY_NOTIFICATION_PROMPT_SHOWN, value)

    override var streakFreezesAvailable: Int
        get() = settings.getInt(AppSettingsKeys.KEY_STREAK_FREEZES_AVAILABLE, 2)
        set(value) = settings.setInt(AppSettingsKeys.KEY_STREAK_FREEZES_AVAILABLE, value)

    override var streakFrozenEpochDays: Set<Long>
        get() = settings.getString(AppSettingsKeys.KEY_STREAK_FROZEN_DAYS, "")
            .split(',')
            .mapNotNull { it.toLongOrNull() }
            .toSet()
        set(value) = settings.setString(
            AppSettingsKeys.KEY_STREAK_FROZEN_DAYS,
            value.joinToString(",")
        )

    override var streakFreezeLastEarned: Int
        get() = settings.getInt(AppSettingsKeys.KEY_STREAK_FREEZE_LAST_EARNED, 0)
        set(value) = settings.setInt(AppSettingsKeys.KEY_STREAK_FREEZE_LAST_EARNED, value)

    override var reviewSuccessCount: Int
        get() = settings.getInt(AppSettingsKeys.KEY_REVIEW_SUCCESS_COUNT, 0)
        set(value) = settings.setInt(AppSettingsKeys.KEY_REVIEW_SUCCESS_COUNT, value)

    override var reviewAskCount: Int
        get() = settings.getInt(AppSettingsKeys.KEY_REVIEW_ASK_COUNT, 0)
        set(value) = settings.setInt(AppSettingsKeys.KEY_REVIEW_ASK_COUNT, value)

    override var reviewLastAskedEpochDay: Long
        get() = settings.getLong(
            AppSettingsKeys.KEY_REVIEW_LAST_ASKED_DAY,
            ReviewPromptPolicy.NEVER_ASKED
        )
        set(value) = settings.setLong(AppSettingsKeys.KEY_REVIEW_LAST_ASKED_DAY, value)

    override var learningMode: LearningMode
        get() = LearningMode.entries.find {
            it.name == settings.getString(AppSettingsKeys.KEY_LEARNING_MODE, LearningMode.Simple.name)
        } ?: LearningMode.Simple
        set(value) = settings.setString(AppSettingsKeys.KEY_LEARNING_MODE, value.name)

    override fun resetForAccountDeletion() {
        AppSettingsKeys.ALL
            .filterNot { it in AppSettingsKeys.PRESERVED_ON_ACCOUNT_DELETE }
            .forEach(settings::remove)
        _theme.value = readTheme()
    }
}
