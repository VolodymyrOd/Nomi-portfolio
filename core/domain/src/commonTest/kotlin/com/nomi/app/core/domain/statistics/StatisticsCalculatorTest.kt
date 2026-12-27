package com.nomi.app.core.domain.statistics

import com.nomi.app.core.domain.statistics.StatisticsCalculator
import com.nomi.app.core.domain.study.SrsScheduler
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ReviewLog
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatisticsCalculatorTest {

    private val zone = TimeZone.UTC
    private val dayMillis = SrsScheduler.DAY_MILLIS

    // 2023-11-15T00:00:00Z, a clean UTC day boundary keeps expectations readable.
    private val todayStart = 1_700_006_400_000L
    private val now = todayStart + 12 * 60 * 60 * 1000 // noon

    private fun log(
        cardId: String,
        reviewedAt: Long,
        rating: CardRating = CardRating.Good,
        intervalBefore: Double = 1.0
    ) = ReviewLog(
        id = "log-$cardId-$reviewedAt",
        cardId = cardId,
        deckId = "deck",
        rating = rating,
        reviewedAt = reviewedAt,
        intervalBeforeDays = intervalBefore,
        intervalAfterDays = intervalBefore + 1,
        easeFactorAfter = SrsScheduler.DEFAULT_EASE_FACTOR
    )

    private fun state(cardId: String, status: CardStatus, dueAt: Long) = CardSrsState(
        cardId = cardId,
        deckId = "deck",
        status = status,
        easeFactor = SrsScheduler.DEFAULT_EASE_FACTOR,
        intervalDays = 1.0,
        repetitions = 1,
        lapses = 0,
        dueAt = dueAt,
        lastReviewedAt = now - dayMillis,
        // A Learned card carries both direction flags and two days with an Easy — mastery
        // is step-based, and the second day is the last step.
        easyWordFront = status == CardStatus.Learned,
        easyTranslationFront = status == CardStatus.Learned,
        easyDayCount = if (status == CardStatus.Learned) 2 else 0
    )

    private fun card(id: String) = Card(id = id, deckId = "deck", word = id, translation = "t-$id")

    // ==================== Retention ====================

    @Test
    fun retentionIsNullWithoutRealReviews() {
        val learningSteps = listOf(log("a", now, intervalBefore = 0.0))

        assertNull(StatisticsCalculator.retentionPercent(learningSteps))
    }

    @Test
    fun retentionCountsOnlyMatureReviewsAndExcludesAgain() {
        val logs = listOf(
            log("a", now, CardRating.Good, intervalBefore = 1.0),
            log("b", now, CardRating.Easy, intervalBefore = 6.0),
            log("c", now, CardRating.Again, intervalBefore = 3.0),
            log("d", now, CardRating.Again, intervalBefore = 0.0) // learning step, ignored
        )

        assertEquals(66, StatisticsCalculator.retentionPercent(logs)) // 2 of 3
    }

    // ==================== Daily activity ====================

    @Test
    fun dailyActivityBucketsByDayAndZeroFillsGaps() {
        val logs = listOf(
            log("a", now),
            log("b", now - 1000),
            log("c", now - 2 * dayMillis)
        )

        val activity = StatisticsCalculator.dailyActivity(logs, days = 3, now = now, timeZone = zone)

        assertEquals(3, activity.size)
        assertEquals(listOf(1, 0, 2), activity.map { it.reviewCount })
        assertEquals(todayStart, activity.last().dayStartMillis)
    }

    @Test
    fun dailyActivityCountsDistinctNewCards() {
        val logs = listOf(
            log("a", now, intervalBefore = 0.0),
            log("a", now + 1000, intervalBefore = 0.0), // same card again
            log("b", now + 2000, intervalBefore = 0.0),
            log("c", now + 3000, intervalBefore = 1.0) // review, not new
        )

        val activity = StatisticsCalculator.dailyActivity(logs, days = 1, now = now, timeZone = zone)

        assertEquals(2, activity.single().newCardsStudied)
        assertEquals(4, activity.single().reviewCount)
    }

    // ==================== Streak ====================

    @Test
    fun streakCountsConsecutiveDaysIncludingToday() {
        val logs = listOf(
            log("a", now),
            log("b", now - dayMillis),
            log("c", now - 2 * dayMillis),
            log("d", now - 4 * dayMillis) // gap at day -3 ends the streak
        )

        assertEquals(3, StatisticsCalculator.streakDays(logs, now, zone))
    }

    @Test
    fun quietTodayDoesNotBreakYesterdaysStreak() {
        val logs = listOf(
            log("a", now - dayMillis),
            log("b", now - 2 * dayMillis)
        )

        assertEquals(2, StatisticsCalculator.streakDays(logs, now, zone))
    }

    @Test
    fun streakIsZeroWithNoRecentReviews() {
        val logs = listOf(log("a", now - 3 * dayMillis))

        assertEquals(0, StatisticsCalculator.streakDays(logs, now, zone))
    }

    // ==================== Deck statistics ====================

    @Test
    fun deckStatisticsClassifiesCardsAndComputesMastery() {
        val cards = listOf(card("new"), card("learning"), card("learned1"), card("learned2"))
        val states = mapOf(
            "learning" to state("learning", CardStatus.Learning, dueAt = now - 1000),
            "learned1" to state("learned1", CardStatus.Learned, dueAt = now + 10 * dayMillis),
            "learned2" to state("learned2", CardStatus.Learned, dueAt = now - 1000)
        )

        val stats = StatisticsCalculator.deckStatistics(
            deckId = "deck",
            cards = cards,
            states = states,
            logs = emptyList(),
            dueCutoff = now,
            mode = LearningMode.Simple
        )

        assertEquals(4, stats.totalCards)
        assertEquals(1, stats.newCount)
        assertEquals(1, stats.learningCount)
        assertEquals(2, stats.learnedCount)
        assertEquals(2, stats.dueCount) // learning + overdue learned; new cards excluded
        assertEquals(50, stats.masteryPercent)
        assertNull(stats.retentionPercent)
    }

    @Test
    fun emptyDeckHasZeroMastery() {
        val stats = StatisticsCalculator.deckStatistics(
            deckId = "deck",
            cards = emptyList(),
            states = emptyMap(),
            logs = emptyList(),
            dueCutoff = now,
            mode = LearningMode.Simple
        )

        assertEquals(0, stats.masteryPercent)
        assertEquals(0, stats.totalCards)
    }

    // ==================== Overall / forecast ====================

    @Test
    fun overallStatisticsAggregatesTodayCountsAndForecast() {
        val logs = listOf(
            log("a", now),
            log("b", now - dayMillis)
        )
        val states = listOf(
            state("a", CardStatus.Learning, dueAt = now - 1000),          // overdue → today
            state("b", CardStatus.Learning, dueAt = now + 6 * 60 * 60 * 1000), // later today
            state("c", CardStatus.Learned, dueAt = todayStart + dayMillis + 1000) // tomorrow
        )

        val stats = StatisticsCalculator.overallStatistics(
            logs = logs,
            states = states,
            now = now,
            timeZone = zone,
            activityDays = 7,
            forecastDays = 3
        )

        assertEquals(1, stats.reviewsToday)
        assertEquals(2, stats.dueTodayCount)
        assertEquals(2, stats.streakDays)
        assertEquals(7, stats.dailyActivity.size)
        assertEquals(listOf(2, 1, 0), stats.dueForecast.map { it.dueCount })
        assertEquals(todayStart, stats.dueForecast.first().dayStartMillis)
    }
}
