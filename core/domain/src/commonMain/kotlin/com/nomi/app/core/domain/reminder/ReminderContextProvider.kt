package com.nomi.app.core.domain.reminder

import com.nomi.app.core.domain.reminder.ReminderContext
import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.statistics.StatisticsCalculator
import com.nomi.app.core.domain.statistics.StreakFreezeManager
import kotlinx.datetime.TimeZone

/**
 * Gathers the live numbers a smart reminder is built from. Reuses the streak-freeze
 * sync so the streak quoted in a notification always matches the one in the app.
 */
class ReminderContextProvider(
    private val srsRepository: SrsRepository,
    private val streakFreezeManager: StreakFreezeManager,
    private val settings: SettingsRepository
) {
    suspend fun context(now: Long, timeZone: TimeZone): ReminderContext {
        val startOfDay = ReminderPlanner.startOfDayMillis(now, timeZone)
        val logs = srsRepository.getReviewLogsSince(now - STREAK_HISTORY_DAYS * DAY_MILLIS)
        val freeze = streakFreezeManager.sync(logs, now, timeZone)
        return ReminderContext(
            reviewsToday = srsRepository.countReviewsSince(startOfDay),
            dueCount = srsRepository.countDueBefore(
                ReminderPlanner.startOfNextDayMillis(now, timeZone)
            ),
            streakDays = StatisticsCalculator.streakDays(logs, now, timeZone, freeze.frozenDays),
            dailyTarget = settings.dailyTarget
        )
    }

    private companion object {
        const val STREAK_HISTORY_DAYS = 365L
        const val DAY_MILLIS = 86_400_000L
    }
}
