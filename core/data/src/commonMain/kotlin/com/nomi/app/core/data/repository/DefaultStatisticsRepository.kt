package com.nomi.app.core.data.repository

import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import com.nomi.app.core.domain.statistics.StatisticsCalculator
import com.nomi.app.core.domain.statistics.StreakFreezeManager
import com.nomi.app.core.model.DeckStatistics
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.OverallStatistics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Reactive statistics: combines the raw SRS flows and runs [StatisticsCalculator]
 * on every change, so a StatisticsScreen just collects one flow. Holds no state of
 * its own — everything is derived from review logs and SRS state.
 */
class DefaultStatisticsRepository(
    private val deckRepository: DeckRepository,
    private val srsRepository: SrsRepository,
    private val streakFreezeManager: StreakFreezeManager,
    // combine's transform runs in the collector's context — for ViewModels that is Main.
    // Aggregating a year of review logs there froze navigation transitions on Android
    // (Home, Study and Statistics all spin these flows up as their screen enters), so
    // the CPU-bound transform is pushed onto dispatchers.default via flowOn.
    private val dispatchers: DispatcherProvider,
    private val clock: () -> Long = ::currentTimeMillis,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() }
) : StatisticsRepository {

    override fun observeOverallStatistics(activityDays: Int): Flow<OverallStatistics> {
        val since = clock() - activityDays.toLong() * DAY_MILLIS
        return combine(
            srsRepository.observeReviewLogsSince(since),
            srsRepository.observeAllSrsStates()
        ) { logs, states ->
            val now = clock()
            val zone = timeZone()
            // Bridge any freshly missed days with banked freezes before computing the
            // streak; sync is idempotent, so re-running it per emission is safe.
            val freeze = streakFreezeManager.sync(logs, now, zone)
            StatisticsCalculator.overallStatistics(
                logs = logs,
                states = states,
                now = now,
                timeZone = zone,
                activityDays = activityDays,
                frozenDays = freeze.frozenDays,
                streakFreezesLeft = freeze.freezesLeft
            )
        }.flowOn(dispatchers.default)
    }

    override fun observeDeckStatistics(deckId: String): Flow<DeckStatistics> =
        combine(
            deckRepository.observeDeck(deckId),
            deckRepository.observeCardsForDeck(deckId),
            srsRepository.observeSrsStatesForDeck(deckId),
            srsRepository.observeReviewLogsForDeck(deckId)
        ) { deck, cards, states, logs ->
            StatisticsCalculator.deckStatistics(
                deckId = deckId,
                cards = cards,
                states = states,
                logs = logs,
                dueCutoff = endOfToday(),
                // The deck's own mode, not the app-wide default, so its figures match
                // exactly how this deck is studied.
                mode = deck?.learningMode ?: LearningMode.Simple
            )
        }.flowOn(dispatchers.default)

    /** Everything due by end of the current day counts as due today. */
    private fun endOfToday(): Long {
        val zone = timeZone()
        return Instant.fromEpochMilliseconds(clock())
            .toLocalDateTime(zone).date
            .plus(1, DateTimeUnit.DAY)
            .atStartOfDayIn(zone)
            .toEpochMilliseconds() - 1
    }

    private companion object {
        const val DAY_MILLIS = 86_400_000L
    }
}
