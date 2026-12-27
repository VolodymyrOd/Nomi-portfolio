package com.nomi.app.core.domain.gateway

/**
 * Asks the platform to re-plan today's study reminders, e.g. to drop the remaining ones once
 * the daily goal is met.
 */
fun interface ReminderRefresher {
    suspend fun refresh()
}
