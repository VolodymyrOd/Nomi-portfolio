package com.nomi.app.core.domain.statistics

import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logStreakFreezeUsed
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.statistics.StatisticsCalculator
import com.nomi.app.core.domain.statistics.StreakFreezePolicy
import com.nomi.app.core.model.ReviewLog
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Persistence side of [StreakFreezePolicy]: consumes freezes to bridge missed days
 * and grants earned ones, storing both in [SettingsRepository]. [sync] is idempotent —
 * a bridged day is recorded as frozen, so re-running with the same data changes
 * nothing — and is safe to call on every statistics recomputation.
 */
class StreakFreezeManager(
    private val settings: SettingsRepository,
    private val analytics: AnalyticsService
) {

    data class FreezeState(
        val frozenDays: Set<LocalDate>,
        val freezesLeft: Int
    )

    fun sync(logs: List<ReviewLog>, now: Long, timeZone: TimeZone): FreezeState {
        val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(timeZone).date
        val activeDays = logs.mapTo(mutableSetOf()) {
            Instant.fromEpochMilliseconds(it.reviewedAt).toLocalDateTime(timeZone).date
        }
        // Frozen days older than the largest statistics window can never affect the
        // streak again; dropping them keeps the stored string from growing forever.
        val storedEpochDays = settings.streakFrozenEpochDays
        val frozenDays = storedEpochDays
            .map(LocalDate::fromEpochDays)
            .filter { today.toEpochDays() - it.toEpochDays() <= PRUNE_AFTER_DAYS }
            .toSet()

        val bridge = StreakFreezePolicy.bridgeGap(
            activeDays = activeDays,
            frozenDays = frozenDays,
            freezesAvailable = settings.streakFreezesAvailable,
            today = today
        )
        val allFrozen = frozenDays + bridge.consumedDays
        val allEpochDays = allFrozen.mapTo(mutableSetOf()) { it.toEpochDays() }
        // sync runs on every statistics emission, so the persistence check is also what keeps
        // the event to one per freeze actually spent rather than one per recomputation.
        val freezeWasSpent = allEpochDays != storedEpochDays && bridge.consumedDays.isNotEmpty()
        if (allEpochDays != storedEpochDays) {
            settings.streakFrozenEpochDays = allEpochDays
            settings.streakFreezesAvailable = bridge.freezesLeft
        }

        var freezesLeft = bridge.freezesLeft
        val streak = StatisticsCalculator.streakDays(logs, now, timeZone, allFrozen)
        // A streak the learner would otherwise have lost — the clearest measure of whether the
        // freeze mechanic earns its complexity.
        if (freezeWasSpent) analytics.logStreakFreezeUsed(streakDays = streak)
        if (StreakFreezePolicy.earnsFreeze(streak, settings.streakFreezeLastEarned, freezesLeft)) {
            freezesLeft++
            settings.streakFreezesAvailable = freezesLeft
            settings.streakFreezeLastEarned = streak
        }
        return FreezeState(frozenDays = allFrozen, freezesLeft = freezesLeft)
    }

    private companion object {
        /** Slightly beyond the 365-day statistics window. */
        const val PRUNE_AFTER_DAYS = 400
    }
}
