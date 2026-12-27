package com.nomi.app.core.data.repository

import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.localEpochDay
import com.nomi.app.core.database.CardSrsStateEntity
import com.nomi.app.core.database.ReviewLogEntity
import com.nomi.app.core.database.ReviewWrite
import com.nomi.app.core.database.StudyProgressDao
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.study.ManualCardStatus
import com.nomi.app.core.domain.study.SrsScheduler
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.ReviewLog
import com.nomi.app.core.model.StudyStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Persistence for SRS tracking state and review history, backed by Room.
 *
 * [recordReview] is the single write path for study answers: it runs the
 * [SrsScheduler], stores the new state, appends a [ReviewLog], and refreshes the
 * denormalized status snapshot on CardEntity in one transaction, so the three
 * representations can never drift apart.
 */
@OptIn(ExperimentalUuidApi::class)
class RoomSrsRepository(private val dao: StudyProgressDao) : SrsRepository {

    private companion object {
        /** Marks practice-only review logs; see [recordPracticeAnswer]. */
        const val PRACTICE_INTERVAL_SENTINEL = -1.0
    }

    // ==================== Observation ====================

    override fun observeSrsStatesForDeck(deckId: String): Flow<Map<String, CardSrsState>> =
        dao.observeSrsStatesForDeck(deckId)
            .map { states -> states.associate { it.cardId to mapState(it) } }

    override fun observeAllSrsStates(): Flow<List<CardSrsState>> =
        dao.observeAllSrsStates().map { states -> states.map(::mapState) }

    override suspend fun getAllSrsStates(): Map<String, CardSrsState> =
        dao.getAllSrsStates().associate { it.cardId to mapState(it) }

    override fun observeReviewLogsSince(sinceMillis: Long): Flow<List<ReviewLog>> =
        dao.observeReviewLogsSince(sinceMillis).map { logs -> logs.map(::mapLog) }

    override fun observeReviewLogsForDeck(deckId: String): Flow<List<ReviewLog>> =
        dao.observeReviewLogsForDeck(deckId).map { logs -> logs.map(::mapLog) }

    // ==================== One-shot reads ====================

    override suspend fun getSrsStatesForDeck(deckId: String): Map<String, CardSrsState> =
        dao.getSrsStatesForDeck(deckId).associate { it.cardId to mapState(it) }

    override suspend fun countReviewsSince(sinceMillis: Long): Long =
        dao.countReviewsSince(sinceMillis)

    override suspend fun getReviewLogsSince(sinceMillis: Long): List<ReviewLog> =
        dao.getReviewLogsSince(sinceMillis).map(::mapLog)

    override suspend fun countDueBefore(cutoffMillis: Long): Long =
        dao.countDueBefore(cutoffMillis)

    // ==================== Writes ====================

    override suspend fun recordReview(
        card: Card,
        rating: CardRating,
        front: ResolvedCardFront,
        stage: StudyStage,
        mode: LearningMode,
        now: Long,
        todayEpochDay: Long
    ): CardSrsState {
        val stored = dao.recordReview(card.id) { previousEntity ->
            val previous = previousEntity?.let(::mapState)
            val next = SrsScheduler.schedule(
                card.id, card.deckId, previous, rating, front, stage, mode, now, todayEpochDay
            )
            ReviewWrite(
                state = next.toEntity(),
                log = ReviewLogEntity(
                    id = Uuid.random().toString(),
                    cardId = card.id,
                    deckId = card.deckId,
                    rating = rating.name,
                    reviewedAt = now,
                    intervalBeforeDays = previous?.intervalDays ?: 0.0,
                    intervalAfterDays = next.intervalDays,
                    easeFactorAfter = next.easeFactor
                )
            )
        }
        return mapState(stored)
    }

    override suspend fun setCardStatusManually(
        card: Card,
        target: CardStatus,
        now: Long,
        todayEpochDay: Long
    ) {
        val previous = dao.getSrsStateForCard(card.id)?.let(::mapState)
        val next = ManualCardStatus.stateFor(
            cardId = card.id,
            deckId = card.deckId,
            previous = previous,
            target = target,
            now = now,
            todayEpochDay = todayEpochDay
        )
        dao.setManualCardStatus(card.id, target.name, next?.toEntity())
    }

    override suspend fun recordPracticeAnswer(
        card: Card,
        rating: CardRating,
        now: Long
    ) {
        dao.insertReviewLog(
            ReviewLogEntity(
                id = Uuid.random().toString(),
                cardId = card.id,
                deckId = card.deckId,
                rating = rating.name,
                reviewedAt = now,
                intervalBeforeDays = PRACTICE_INTERVAL_SENTINEL,
                intervalAfterDays = PRACTICE_INTERVAL_SENTINEL,
                easeFactorAfter = 0.0
            )
        )
    }

    // ==================== Helpers ====================

    private fun CardSrsState.toEntity() = CardSrsStateEntity(
        cardId = cardId,
        deckId = deckId,
        status = status.name,
        easeFactor = easeFactor,
        intervalDays = intervalDays,
        repetitions = repetitions,
        lapses = lapses,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        easyWordFront = easyWordFront,
        easyTranslationFront = easyTranslationFront,
        typingPassed = typingPassed,
        easyDayCount = easyDayCount,
        lastEasyDay = lastEasyDay
    )

    private fun mapState(entity: CardSrsStateEntity): CardSrsState = CardSrsState(
        cardId = entity.cardId,
        deckId = entity.deckId,
        status = CardStatus.entries.find { it.name == entity.status } ?: CardStatus.Learning,
        easeFactor = entity.easeFactor,
        intervalDays = entity.intervalDays,
        repetitions = entity.repetitions,
        lapses = entity.lapses,
        dueAt = entity.dueAt,
        lastReviewedAt = entity.lastReviewedAt,
        easyWordFront = entity.easyWordFront,
        easyTranslationFront = entity.easyTranslationFront,
        typingPassed = entity.typingPassed,
        easyDayCount = entity.easyDayCount,
        lastEasyDay = entity.lastEasyDay
    )

    private fun mapLog(entity: ReviewLogEntity): ReviewLog = ReviewLog(
        id = entity.id,
        cardId = entity.cardId,
        deckId = entity.deckId,
        rating = CardRating.entries.find { it.name == entity.rating } ?: CardRating.Good,
        reviewedAt = entity.reviewedAt,
        intervalBeforeDays = entity.intervalBeforeDays,
        intervalAfterDays = entity.intervalAfterDays,
        easeFactorAfter = entity.easeFactorAfter
    )
}
