package com.nomi.app.core.domain.repository

import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.localEpochDay
import com.nomi.app.core.domain.study.ManualCardStatus
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.ReviewLog
import com.nomi.app.core.model.StudyStage
import kotlinx.coroutines.flow.Flow

/**
 * SRS tracking state and review history.
 *
 * [recordReview] is the single write path for study answers: the new state, the review log
 * entry and the card's status snapshot are persisted atomically.
 */
interface SrsRepository {
    fun observeSrsStatesForDeck(deckId: String): Flow<Map<String, CardSrsState>>

    fun observeAllSrsStates(): Flow<List<CardSrsState>>

    suspend fun getAllSrsStates(): Map<String, CardSrsState>

    fun observeReviewLogsSince(sinceMillis: Long): Flow<List<ReviewLog>>

    fun observeReviewLogsForDeck(deckId: String): Flow<List<ReviewLog>>

    suspend fun getSrsStatesForDeck(deckId: String): Map<String, CardSrsState>

    /** Number of reviews recorded at or after [sinceMillis]; used for the daily-target reminder check. */
    suspend fun countReviewsSince(sinceMillis: Long): Long

    suspend fun getReviewLogsSince(sinceMillis: Long): List<ReviewLog>

    /** Studied cards due before [cutoffMillis]; the reminder/widget "due today" count. */
    suspend fun countDueBefore(cutoffMillis: Long): Long

    /**
     * Applies [rating] to [card] and persists the outcome atomically. [front] is the
     * side that was showing when the answer was given and [stage] which learning
     * stage produced it, so the scheduler can track per-step mastery for the
     * current [mode]. [todayEpochDay] is the learner's local day, which the scheduler
     * needs for the "Easy on two different days" rule but must not read itself.
     * Returns the card's new SRS state.
     */
    suspend fun recordReview(
        card: Card,
        rating: CardRating,
        front: ResolvedCardFront,
        stage: StudyStage,
        mode: LearningMode,
        now: Long = currentTimeMillis(),
        todayEpochDay: Long = localEpochDay(now)
    ): CardSrsState

    /**
     * Sets [card]'s status by hand, from the deck's word list.
     *
     * No review log is written: this is not a review, so it must not feed the
     * streak, the daily target or the retention figures. [ManualCardStatus] derives the
     * SRS state that has to back the status so a later learning-mode change (which
     * recomputes statuses from the per-step flags) cannot undo it.
     */
    suspend fun setCardStatusManually(
        card: Card,
        target: CardStatus,
        now: Long = currentTimeMillis(),
        todayEpochDay: Long = localEpochDay(now)
    )

    /**
     * Logs a practice (quiz) answer without touching SRS state or card status —
     * practice never affects learning progress. The sentinel interval of -1 keeps
     * the log out of retention (≥ 1 day) and new-cards (== 0) statistics while
     * still counting toward streak and daily activity.
     */
    suspend fun recordPracticeAnswer(
        card: Card,
        rating: CardRating,
        now: Long = currentTimeMillis()
    )
}
