package com.nomi.app.core.domain.usecase

import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.repository.SettingsRepository

/**
 * Changes the settings today's reminder plan is computed from. Every one of them has to be
 * followed by a re-plan, otherwise the notifications already scheduled keep describing the
 * old settings until the next app start.
 */
class UpdateReminderSettingsUseCase(
    private val settings: SettingsRepository,
    private val reminders: ReminderRefresher
) {
    /** The daily target moves the "is a reminder still deserved today?" threshold. */
    suspend fun setDailyTarget(cardsPerDay: Int) {
        settings.dailyTarget = cardsPerDay
        reminders.refresh()
    }

    /**
     * [enabled] off means nothing is scheduled at all. [automatic] picks between the fixed
     * three-a-day schedule and the single reminder at the learner's own time.
     */
    suspend fun setSchedule(enabled: Boolean, automatic: Boolean) {
        settings.remindersEnabled = enabled
        settings.autoRemindersEnabled = automatic
        reminders.refresh()
    }

    suspend fun setCustomTime(minutesOfDay: Int) {
        settings.reminderTimeMinutes = minutesOfDay
        reminders.refresh()
    }
}
