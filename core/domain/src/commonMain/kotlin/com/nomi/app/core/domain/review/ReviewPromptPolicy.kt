package com.nomi.app.core.domain.review

import kotlinx.datetime.LocalDate

/**
 * Pure rules for when to hand the learner the store's in-app review sheet.
 *
 * The ask is deliberately tied to a *high point* — a session finished while a streak is
 * running — because a rating prompt fired at a neutral moment reads as an interruption and
 * pulls the average score down. Everything else here is restraint: both stores silently
 * quota the sheet (Apple caps it at three a year), so spending an ask on a lukewarm moment
 * burns a slot that may not come back.
 *
 * Same convention as [com.nomi.app.feature.statistics.domain.StreakFreezePolicy]: no clock,
 * no I/O — callers pass "today" and the persisted counters in. [ReviewPromptManager] owns
 * that persistence.
 */
object ReviewPromptPolicy {

    /** Below this there is no streak worth celebrating, so the moment isn't a high point. */
    const val MIN_STREAK_DAYS = 3

    /** High points to reach before the first ask; evidence the habit actually stuck. */
    const val MIN_SUCCESSES_BEFORE_ASKING = 3

    /** Roughly a third of a year between asks, so a sheet left unanswered isn't re-pushed. */
    const val MIN_DAYS_BETWEEN_ASKS = 120

    /** Lifetime cap. Together with [MIN_DAYS_BETWEEN_ASKS] this spans about a year of asking. */
    const val MAX_ASKS = 3

    /** Stored in place of an epoch day when no ask has ever been made. */
    const val NEVER_ASKED = -1L

    /**
     * Whether a success moment should open the review sheet. [successCount] counts every
     * high point reached so far including this one, [askCount] every sheet already opened.
     */
    fun shouldAsk(
        streakDays: Int,
        successCount: Int,
        askCount: Int,
        lastAskedEpochDay: Long,
        today: LocalDate
    ): Boolean {
        if (streakDays < MIN_STREAK_DAYS) return false
        if (successCount < MIN_SUCCESSES_BEFORE_ASKING) return false
        if (askCount >= MAX_ASKS) return false
        if (lastAskedEpochDay == NEVER_ASKED) return true
        // A clock moved backwards (travel, a manual date change) would otherwise read as a
        // negative gap and let an ask straight through; treat any such gap as "asked today".
        val daysSinceAsk = (today.toEpochDays() - lastAskedEpochDay).coerceAtLeast(0)
        return daysSinceAsk >= MIN_DAYS_BETWEEN_ASKS
    }
}
