package com.nomi.app.core.widget

import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.reminder.ReminderContextProvider
import com.nomi.app.core.domain.repository.SettingsRepository
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The numbers the home-screen widget shows. Serialized to JSON where the platform
 * widget can read it without the app running (App Group defaults on iOS); the
 * Android widget lives in the app process and recomputes it directly instead.
 */
@Serializable
data class WidgetSnapshot(
    val dueToday: Int = 0,
    val streakDays: Int = 0,
    val reviewsToday: Int = 0,
    val dailyTarget: Int = 0
) {
    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        // Widgets read snapshots written by any past app version; unknown keys must not break them.
        private val json = Json { ignoreUnknownKeys = true }

        fun decode(encoded: String): WidgetSnapshot? =
            runCatching { json.decodeFromString(serializer(), encoded) }.getOrNull()
    }
}

/**
 * Computes a fresh [WidgetSnapshot]. Reuses the reminder context so the widget,
 * the notifications and the in-app statistics all quote identical numbers.
 */
class WidgetSnapshotProvider(
    private val contextProvider: ReminderContextProvider,
    private val settings: SettingsRepository
) {
    suspend fun snapshot(
        now: Long = currentTimeMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): WidgetSnapshot {
        val context = contextProvider.context(now, timeZone)
        return WidgetSnapshot(
            dueToday = context.dueCount.toInt(),
            streakDays = context.streakDays,
            reviewsToday = context.reviewsToday.toInt(),
            dailyTarget = settings.dailyTarget
        )
    }
}

/**
 * Pushes fresh data to the platform's home-screen widget. Called whenever the
 * numbers may have changed: a review was recorded, or the app came to the
 * foreground. A no-op when the user has no widget placed.
 */
expect class WidgetUpdater {
    suspend fun refresh()
}
