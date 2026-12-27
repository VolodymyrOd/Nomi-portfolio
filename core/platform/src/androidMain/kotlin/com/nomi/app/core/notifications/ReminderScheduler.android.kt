package com.nomi.app.core.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.repository.SettingsRepository
import kotlinx.datetime.TimeZone
import java.util.concurrent.TimeUnit

/**
 * WorkManager-based reminders. Each active slot gets one unique one-time work
 * request delayed until its next occurrence; [ReminderWorker] decides at run time
 * whether the daily target is still unmet and re-arms the schedule, so work
 * self-chains day to day. The target check therefore lives in the worker, not here.
 *
 * WorkManager persists enqueued work across reboots and app updates, so no boot
 * receiver is needed. The trade-off vs. exact alarms: delivery is not to-the-minute
 * (the OS batches work, and Doze can defer it to the next maintenance window),
 * which is acceptable for a study nudge.
 */
actual class ReminderScheduler(
    private val context: Context,
    private val settings: SettingsRepository
) {
    actual suspend fun refresh() {
        NotificationChannels.ensureCreated(context)
        val workManager = WorkManager.getInstance(context)
        val now = currentTimeMillis()
        val timeZone = TimeZone.currentSystemDefault()
        val activeSlots = ReminderPlanner.activeSlots(
            settings.remindersEnabled, settings.autoRemindersEnabled, settings.reminderTimeMinutes
        )
        // Drop work for slots that are no longer active (stale after a settings change);
        // active slots are refreshed in place via REPLACE below.
        ReminderPlanner.ALL_SLOT_IDS
            .filter { slotId -> activeSlots.none { it.id == slotId } }
            .forEach { slotId -> workManager.cancelUniqueWork(uniqueWorkName(slotId)) }
        activeSlots.forEach { slot ->
            val delayMillis = ReminderPlanner.nextOccurrenceMillis(slot, now, timeZone) - now
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(ReminderWorker.KEY_SLOT_ID to slot.id))
                .build()
            workManager.enqueueUniqueWork(
                uniqueWorkName(slot.id), ExistingWorkPolicy.REPLACE, request
            )
        }
    }

    actual suspend fun cancelAll() {
        val workManager = WorkManager.getInstance(context)
        ReminderPlanner.ALL_SLOT_IDS.forEach { slotId ->
            workManager.cancelUniqueWork(uniqueWorkName(slotId))
        }
    }

    private fun uniqueWorkName(slotId: Int) = "reminder_slot_$slotId"
}
