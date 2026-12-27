package com.nomi.app.core.testing

import com.nomi.app.core.domain.repository.StatisticsRepository
import com.nomi.app.core.model.DeckStatistics
import com.nomi.app.core.model.OverallStatistics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Statistics a test sets directly; nothing is derived from reviews. */
class FakeStatisticsRepository : StatisticsRepository {
    val overall = MutableStateFlow(emptyOverallStatistics())
    val decks = MutableStateFlow<Map<String, DeckStatistics>>(emptyMap())

    /** The `activityDays` of every [observeOverallStatistics] call, in call order. */
    val requestedActivityDays = mutableListOf<Int>()

    override fun observeOverallStatistics(activityDays: Int): Flow<OverallStatistics> {
        requestedActivityDays += activityDays
        return overall
    }

    override fun observeDeckStatistics(deckId: String): Flow<DeckStatistics> =
        decks.map { it[deckId] ?: emptyDeckStatistics(deckId) }
}

fun emptyOverallStatistics(streakDays: Int = 0, reviewsToday: Int = 0) = OverallStatistics(
    reviewsToday = reviewsToday,
    dueTodayCount = 0,
    streakDays = streakDays,
    retentionPercent = null,
    dailyActivity = emptyList(),
    dueForecast = emptyList()
)

fun emptyDeckStatistics(deckId: String) = DeckStatistics(
    deckId = deckId,
    totalCards = 0,
    newCount = 0,
    learningCount = 0,
    learnedCount = 0,
    dueCount = 0,
    masteryPercent = 0,
    retentionPercent = null
)
