package com.nomi.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatformTools

/**
 * Re-arms the reminder work after events that shift its wall-clock target:
 * timezone/clock changes (work delays are re-computed from the new "now") and
 * app updates (slot definitions may have changed between versions). Reboots need
 * no handling — WorkManager persists and restores enqueued work itself. The
 * intent filter lives in the androidApp manifest.
 */
class ReminderRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val koin = KoinPlatformTools.defaultContext().getOrNull() ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                koin.get<ReminderScheduler>().refresh()
            } finally {
                pending.finish()
            }
        }
    }
}
