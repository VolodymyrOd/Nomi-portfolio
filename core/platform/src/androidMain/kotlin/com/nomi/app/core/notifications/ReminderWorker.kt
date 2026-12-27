package com.nomi.app.core.notifications

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.reminder.ReminderContextProvider
import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.reminder.ReminderSlot
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.localization.changeAppLanguage
import com.nomi.app.core.platform.R
import kotlinx.datetime.TimeZone
import org.koin.core.Koin
import org.koin.mp.KoinPlatformTools

/**
 * Runs when a reminder slot comes due. The reminder is only shown if the user is
 * still below the daily target at delivery time; either way the schedule is
 * re-armed so the fired slot rolls over to tomorrow.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Koin is started in NomiApplication.onCreate, which always precedes WorkManager
        // running us in this process; the null-check guards exotic cases like restricted
        // profiles. No retry: a reminder delivered much later than its slot is noise.
        val koin = KoinPlatformTools.defaultContext().getOrNull() ?: return Result.failure()
        val slotId = inputData.getInt(KEY_SLOT_ID, -1)
        handle(koin, slotId)
        return Result.success()
    }

    private suspend fun handle(koin: Koin, slotId: Int) {
        val settings = koin.get<SettingsRepository>()
        // Ignore work from a mode that is no longer active (stale after a settings change).
        val slot = ReminderPlanner
            .activeSlots(
                settings.remindersEnabled, settings.autoRemindersEnabled, settings.reminderTimeMinutes
            )
            .find { it.id == slotId }
        if (slot != null) {
            maybeNotify(slot, settings, koin.get())
        }
        // Re-arms the fired slot for tomorrow. This REPLACEs our own unique work; the
        // notification is already posted by now, so cancelling this run is harmless.
        koin.get<ReminderScheduler>().refresh()
    }

    private suspend fun maybeNotify(
        slot: ReminderSlot,
        settings: SettingsRepository,
        contextProvider: ReminderContextProvider
    ) {
        val context = applicationContext
        val now = currentTimeMillis()
        val timeZone = TimeZone.currentSystemDefault()
        // Slots are already planned outside the quiet window, but Doze can defer work
        // by hours; a nudge that lands at 03:00 is dropped rather than delivered late.
        if (ReminderPlanner.isQuietTime(now, timeZone)) return

        // Live numbers at delivery time: today's reviews, cards due, current streak.
        // They drive both the target check and which message the notification tells.
        val reminderContext = contextProvider.context(now, timeZone)
        if (!ReminderPlanner.shouldNotify(reminderContext.reviewsToday, settings.dailyTarget)) return

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        // A cold worker process still has the system locale; restore the in-app
        // language before resolving strings.
        changeAppLanguage(settings.appLanguage.value.code)
        NotificationChannels.ensureCreated(context)
        val content = ReminderMessages.resolve(reminderContext)

        val contentIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            // The message kind rides along so MainActivity can report which of the three nudges
            // actually brought the learner back. requestCode is the slot id, not a shared 0:
            // otherwise FLAG_UPDATE_CURRENT would let one slot's extras overwrite another's.
            ?.putExtra(ReminderNotificationKeys.KIND, reminderContext.kind.name)
            ?.let {
                PendingIntent.getActivity(
                    context, slot.id, it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

        val channelId =
            if (slot.withSound) NotificationChannels.CHANNEL_REMINDERS
            else NotificationChannels.CHANNEL_REMINDERS_SILENT
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nomi_notification)
            .setLargeIcon(appIcon(context))
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            // Channels only exist on API 26+; these keep pre-26 behavior equivalent.
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .apply { if (slot.withSound) setDefaults(NotificationCompat.DEFAULT_SOUND) else setSilent(true) }
            .build()

        try {
            manager.notify(slot.id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS was revoked between the check and notify; drop it.
        }
    }

    /**
     * The launcher icon, rasterised for use as the notification's large icon. Read from
     * the package manager rather than a resource id so `shared` stays independent of the
     * app module's mipmaps; adaptive icons resolve to their composed form here. Returns
     * null if the icon can't be loaded, which just drops the large icon.
     */
    private fun appIcon(context: Context): Bitmap? = runCatching {
        val size = context.resources.getDimensionPixelSize(
            android.R.dimen.notification_large_icon_width
        )
        context.packageManager.getApplicationIcon(context.packageName).toBitmap(size, size)
    }.getOrNull()

    companion object {
        const val KEY_SLOT_ID = "slot_id"
    }
}
