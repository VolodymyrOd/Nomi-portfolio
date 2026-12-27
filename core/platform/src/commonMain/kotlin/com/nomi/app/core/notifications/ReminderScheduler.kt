package com.nomi.app.core.notifications

/**
 * Platform scheduling of study-reminder notifications, driven by [ReminderPlanner].
 *
 * Android enqueues delayed WorkManager work and re-checks the daily target at run time;
 * iOS pre-schedules a rolling window of local notifications and relies on [refresh]
 * being called whenever progress or settings change (no code runs at delivery there).
 */
expect class ReminderScheduler {

    /**
     * Re-reads the reminder settings and today's review count, then cancels and
     * re-arms every scheduled reminder accordingly. Idempotent and safe to call
     * often: app start/foreground, settings changes, and target-reached all funnel here.
     */
    suspend fun refresh()

    /** Removes every scheduled reminder. */
    suspend fun cancelAll()
}
