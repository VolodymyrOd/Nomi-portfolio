package com.nomi.app.core.model

/**
 * Aggregated learning metrics for one deck, ready for a statistics screen.
 */
data class DeckStatistics(
    val deckId: String,
    val totalCards: Int,
    val newCount: Int,
    val learningCount: Int,
    val learnedCount: Int,
    /** Cards already studied at least once and due by the cutoff (new cards excluded). */
    val dueCount: Int,
    /** learnedCount as a share of totalCards, 0–100. */
    val masteryPercent: Int,
    /** Share of real reviews answered correctly, 0–100; null until any exist. */
    val retentionPercent: Int?
)

/**
 * Cross-deck metrics for the statistics screen overview.
 */
data class OverallStatistics(
    val reviewsToday: Int,
    /** Cards with SRS state due before tomorrow (includes overdue). */
    val dueTodayCount: Int,
    /** Consecutive days with at least one review, counting back from today. */
    val streakDays: Int,
    val retentionPercent: Int?,
    /** One entry per day, oldest first, zero-filled for inactive days. */
    val dailyActivity: List<DailyActivity>,
    /** Upcoming review load, one entry per day starting today. */
    val dueForecast: List<DueForecastDay>,
    /** Unused streak freezes the learner has banked; each covers one missed day. */
    val streakFreezesLeft: Int = 0
)

data class DailyActivity(
    /** Start of the day in the device time zone, epoch millis. */
    val dayStartMillis: Long,
    val reviewCount: Int,
    /** Distinct cards seen for the first time ever on this day. */
    val newCardsStudied: Int
)

data class DueForecastDay(
    val dayStartMillis: Long,
    val dueCount: Int
)
