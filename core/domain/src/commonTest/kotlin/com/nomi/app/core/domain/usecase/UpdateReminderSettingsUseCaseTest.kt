package com.nomi.app.core.domain.usecase

import com.nomi.app.core.testing.CountingReminderRefresher
import com.nomi.app.core.testing.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateReminderSettingsUseCaseTest {
    private val settings = FakeSettingsRepository()
    private val reminders = CountingReminderRefresher()
    private val useCase = UpdateReminderSettingsUseCase(settings, reminders)

    @Test
    fun dailyTargetIsStoredAndRemindersArePlannedAgain() = runTest {
        useCase.setDailyTarget(60)

        assertEquals(60, settings.dailyTarget)
        assertEquals(1, reminders.refreshCount)
    }

    @Test
    fun scheduleStoresBothSwitchesWithOneReplan() = runTest {
        useCase.setSchedule(enabled = true, automatic = false)

        assertTrue(settings.remindersEnabled)
        assertFalse(settings.autoRemindersEnabled)
        assertEquals(1, reminders.refreshCount)
    }

    @Test
    fun customTimeIsStoredAndRemindersArePlannedAgain() = runTest {
        useCase.setCustomTime(8 * 60 + 30)

        assertEquals(8 * 60 + 30, settings.reminderTimeMinutes)
        assertEquals(1, reminders.refreshCount)
    }
}
