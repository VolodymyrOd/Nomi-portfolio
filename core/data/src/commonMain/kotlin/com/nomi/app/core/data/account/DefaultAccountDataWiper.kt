package com.nomi.app.core.data.account

import com.nomi.app.core.common.KmpLogger
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.database.UserDataDao
import com.nomi.app.core.domain.gateway.AccountDataWiper
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.notifications.ReminderScheduler
import com.nomi.app.core.widget.WidgetUpdater

/**
 * Erases everything a deleted account leaves on this device.
 *
 * Best-effort by design: this runs only *after* the Firebase user is already gone, so a failure
 * here must never abort the flow and strand the learner in an app still showing a signed-in header
 * for an account that no longer exists. Each step is isolated so one failure cannot skip the rest.
 */
class DefaultAccountDataWiper(
    private val userDataDao: UserDataDao,
    private val settings: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) : AccountDataWiper {

    override suspend fun wipe() {
        // Cancelled first: a reminder re-armed from data that is about to be deleted would fire
        // against an empty database.
        bestEffort("reminders") { reminderScheduler.cancelAll() }
        bestEffort("database") { userDataDao.deleteAllUserData() }
        bestEffort("settings") { settings.resetForAccountDeletion() }
        // Recomputed rather than cleared: against an empty database this writes zeroes, which is
        // the truth, and on Android it is the only thing that makes the Glance widget re-render.
        bestEffort("widget") { widgetUpdater.refresh() }
    }

    private suspend fun bestEffort(step: String, block: suspend () -> Unit) {
        runSuspendCatching { block() }
            .onFailure { e -> KmpLogger.d("AccountDataWiper", "$step wipe failed: ${e.message}") }
    }
}
