package com.nomi.app.core.domain.repository

import com.nomi.app.core.model.DeckStatistics
import com.nomi.app.core.model.OverallStatistics
import kotlinx.coroutines.flow.Flow

/**
 * Reactive learning statistics. Nothing here is stored: every figure is derived from the
 * review log and the SRS state each time they change.
 */
interface StatisticsRepository {
    /** Cross-deck overview: activity, streak, retention, due forecast. */
    fun observeOverallStatistics(activityDays: Int = 30): Flow<OverallStatistics>

    /** Per-deck breakdown: new/learning/learned counts, due today, mastery, retention. */
    fun observeDeckStatistics(deckId: String): Flow<DeckStatistics>
}
