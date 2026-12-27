package com.nomi.app.feature.profile.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsValue
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logLearningModeChanged
import com.nomi.app.core.analytics.logReminderSettingsChanged
import com.nomi.app.core.analytics.logSettingChanged
import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.usecase.ResetProgressUseCase
import com.nomi.app.core.domain.usecase.UpdateReminderSettingsUseCase
import com.nomi.app.core.model.AppLanguage
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val theme: AppTheme = AppTheme.System,
    val appLanguage: AppLanguage = AppLanguage.Default,
    /** Only the default stamped onto NEWLY created decks; existing decks keep their own. */
    val learningMode: LearningMode = LearningMode.Simple,
    val dailyTarget: Int = 40,
    val remindersEnabled: Boolean = true,
    val autoReminders: Boolean = true,
    val reminderTimeMinutes: Int = 0,
    /** The system refused the notification permission, so reminders can't be delivered. */
    val notificationsBlocked: Boolean = false
) {
    // The two switches are independent on/off controls that share the same two stored bits,
    // so they stay mutually exclusive while both can be off (which means "no reminders" -
    // there is no separate master switch).
    val automaticRemindersOn: Boolean get() = remindersEnabled && autoReminders
    val customReminderOn: Boolean get() = remindersEnabled && !autoReminders
}

sealed interface SettingsAction {
    data class ThemeSelected(val theme: AppTheme) : SettingsAction
    data class AppLanguageSelected(val language: AppLanguage) : SettingsAction
    data class LearningModeSelected(val mode: LearningMode) : SettingsAction
    data object DailyTargetIncreased : SettingsAction
    data object DailyTargetDecreased : SettingsAction
    data class AutomaticRemindersToggled(val on: Boolean) : SettingsAction
    data class CustomReminderToggled(val on: Boolean) : SettingsAction
    data class ReminderTimePicked(val minutesOfDay: Int) : SettingsAction
    data class NotificationPermissionResult(val granted: Boolean) : SettingsAction
    data object ResetProgressConfirmed : SettingsAction
}

sealed interface SettingsEffect {
    /** Reminders were just turned on or re-timed: make sure the system lets them through. */
    data object RequestNotificationPermission : SettingsEffect
    data object ProgressReset : SettingsEffect
}

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val updateReminderSettings: UpdateReminderSettingsUseCase,
    private val resetProgress: ResetProgressUseCase,
    private val reminders: ReminderRefresher,
    private val analytics: AnalyticsService
) : ViewModel() {

    /** The part of the state this screen is the only writer of. */
    private val preferences = MutableStateFlow(
        SettingsUiState(
            theme = settings.theme.value,
            appLanguage = settings.appLanguage.value,
            learningMode = settings.learningMode,
            dailyTarget = settings.dailyTarget,
            remindersEnabled = settings.remindersEnabled,
            autoReminders = settings.autoRemindersEnabled,
            reminderTimeMinutes = settings.reminderTimeMinutes
        )
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences,
        settings.theme,
        settings.appLanguage
    ) { preferences, theme, appLanguage ->
        preferences.copy(theme = theme, appLanguage = appLanguage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), preferences.value)

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ThemeSelected -> selectTheme(action.theme)
            is SettingsAction.AppLanguageSelected -> selectAppLanguage(action.language)
            is SettingsAction.LearningModeSelected -> selectLearningMode(action.mode)
            SettingsAction.DailyTargetIncreased -> changeDailyTarget(+DAILY_TARGET_STEP)
            SettingsAction.DailyTargetDecreased -> changeDailyTarget(-DAILY_TARGET_STEP)
            is SettingsAction.AutomaticRemindersToggled -> toggleReminders(action.on, automatic = true)
            is SettingsAction.CustomReminderToggled -> toggleReminders(action.on, automatic = false)
            is SettingsAction.ReminderTimePicked -> pickReminderTime(action.minutesOfDay)
            is SettingsAction.NotificationPermissionResult -> onPermissionResult(action.granted)
            SettingsAction.ResetProgressConfirmed -> resetAllProgress()
        }
    }

    private fun selectTheme(theme: AppTheme) {
        analytics.logSettingChanged("theme", theme.analyticsValue())
        settings.setTheme(theme)
    }

    private fun selectAppLanguage(language: AppLanguage) {
        if (language == settings.appLanguage.value) return
        analytics.logSettingChanged("app_language", language.code)
        settings.setAppLanguage(language)
    }

    private fun selectLearningMode(mode: LearningMode) {
        val previous = settings.learningMode
        if (mode == previous) return
        analytics.logLearningModeChanged(from = previous, to = mode, scope = "app_default")
        settings.learningMode = mode
        preferences.update { it.copy(learningMode = mode) }
    }

    private fun changeDailyTarget(delta: Int) {
        val current = preferences.value.dailyTarget
        val target = (current + delta).coerceIn(MIN_DAILY_TARGET, MAX_DAILY_TARGET)
        if (target == current) return
        analytics.logSettingChanged("daily_target", target.toString())
        preferences.update { it.copy(dailyTarget = target) }
        viewModelScope.launch { updateReminderSettings.setDailyTarget(target) }
    }

    /**
     * Turning either switch on selects that kind of schedule; turning the one that is on off
     * leaves no reminders at all, since the other one was already off.
     */
    private fun toggleReminders(on: Boolean, automatic: Boolean) {
        val before = preferences.value
        val after = if (on) {
            before.copy(remindersEnabled = true, autoReminders = automatic)
        } else {
            before.copy(remindersEnabled = false)
        }
        applyReminderChange(before, after)
        viewModelScope.launch {
            updateReminderSettings.setSchedule(after.remindersEnabled, after.autoReminders)
        }
        if (on) _effects.trySend(SettingsEffect.RequestNotificationPermission)
    }

    private fun pickReminderTime(minutesOfDay: Int) {
        val before = preferences.value
        val after = before.copy(reminderTimeMinutes = minutesOfDay)
        applyReminderChange(before, after)
        viewModelScope.launch { updateReminderSettings.setCustomTime(minutesOfDay) }
        _effects.trySend(SettingsEffect.RequestNotificationPermission)
    }

    private fun applyReminderChange(before: SettingsUiState, after: SettingsUiState) {
        if (after == before) return
        preferences.value = after
        analytics.logReminderSettingsChanged(
            enabled = after.remindersEnabled,
            mode = if (after.autoReminders) "auto" else "custom",
            reminderMinutesOfDay = after.reminderTimeMinutes
        )
    }

    private fun onPermissionResult(granted: Boolean) {
        preferences.update { it.copy(notificationsBlocked = !granted) }
        if (granted) viewModelScope.launch { reminders.refresh() }
    }

    private fun resetAllProgress() {
        analytics.logEvent(AnalyticsEvents.ALL_PROGRESS_RESET)
        viewModelScope.launch {
            resetProgress.everything()
            _effects.send(SettingsEffect.ProgressReset)
        }
    }

    private companion object {
        const val DAILY_TARGET_STEP = 10
        const val MIN_DAILY_TARGET = 10
        const val MAX_DAILY_TARGET = 100
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
