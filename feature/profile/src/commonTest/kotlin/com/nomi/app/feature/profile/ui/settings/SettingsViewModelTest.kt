package com.nomi.app.feature.profile.ui.settings

import com.nomi.app.core.domain.usecase.ResetProgressUseCase
import com.nomi.app.core.domain.usecase.UpdateReminderSettingsUseCase
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.testing.CountingReminderRefresher
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSettingsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val settings = FakeSettingsRepository()
    private val reminders = CountingReminderRefresher()
    private val analytics = RecordingAnalyticsService()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            settings = settings,
            updateReminderSettings = UpdateReminderSettingsUseCase(settings, reminders),
            resetProgress = ResetProgressUseCase(FakeDeckRepository(), CountingWidgetRefresher()),
            reminders = reminders,
            analytics = analytics
        )
        // uiState is shared WhileSubscribed, so it only follows changes while collected.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun turningCustomReminderOnSwitchesAutomaticOffAndAsksForPermission() = runTest {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.automaticRemindersOn)

        viewModel.onAction(SettingsAction.CustomReminderToggled(on = true))

        val state = viewModel.uiState.value
        assertTrue(state.customReminderOn)
        assertFalse(state.automaticRemindersOn)
        assertTrue(settings.remindersEnabled)
        assertFalse(settings.autoRemindersEnabled)
        assertEquals(SettingsEffect.RequestNotificationPermission, viewModel.effects.first())
        assertEquals(1, reminders.refreshCount)
    }

    @Test
    fun turningTheActiveSwitchOffLeavesNoReminders() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.AutomaticRemindersToggled(on = false))

        val state = viewModel.uiState.value
        assertFalse(state.automaticRemindersOn)
        assertFalse(state.customReminderOn)
        assertFalse(settings.remindersEnabled)
    }

    @Test
    fun dailyTargetMovesInStepsAndStopsAtItsBounds() = runTest {
        settings.dailyTarget = 90
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.DailyTargetIncreased)
        viewModel.onAction(SettingsAction.DailyTargetIncreased)

        assertEquals(100, viewModel.uiState.value.dailyTarget)
        assertEquals(100, settings.dailyTarget)
        // The second tap changed nothing, so it is neither stored nor reported again.
        assertEquals(1, reminders.refreshCount)
        assertEquals(1, analytics.events.size)
    }

    @Test
    fun pickingTheCurrentLearningModeReportsNothing() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.LearningModeSelected(LearningMode.Simple))
        assertTrue(analytics.events.isEmpty())

        viewModel.onAction(SettingsAction.LearningModeSelected(LearningMode.Hard))
        assertEquals(LearningMode.Hard, settings.learningMode)
        assertEquals(LearningMode.Hard, viewModel.uiState.value.learningMode)
        assertEquals(1, analytics.events.size)
    }

    @Test
    fun themeFollowsTheRepository() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.ThemeSelected(AppTheme.Dark))

        assertEquals(AppTheme.Dark, settings.theme.value)
        assertEquals(AppTheme.Dark, viewModel.uiState.value.theme)
    }

    @Test
    fun refusedPermissionIsShownAndDoesNotReplanReminders() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.NotificationPermissionResult(granted = false))

        assertTrue(viewModel.uiState.value.notificationsBlocked)
        assertEquals(0, reminders.refreshCount)
    }
}
