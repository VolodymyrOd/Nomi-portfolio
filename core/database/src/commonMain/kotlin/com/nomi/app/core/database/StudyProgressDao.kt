package com.nomi.app.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/** What a review writes besides the card snapshot; see [StudyProgressDao.recordReview]. */
class ReviewWrite(
    val state: CardSrsStateEntity,
    val log: ReviewLogEntity
)

/**
 * Everything a study answer touches: SRS state, the review log, and the status snapshot kept on
 * the card. They live in one DAO because they must move in one transaction - a DAO here is
 * drawn around a transaction boundary, not around a table.
 */
@Suppress("TooManyFunctions") // one statement per method is what a DAO is
@Dao
interface StudyProgressDao {

    @Query("SELECT * FROM CardSrsStateEntity WHERE cardId = :cardId")
    suspend fun getSrsStateForCard(cardId: String): CardSrsStateEntity?

    @Query("SELECT * FROM CardSrsStateEntity WHERE deckId = :deckId")
    fun observeSrsStatesForDeck(deckId: String): Flow<List<CardSrsStateEntity>>

    @Query("SELECT * FROM CardSrsStateEntity WHERE deckId = :deckId")
    suspend fun getSrsStatesForDeck(deckId: String): List<CardSrsStateEntity>

    @Query("SELECT * FROM CardSrsStateEntity")
    fun observeAllSrsStates(): Flow<List<CardSrsStateEntity>>

    @Query("SELECT * FROM CardSrsStateEntity")
    suspend fun getAllSrsStates(): List<CardSrsStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSrsState(state: CardSrsStateEntity)

    /**
     * Runs a study answer atomically: reads the previous SRS state, lets [compute]
     * derive the new state and review log, then stores both and refreshes the
     * denormalized status snapshot on CardEntity, so the three representations can
     * never drift apart. Returns the stored state.
     */
    @Transaction
    suspend fun recordReview(cardId: String, compute: (CardSrsStateEntity?) -> ReviewWrite): CardSrsStateEntity {
        val write = compute(getSrsStateForCard(cardId))
        upsertSrsState(write.state)
        insertReviewLog(write.log)
        // Keep the snapshot on CardEntity in sync so existing deck queries
        // (mastery, cards-to-review counts) stay correct without a join.
        updateCardStatus(write.state.status, write.state.dueAt, cardId)
        return write.state
    }

    @Query("DELETE FROM CardSrsStateEntity WHERE cardId = :cardId")
    suspend fun deleteSrsStateForCard(cardId: String)

    /**
     * Stores a status the learner set by hand: the SRS row and the denormalized snapshot
     * on CardEntity move together, exactly as they do for a real review. A null [state]
     * deletes the row, which is what makes the card New again.
     */
    @Transaction
    suspend fun setManualCardStatus(cardId: String, status: String, state: CardSrsStateEntity?) {
        if (state == null) deleteSrsStateForCard(cardId) else upsertSrsState(state)
        updateCardStatus(status, state?.dueAt, cardId)
    }

    @Query("UPDATE CardEntity SET status = :status, nextReviewAt = :nextReviewAt WHERE id = :id")
    suspend fun updateCardStatus(status: String, nextReviewAt: Long?, id: String)

    @Query(
        """
        UPDATE CardSrsStateEntity SET status =
            CASE WHEN easyWordFront = 1 AND easyTranslationFront = 1
                      AND (:requireTyping = 0 OR typingPassed = 1)
                      AND easyDayCount >= :requiredEasyDays
                 THEN 'Learned' ELSE 'Learning' END
        WHERE deckId = :deckId
        """
    )
    suspend fun recomputeSrsStatuses(deckId: String, requireTyping: Boolean, requiredEasyDays: Int)

    @Query(
        """
        UPDATE CardEntity SET status =
            (SELECT s.status FROM CardSrsStateEntity s WHERE s.cardId = CardEntity.id)
        WHERE id IN (SELECT cardId FROM CardSrsStateEntity WHERE deckId = :deckId)
        """
    )
    suspend fun syncCardStatusSnapshots(deckId: String)

    @Query("UPDATE DeckEntity SET learningMode = :mode WHERE id = :id")
    suspend fun setDeckLearningMode(mode: String, id: String)

    /**
     * Switches a single deck's learning mode and re-derives that deck's studied
     * cards' Learned/Learning status from their per-step flags (Hard mode
     * additionally requires the typing step, and every mode requires
     * [requiredEasyDays] different days with an Easy), refreshing the CardEntity
     * snapshots. Scoped to one deck: other decks keep their own mode and figures
     * untouched.
     */
    @Transaction
    suspend fun changeDeckLearningMode(
        deckId: String,
        mode: String,
        requireTyping: Boolean,
        requiredEasyDays: Int
    ) {
        setDeckLearningMode(mode, deckId)
        recomputeSrsStatuses(deckId, requireTyping, requiredEasyDays)
        syncCardStatusSnapshots(deckId)
    }

    /** Studied cards in the deck — zero means there is no progress to reset. */
    @Query("SELECT COUNT(*) FROM CardSrsStateEntity WHERE deckId = :deckId")
    suspend fun countSrsStatesForDeck(deckId: String): Long

    @Query("DELETE FROM CardSrsStateEntity WHERE deckId = :deckId")
    suspend fun deleteSrsStatesForDeck(deckId: String)

    @Query("UPDATE CardEntity SET status = 'New', nextReviewAt = NULL WHERE deckId = :deckId")
    suspend fun resetCardStatusesForDeck(deckId: String)

    @Query("DELETE FROM CardSrsStateEntity")
    suspend fun deleteEverySrsState()

    @Query("UPDATE CardEntity SET status = 'New', nextReviewAt = NULL")
    suspend fun resetAllCardStatuses()

    @Query("UPDATE DeckEntity SET isArchived = 0, isCompleted = 0 WHERE id = :id")
    suspend fun clearDeckCompletion(id: String)

    @Query("UPDATE DeckEntity SET isArchived = 0, isCompleted = 0")
    suspend fun clearAllDeckCompletion()

    /**
     * Puts every word of one deck back to New.
     *
     * [ReviewLogEntity] is deliberately left alone: the history is what statistics and the
     * streak are built from, and starting a deck over is not a reason to lose the days the
     * learner actually studied. The deck is un-archived and un-completed too - a deck
     * auto-archives the moment its last word is learned, and leaving it archived at 0%
     * would hide the deck the learner just asked to study again.
     */
    @Transaction
    suspend fun resetDeckProgress(deckId: String) {
        deleteSrsStatesForDeck(deckId)
        resetCardStatusesForDeck(deckId)
        clearDeckCompletion(deckId)
    }

    /** [resetDeckProgress] for every deck at once; review history survives here too. */
    @Transaction
    suspend fun resetAllProgress() {
        deleteEverySrsState()
        resetAllCardStatuses()
        clearAllDeckCompletion()
    }

    @Insert
    suspend fun insertReviewLog(log: ReviewLogEntity)

    @Query("SELECT * FROM ReviewLogEntity WHERE reviewedAt >= :sinceMillis ORDER BY reviewedAt ASC")
    fun observeReviewLogsSince(sinceMillis: Long): Flow<List<ReviewLogEntity>>

    @Query("SELECT COUNT(*) FROM ReviewLogEntity WHERE reviewedAt >= :sinceMillis")
    suspend fun countReviewsSince(sinceMillis: Long): Long

    @Query("SELECT * FROM ReviewLogEntity WHERE reviewedAt >= :sinceMillis ORDER BY reviewedAt ASC")
    suspend fun getReviewLogsSince(sinceMillis: Long): List<ReviewLogEntity>

    /** Studied cards due before [cutoffMillis]; drives the reminder/widget "due today" count. */
    @Query("SELECT COUNT(*) FROM CardSrsStateEntity WHERE dueAt < :cutoffMillis")
    suspend fun countDueBefore(cutoffMillis: Long): Long

    @Query("SELECT * FROM ReviewLogEntity WHERE deckId = :deckId ORDER BY reviewedAt ASC")
    fun observeReviewLogsForDeck(deckId: String): Flow<List<ReviewLogEntity>>
}
