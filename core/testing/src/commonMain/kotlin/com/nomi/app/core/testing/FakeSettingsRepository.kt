package com.nomi.app.core.testing

import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.AppLanguage
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory settings starting from the same defaults as a fresh install. */
class FakeSettingsRepository : SettingsRepository {
    private val _theme = MutableStateFlow(AppTheme.System)
    override val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    override fun setTheme(theme: AppTheme) {
        _theme.value = theme
    }

    private val _appLanguage = MutableStateFlow(AppLanguage.Default)
    override val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    override fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
    }

    override var onboardingCompleted: Boolean = false
    override var learningLanguage: Language = Language.English
    override var nativeLanguage: Language = Language.Ukrainian
    override var level: LanguageLevel = LanguageLevel.B1
    override var dailyTarget: Int = 40
    override var interests: Set<Interest> = emptySet()
    override var remindersEnabled: Boolean = true
    override var autoRemindersEnabled: Boolean = true
    override var reminderTimeMinutes: Int = 17 * 60
    override var notificationPromptShown: Boolean = false
    override var streakFreezesAvailable: Int = 2
    override var streakFrozenEpochDays: Set<Long> = emptySet()
    override var streakFreezeLastEarned: Int = 0
    override var reviewSuccessCount: Int = 0
    override var reviewAskCount: Int = 0
    override var reviewLastAskedEpochDay: Long = -1
    override var learningMode: LearningMode = LearningMode.Simple

    var resetForAccountDeletionCount = 0
        private set

    override fun resetForAccountDeletion() {
        resetForAccountDeletionCount++
    }
}
