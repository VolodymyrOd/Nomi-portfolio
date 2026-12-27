package com.nomi.app.core.domain.review

import com.nomi.app.core.domain.review.ReviewPromptPolicy
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewPromptPolicyTest {

    private val today = LocalDate(2023, 11, 15)

    private fun day(offset: Int): Long = today.toEpochDays() + offset

    /** A learner who qualifies on every rule; each test relaxes exactly one of them. */
    private fun shouldAsk(
        streakDays: Int = ReviewPromptPolicy.MIN_STREAK_DAYS,
        successCount: Int = ReviewPromptPolicy.MIN_SUCCESSES_BEFORE_ASKING,
        askCount: Int = 0,
        lastAskedEpochDay: Long = ReviewPromptPolicy.NEVER_ASKED
    ): Boolean = ReviewPromptPolicy.shouldAsk(
        streakDays = streakDays,
        successCount = successCount,
        askCount = askCount,
        lastAskedEpochDay = lastAskedEpochDay,
        today = today
    )

    @Test
    fun asksAtAHighPointWhenNothingBlocksIt() {
        assertTrue(shouldAsk())
    }

    @Test
    fun neverAsksBelowTheMinimumStreak() {
        assertFalse(shouldAsk(streakDays = ReviewPromptPolicy.MIN_STREAK_DAYS - 1))
        assertFalse(shouldAsk(streakDays = 0))
    }

    @Test
    fun neverAsksBeforeTheHabitIsProven() {
        assertFalse(shouldAsk(successCount = ReviewPromptPolicy.MIN_SUCCESSES_BEFORE_ASKING - 1))
        assertFalse(shouldAsk(successCount = 1))
    }

    @Test
    fun neverAsksPastTheLifetimeCap() {
        assertTrue(shouldAsk(askCount = ReviewPromptPolicy.MAX_ASKS - 1))
        assertFalse(shouldAsk(askCount = ReviewPromptPolicy.MAX_ASKS))
    }

    @Test
    fun waitsOutTheGapBetweenAsks() {
        val gap = ReviewPromptPolicy.MIN_DAYS_BETWEEN_ASKS
        assertFalse(shouldAsk(lastAskedEpochDay = day(0)))
        assertFalse(shouldAsk(lastAskedEpochDay = day(-gap + 1)))
        assertTrue(shouldAsk(lastAskedEpochDay = day(-gap)))
    }

    @Test
    fun aClockMovedBackwardsDoesNotUnlockAnAsk() {
        // Last ask recorded "in the future": the gap is negative, which must not read as
        // long enough. Only a genuine wait past the gap re-opens the ask.
        assertFalse(shouldAsk(lastAskedEpochDay = day(30)))
    }

    @Test
    fun aStrongStreakStillDoesNotBypassTheOtherRules() {
        assertFalse(shouldAsk(streakDays = 400, askCount = ReviewPromptPolicy.MAX_ASKS))
        assertFalse(shouldAsk(streakDays = 400, successCount = 0))
    }
}
