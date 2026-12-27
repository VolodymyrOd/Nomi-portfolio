package com.nomi.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * The two reminder channels: sound is a channel property since API 26, so the
 * 10:00 silent reminder and the evening ones need separate channels. Channel
 * settings are immutable after creation — changing them requires new ids.
 */
internal object NotificationChannels {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_REMINDERS_SILENT = "reminders_silent"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // createNotificationChannel is a no-op for an existing id, so this is idempotent.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Study reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS_SILENT,
                "Study reminders (silent)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                // IMPORTANCE_DEFAULT without a sound: the banner still shows, just quietly.
                setSound(null, null)
                enableVibration(false)
            }
        )
    }
}
