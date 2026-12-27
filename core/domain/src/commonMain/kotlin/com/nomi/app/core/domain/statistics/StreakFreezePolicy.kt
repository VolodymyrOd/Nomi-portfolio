package com.nomi.app.core.domain.statistics

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Pure rules for streak freezes: a freeze covers one missed day so the streak
 * survives it (the industry-standard churn guard after a first skipped day).
 *
 * Same convention as [StatisticsCalculator]: no clock, no I/O — callers pass
 * "today" and the persisted state in, and persist whatever this returns.
 * [com.nomi.app.feature.statistics.data.StreakFreezeManager] owns that persistence.
 */
object StreakFreezePolicy {

    /** A learner can bank at most this many unused freezes. */
    const val MAX_FREEZES = 2

    /** Every this many consecutive active days earns one freeze (if below the cap). */
    const val EARN_EVERY_STREAK_DAYS = 7

    /** Freezes a brand-new profile starts with. */
    const val INITIAL_FREEZES = 2

    /**
     * Outcome of trying to bridge the most recent gap of missed days.
     * [consumedDays] is empty when nothing needed covering or the gap was too
     * wide to save (freezes are then deliberately kept, not burned pointlessly).
     */
    data class BridgeResult(
        val consumedDays: List<LocalDate>,
        val freezesLeft: Int
    )

    /**
     * Walks back from yesterday over days not covered by activity or an earlier
     * freeze. If that run of missed days is non-empty, ends at a previously
     * active/frozen day (so there is a streak worth saving), and fits within
     * [freezesAvailable], those days are consumed; otherwise nothing changes.
     * Today itself never needs covering — the day isn't over yet.
     */
    fun bridgeGap(
        activeDays: Set<LocalDate>,
        frozenDays: Set<LocalDate>,
        freezesAvailable: Int,
        today: LocalDate
    ): BridgeResult {
        val covered = activeDays + frozenDays
        val gap = mutableListOf<LocalDate>()
        var day = today.minus(1, DateTimeUnit.DAY)
        // The +1 lookahead lets the loop distinguish "gap ends at an active day"
        // (bridgeable) from "gap wider than the available freezes" (streak lost).
        while (day !in covered && gap.size <= freezesAvailable) {
            gap.add(day)
            day = day.minus(1, DateTimeUnit.DAY)
        }
        val bridgeable = gap.isNotEmpty() &&
            gap.size <= freezesAvailable &&
            day in covered
        return if (bridgeable) {
            BridgeResult(consumedDays = gap, freezesLeft = freezesAvailable - gap.size)
        } else {
            BridgeResult(consumedDays = emptyList(), freezesLeft = freezesAvailable)
        }
    }

    /**
     * Whether reaching [streakDays] earns a new freeze. [lastEarnedStreak] is the
     * streak length at which a freeze was last granted, so one crossing can't pay
     * out on every recomputation.
     */
    fun earnsFreeze(streakDays: Int, lastEarnedStreak: Int, freezesAvailable: Int): Boolean =
        streakDays > 0 &&
            streakDays % EARN_EVERY_STREAK_DAYS == 0 &&
            streakDays != lastEarnedStreak &&
            freezesAvailable < MAX_FREEZES
}
