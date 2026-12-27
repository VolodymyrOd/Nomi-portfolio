package com.nomi.app.core.domain.statistics

import com.nomi.app.core.domain.statistics.StatisticsCalculator
import com.nomi.app.core.domain.statistics.StreakFreezePolicy
import com.nomi.app.core.domain.study.SrsScheduler
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.ReviewLog
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreakFreezeTest {

    private val zone = TimeZone.UTC
    private val dayMillis = SrsScheduler.DAY_MILLIS

    // 2023-11-15T00:00:00Z, a clean UTC day boundary keeps expectations readable.
    private val todayStart = 1_700_006_400_000L
    private val now = todayStart + 12 * 60 * 60 * 1000 // noon
    private val today = LocalDate(2023, 11, 15)

    private fun day(offset: Int): LocalDate = LocalDate.fromEpochDays(today.toEpochDays() + offset)

    private fun log(reviewedAt: Long) = ReviewLog(
        id = "log-$reviewedAt",
        cardId = "card",
        deckId = "deck",
        rating = CardRating.Good,
        reviewedAt = reviewedAt,
        intervalBeforeDays = 1.0,
        intervalAfterDays = 2.0,
        easeFactorAfter = SrsScheduler.DEFAULT_EASE_FACTOR
    )

    // ==================== bridgeGap ====================

    @Test
    fun noGapConsumesNothing() {
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-1), day(-2)),
            frozenDays = emptySet(),
            freezesAvailable = 2,
            today = today
        )

        assertEquals(emptyList(), result.consumedDays)
        assertEquals(2, result.freezesLeft)
    }

    @Test
    fun singleMissedDayIsBridged() {
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-2), day(-3)),
            frozenDays = emptySet(),
            freezesAvailable = 2,
            today = today
        )

        assertEquals(listOf(day(-1)), result.consumedDays)
        assertEquals(1, result.freezesLeft)
    }

    @Test
    fun twoMissedDaysUseTwoFreezes() {
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-3)),
            frozenDays = emptySet(),
            freezesAvailable = 2,
            today = today
        )

        assertEquals(listOf(day(-1), day(-2)), result.consumedDays)
        assertEquals(0, result.freezesLeft)
    }

    @Test
    fun gapWiderThanAvailableFreezesConsumesNothing() {
        // 3 missed days but only 2 freezes: the streak is lost either way,
        // so the freezes are kept for the next one.
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-4)),
            frozenDays = emptySet(),
            freezesAvailable = 2,
            today = today
        )

        assertEquals(emptyList(), result.consumedDays)
        assertEquals(2, result.freezesLeft)
    }

    @Test
    fun gapWithNoStreakBehindItConsumesNothing() {
        // Never studied before: there is no streak to save.
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = emptySet(),
            frozenDays = emptySet(),
            freezesAvailable = 2,
            today = today
        )

        assertEquals(emptyList(), result.consumedDays)
    }

    @Test
    fun alreadyFrozenDayCountsAsCoveredAndIsNotReconsumed() {
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-2)),
            frozenDays = setOf(day(-1)),
            freezesAvailable = 1,
            today = today
        )

        assertEquals(emptyList(), result.consumedDays)
        assertEquals(1, result.freezesLeft)
    }

    @Test
    fun gapEndingAtEarlierFrozenDayIsBridged() {
        // Active -3, frozen -2, missed -1: the chain behind the gap includes a freeze.
        val result = StreakFreezePolicy.bridgeGap(
            activeDays = setOf(day(-3)),
            frozenDays = setOf(day(-2)),
            freezesAvailable = 1,
            today = today
        )

        assertEquals(listOf(day(-1)), result.consumedDays)
        assertEquals(0, result.freezesLeft)
    }

    // ==================== earnsFreeze ====================

    @Test
    fun earnsFreezeExactlyAtMultiplesOfSeven() {
        assertTrue(StreakFreezePolicy.earnsFreeze(7, lastEarnedStreak = 0, freezesAvailable = 0))
        assertTrue(StreakFreezePolicy.earnsFreeze(14, lastEarnedStreak = 7, freezesAvailable = 1))
        assertFalse(StreakFreezePolicy.earnsFreeze(6, lastEarnedStreak = 0, freezesAvailable = 0))
        assertFalse(StreakFreezePolicy.earnsFreeze(8, lastEarnedStreak = 7, freezesAvailable = 0))
        assertFalse(StreakFreezePolicy.earnsFreeze(0, lastEarnedStreak = 0, freezesAvailable = 0))
    }

    @Test
    fun sameCrossingNeverPaysTwice() {
        assertFalse(StreakFreezePolicy.earnsFreeze(7, lastEarnedStreak = 7, freezesAvailable = 0))
    }

    @Test
    fun neverEarnsAboveTheCap() {
        assertFalse(
            StreakFreezePolicy.earnsFreeze(
                7, lastEarnedStreak = 0, freezesAvailable = StreakFreezePolicy.MAX_FREEZES
            )
        )
    }

    // ==================== streakDays with frozen days ====================

    @Test
    fun frozenDayKeepsStreakChainAlive() {
        // Studied 3 and 2 days ago, missed yesterday (frozen), nothing yet today.
        val logs = listOf(log(now - 3 * dayMillis), log(now - 2 * dayMillis))

        val withoutFreeze = StatisticsCalculator.streakDays(logs, now, zone)
        val withFreeze = StatisticsCalculator.streakDays(logs, now, zone, setOf(day(-1)))

        assertEquals(0, withoutFreeze)
        assertEquals(3, withFreeze)
    }

    @Test
    fun frozenDaysAloneAreNotAStreak() {
        val streak = StatisticsCalculator.streakDays(
            emptyList(), now, zone, setOf(day(-1), day(-2))
        )

        assertEquals(0, streak)
    }

    @Test
    fun frozenGapInsideStreakIsCounted() {
        // Active today and -1, frozen -2, active -3: an unbroken 4-day chain.
        val logs = listOf(log(now), log(now - dayMillis), log(now - 3 * dayMillis))

        val streak = StatisticsCalculator.streakDays(logs, now, zone, setOf(day(-2)))

        assertEquals(4, streak)
    }
}
