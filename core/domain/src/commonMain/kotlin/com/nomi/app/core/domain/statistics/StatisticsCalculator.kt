package com.nomi.app.core.domain.statistics

import com.nomi.app.core.domain.study.StageQueueBuilder
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.DailyActivity
import com.nomi.app.core.model.DeckStatistics
import com.nomi.app.core.model.DueForecastDay
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.OverallStatistics
import com.nomi.app.core.model.ReviewLog
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Pure aggregation of raw SRS data ([ReviewLog]s and [CardSrsState]s) into the
 * metrics shown on the statistics screen. Time zone and "now" are always passed in,
 * so every calculation is deterministic and unit-testable.
 */
object StatisticsCalculator {

    /**
     * Reviews whose prior interval was below one day are learning steps within a
     * session, not tests of long-term memory, so they are excluded from retention.
     */
    private const val RETENTION_MIN_INTERVAL_DAYS = 1.0

    fun deckStatistics(
        deckId: String,
        cards: List<Card>,
        states: Map<String, CardSrsState>,
        logs: List<ReviewLog>,
        dueCutoff: Long,
        mode: LearningMode
    ): DeckStatistics {
        var newCount = 0
        var learningCount = 0
        var learnedCount = 0
        var dueCount = 0
        var doneSteps = 0
        for (card in cards) {
            val state = states[card.id]
            when {
                state == null -> newCount++
                state.status == CardStatus.Learned -> learnedCount++
                else -> learningCount++
            }
            doneSteps += StageQueueBuilder.completedSteps(state, mode)
            if (state != null && state.dueAt <= dueCutoff) dueCount++
        }
        return DeckStatistics(
            deckId = deckId,
            totalCards = cards.size,
            newCount = newCount,
            learningCount = learningCount,
            learnedCount = learnedCount,
            dueCount = dueCount,
            // Stage-based: completed steps over all steps of the current learning mode.
            masteryPercent = if (cards.isNotEmpty()) doneSteps * 100 / (cards.size * mode.stepsPerWord) else 0,
            retentionPercent = retentionPercent(logs)
        )
    }

    fun overallStatistics(
        logs: List<ReviewLog>,
        states: List<CardSrsState>,
        now: Long,
        timeZone: TimeZone,
        activityDays: Int = 30,
        forecastDays: Int = 7,
        frozenDays: Set<LocalDate> = emptySet(),
        streakFreezesLeft: Int = 0
    ): OverallStatistics {
        val today = localDate(now, timeZone)
        val todayStart = today.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val tomorrowStart = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        return OverallStatistics(
            reviewsToday = logs.count { it.reviewedAt >= todayStart },
            dueTodayCount = states.count { it.dueAt < tomorrowStart },
            streakDays = streakDays(logs, now, timeZone, frozenDays),
            retentionPercent = retentionPercent(logs),
            dailyActivity = dailyActivity(logs, activityDays, now, timeZone),
            dueForecast = dueForecast(states, forecastDays, now, timeZone),
            streakFreezesLeft = streakFreezesLeft
        )
    }

    /** Share of real reviews (prior interval ≥ 1 day) not rated Again, or null if none exist. */
    fun retentionPercent(logs: List<ReviewLog>): Int? {
        val realReviews = logs.filter { it.intervalBeforeDays >= RETENTION_MIN_INTERVAL_DAYS }
        if (realReviews.isEmpty()) return null
        return realReviews.count { it.rating != CardRating.Again } * 100 / realReviews.size
    }

    /** Per-day activity for the last [days] days, oldest first, zero-filled. */
    fun dailyActivity(
        logs: List<ReviewLog>,
        days: Int,
        now: Long,
        timeZone: TimeZone
    ): List<DailyActivity> {
        val today = localDate(now, timeZone)
        val byDay = logs.groupBy { localDate(it.reviewedAt, timeZone) }
        return (days - 1 downTo 0).map { offset ->
            val date = today.minus(offset, DateTimeUnit.DAY)
            val dayLogs = byDay[date].orEmpty()
            DailyActivity(
                dayStartMillis = date.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                reviewCount = dayLogs.size,
                newCardsStudied = dayLogs
                    .filter { it.intervalBeforeDays == 0.0 }
                    .distinctBy { it.cardId }
                    .size
            )
        }
    }

    /**
     * Consecutive days with at least one review, counting back from today. A day
     * without reviews yet today does not break the streak until it is over.
     * [frozenDays] (covered by a consumed streak freeze) count as active but
     * contribute to the chain only — a streak of nothing but freezes is still 0.
     */
    fun streakDays(
        logs: List<ReviewLog>,
        now: Long,
        timeZone: TimeZone,
        frozenDays: Set<LocalDate> = emptySet()
    ): Int {
        val activeDays = logs.mapTo(mutableSetOf()) { localDate(it.reviewedAt, timeZone) }
        if (activeDays.isEmpty()) return 0
        val coveredDays = activeDays + frozenDays
        var day = localDate(now, timeZone)
        if (day !in coveredDays) day = day.minus(1, DateTimeUnit.DAY)
        var streak = 0
        while (day in coveredDays) {
            streak++
            day = day.minus(1, DateTimeUnit.DAY)
        }
        return streak
    }

    /**
     * Review load per day for the next [days] days starting today. Overdue cards
     * are folded into today's bucket.
     */
    fun dueForecast(
        states: List<CardSrsState>,
        days: Int,
        now: Long,
        timeZone: TimeZone
    ): List<DueForecastDay> {
        val today = localDate(now, timeZone)
        return (0 until days).map { offset ->
            val dayStart = today.plus(offset, DateTimeUnit.DAY)
                .atStartOfDayIn(timeZone).toEpochMilliseconds()
            val dayEnd = today.plus(offset + 1, DateTimeUnit.DAY)
                .atStartOfDayIn(timeZone).toEpochMilliseconds()
            DueForecastDay(
                dayStartMillis = dayStart,
                dueCount = states.count {
                    if (offset == 0) it.dueAt < dayEnd else it.dueAt in dayStart until dayEnd
                }
            )
        }
    }

    private fun localDate(epochMillis: Long, timeZone: TimeZone): LocalDate =
        Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).date
}
