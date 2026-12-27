package com.nomi.app.feature.statistics.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logStatisticsRangeChanged
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import com.nomi.app.core.model.DailyActivity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DeckMastery(val name: String, val percent: Int)

/**
 * The chart's period tabs, in display order. [analyticsKey] is the report dimension: the
 * visible labels are localized, which makes them useless for that.
 */
enum class StatisticsPeriod(val analyticsKey: String) {
    Week("week"),
    Month("month"),
    ThreeMonths("3_months"),
    Year("year")
}

@Immutable
data class StatisticsUiState(
    val wordsLearned: Int = 0,
    val streakDays: Int = 0,
    /** Unused streak freezes; each silently covers one missed day. */
    val streakFreezesLeft: Int = 0,
    val reviewsToday: Int = 0,
    val dailyTarget: Int = 40,
    val retentionPercent: Int? = null,
    /** One entry per day, oldest first, covering [ACTIVITY_HISTORY_DAYS]. */
    val dailyActivity: List<DailyActivity> = emptyList(),
    val deckMastery: List<DeckMastery> = emptyList()
)

class StatisticsViewModel(
    deckRepository: DeckRepository,
    statisticsRepository: StatisticsRepository,
    settings: SettingsRepository,
    private val analytics: AnalyticsService
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = combine(
        statisticsRepository.observeOverallStatistics(activityDays = ACTIVITY_HISTORY_DAYS),
        deckRepository.observeDecks()
    ) { overall, decks ->
        StatisticsUiState(
            wordsLearned = decks.sumOf { it.learnedCards },
            streakDays = overall.streakDays,
            streakFreezesLeft = overall.streakFreezesLeft,
            reviewsToday = overall.reviewsToday,
            dailyTarget = settings.dailyTarget,
            retentionPercent = overall.retentionPercent,
            dailyActivity = overall.dailyActivity,
            deckMastery = decks.map { DeckMastery(it.name, it.progressPercent) }
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        StatisticsUiState(dailyTarget = settings.dailyTarget)
    )

    fun onPeriodSelected(period: StatisticsPeriod) {
        analytics.logStatisticsRangeChanged(period.analyticsKey)
    }

    companion object {
        /** A year of history covers the largest chart period and the activity calendar. */
        const val ACTIVITY_HISTORY_DAYS = 365
    }
}
