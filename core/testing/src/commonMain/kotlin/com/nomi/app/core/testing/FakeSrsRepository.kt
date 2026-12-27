package com.nomi.app.core.testing

import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.ReviewLog
import com.nomi.app.core.model.StudyStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory SRS store. It does not run the real scheduler: a review moves the card to
 * [statusAfterReview] and appends a log stamped with [clock], which is all the callers of this
 * contract observe. The `now` arguments are ignored in favour of [clock] so a test owns time.
 */
@Suppress("TooManyFunctions") // one per contract method
class FakeSrsRepository(
    private val clock: () -> Long = { 0L }
) : SrsRepository {
    private val states = MutableStateFlow<Map<String, CardSrsState>>(emptyMap())
    private val logs = MutableStateFlow<List<ReviewLog>>(emptyList())

    var statusAfterReview: CardStatus = CardStatus.Learning

    /** (card id, status) pairs passed to [setCardStatusManually], in call order. */
    val manualStatusChanges = mutableListOf<Pair<String, CardStatus>>()

    /** Ids of cards answered in practice, in call order. */
    val practiceAnswers = mutableListOf<String>()

    val currentLogs: List<ReviewLog> get() = logs.value

    /** Seeds [count] reviews at [reviewedAt], e.g. to put the learner just below the target. */
    fun addReviews(count: Int, reviewedAt: Long, deckId: String = "deck") {
        repeat(count) { appendLog(cardId = "seed-$it", deckId = deckId, reviewedAt = reviewedAt) }
    }

    override fun observeSrsStatesForDeck(deckId: String): Flow<Map<String, CardSrsState>> =
        states.map { all -> all.filterValues { it.deckId == deckId } }

    override fun observeAllSrsStates(): Flow<List<CardSrsState>> = states.map { it.values.toList() }

    override suspend fun getAllSrsStates(): Map<String, CardSrsState> = states.value

    override fun observeReviewLogsSince(sinceMillis: Long): Flow<List<ReviewLog>> =
        logs.map { all -> all.filter { it.reviewedAt >= sinceMillis } }

    override fun observeReviewLogsForDeck(deckId: String): Flow<List<ReviewLog>> =
        logs.map { all -> all.filter { it.deckId == deckId } }

    override suspend fun getSrsStatesForDeck(deckId: String): Map<String, CardSrsState> =
        states.value.filterValues { it.deckId == deckId }

    override suspend fun countReviewsSince(sinceMillis: Long): Long =
        logs.value.count { it.reviewedAt >= sinceMillis }.toLong()

    override suspend fun getReviewLogsSince(sinceMillis: Long): List<ReviewLog> =
        logs.value.filter { it.reviewedAt >= sinceMillis }

    override suspend fun countDueBefore(cutoffMillis: Long): Long =
        states.value.values.count { it.dueAt < cutoffMillis }.toLong()

    override suspend fun recordReview(
        card: Card,
        rating: CardRating,
        front: ResolvedCardFront,
        stage: StudyStage,
        mode: LearningMode,
        now: Long,
        todayEpochDay: Long
    ): CardSrsState {
        val reviewedAt = clock()
        val state = CardSrsState(
            cardId = card.id,
            deckId = card.deckId,
            status = statusAfterReview,
            easeFactor = DEFAULT_EASE,
            intervalDays = 1.0,
            repetitions = (states.value[card.id]?.repetitions ?: 0) + 1,
            lapses = 0,
            dueAt = reviewedAt,
            lastReviewedAt = reviewedAt
        )
        states.value += card.id to state
        appendLog(card.id, card.deckId, reviewedAt, rating)
        return state
    }

    override suspend fun setCardStatusManually(
        card: Card,
        target: CardStatus,
        now: Long,
        todayEpochDay: Long
    ) {
        manualStatusChanges += card.id to target
    }

    override suspend fun recordPracticeAnswer(card: Card, rating: CardRating, now: Long) {
        practiceAnswers += card.id
        appendLog(card.id, card.deckId, clock(), rating)
    }

    private fun appendLog(
        cardId: String,
        deckId: String,
        reviewedAt: Long,
        rating: CardRating = CardRating.Good
    ) {
        logs.value += ReviewLog(
            id = "log-${logs.value.size}",
            cardId = cardId,
            deckId = deckId,
            rating = rating,
            reviewedAt = reviewedAt,
            intervalBeforeDays = 0.0,
            intervalAfterDays = 1.0,
            easeFactorAfter = DEFAULT_EASE
        )
    }

    private companion object {
        const val DEFAULT_EASE = 2.5
    }
}
