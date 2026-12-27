package com.nomi.app.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/**
 * A deck row with its card counts and step tallies. `todayEpochDay` and `requiredEasyDays` are
 * bound by the caller: what is still workable today depends on the learner's calendar day.
 */
private const val DECK_STATS_SELECT = """
SELECT d.*,
       COUNT(c.id) AS totalCards,
       COALESCE(SUM(CASE WHEN c.status = 'Learned' THEN 1 ELSE 0 END), 0) AS learnedCount,
       COALESCE(SUM(s.easyWordFront), 0) AS wordFrontPassedCount,
       COALESCE(SUM(s.easyTranslationFront), 0) AS translationFrontPassedCount,
       COALESCE(SUM(s.typingPassed), 0) AS typingPassedCount,
       COALESCE(SUM(CASE WHEN s.easyDayCount >= :requiredEasyDays THEN 1 ELSE 0 END), 0)
           AS confirmedCount,
       COALESCE(SUM(CASE
           -- LEFT JOIN yields one all-null row for an empty deck; it counts for nothing.
           WHEN c.id IS NULL THEN 0
           WHEN c.status = 'Learned' THEN 0
           WHEN s.cardId IS NULL THEN 1
           WHEN s.easyWordFront = 0 OR s.easyTranslationFront = 0 THEN 1
           WHEN d.learningMode = 'Hard' AND s.typingPassed = 0 THEN 1
           -- Steps done, only the new-day confirmation left: workable from tomorrow.
           WHEN s.easyDayCount < :requiredEasyDays AND s.lastEasyDay < :todayEpochDay THEN 1
           ELSE 0 END), 0) AS pendingTodayCount
FROM DeckEntity d
LEFT JOIN CardEntity c ON c.deckId = d.id
LEFT JOIN CardSrsStateEntity s ON s.cardId = c.id
"""

private const val DECK_STATS_ALL_DECKS = """
GROUP BY d.id
ORDER BY d.createdAt DESC
"""

private const val DECK_STATS_ONE_DECK = """
WHERE d.id = :id
GROUP BY d.id
"""

/** Decks, their cards and the memory of words the learner removed. */
@Suppress("TooManyFunctions") // one statement per method is what a DAO is
@Dao
interface DeckDao {

    @Query(DECK_STATS_SELECT + DECK_STATS_ALL_DECKS)
    fun observeDecksWithStats(todayEpochDay: Long, requiredEasyDays: Int): Flow<List<DeckWithStats>>

    @Query(DECK_STATS_SELECT + DECK_STATS_ALL_DECKS)
    suspend fun getDecksWithStats(todayEpochDay: Long, requiredEasyDays: Int): List<DeckWithStats>

    @Query(DECK_STATS_SELECT + DECK_STATS_ONE_DECK)
    fun observeDeckWithStats(
        id: String,
        todayEpochDay: Long,
        requiredEasyDays: Int
    ): Flow<DeckWithStats?>

    @Query(DECK_STATS_SELECT + DECK_STATS_ONE_DECK)
    suspend fun getDeckWithStats(
        id: String,
        todayEpochDay: Long,
        requiredEasyDays: Int
    ): DeckWithStats?

    /** Cheap existence check that needs none of the per-day stats above. */
    @Query("SELECT COUNT(*) FROM DeckEntity")
    suspend fun countDecks(): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity)

    @Query(
        """
        UPDATE DeckEntity SET name = :name, sourceType = :sourceType,
            learningLanguageCode = :learningLanguageCode, nativeLanguageCode = :nativeLanguageCode,
            isCompleted = :isCompleted
        WHERE id = :id
        """
    )
    suspend fun updateDeck(
        name: String,
        sourceType: String,
        learningLanguageCode: String,
        nativeLanguageCode: String,
        isCompleted: Boolean,
        id: String
    )

    @Query("UPDATE DeckEntity SET isArchived = :archived WHERE id = :id")
    suspend fun setDeckArchived(archived: Boolean, id: String)

    @Query("DELETE FROM DeckEntity WHERE id = :id")
    suspend fun deleteDeck(id: String)

    /** Inserts a deck and its cards atomically. */
    @Transaction
    suspend fun insertDeckWithCards(deck: DeckEntity, cards: List<CardEntity>) {
        insertDeck(deck)
        insertCards(cards)
    }

    /** Deletes a deck and all its cards atomically. */
    @Transaction
    suspend fun deleteDeckWithCards(deckId: String) {
        deleteCardsForDeck(deckId)
        deleteDeck(deckId)
    }

    @Query("SELECT * FROM CardEntity WHERE deckId = :deckId")
    fun observeCardsForDeck(deckId: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM CardEntity WHERE deckId = :deckId")
    suspend fun getCardsForDeck(deckId: String): List<CardEntity>

    @Query("SELECT * FROM CardEntity WHERE id = :id")
    suspend fun getCardById(id: String): CardEntity?

    @Query("SELECT COUNT(*) FROM CardEntity WHERE deckId = :deckId")
    suspend fun getCardCountForDeck(deckId: String): Long

    // Archived decks are set aside: their cards are excluded from the Home hero count
    // and from the Home "study all" queue below.
    //
    // Both queries below count/return only cards with work available *today*: a word whose
    // steps are all passed and which is only waiting for the new-day confirming Easy has
    // nothing the learner could do about it yet, so counting it would promise a session
    // that opens empty.
    @Query(
        """
        SELECT COUNT(*) FROM CardEntity c
        JOIN DeckEntity d ON d.id = c.deckId
        LEFT JOIN CardSrsStateEntity s ON s.cardId = c.id
        WHERE c.status != 'Learned' AND d.isArchived = 0
          AND (s.cardId IS NULL
               OR s.easyWordFront = 0 OR s.easyTranslationFront = 0
               OR (d.learningMode = 'Hard' AND s.typingPassed = 0)
               OR (s.easyDayCount < :requiredEasyDays AND s.lastEasyDay < :todayEpochDay))
        """
    )
    fun observeCardsToReviewCount(todayEpochDay: Long, requiredEasyDays: Int): Flow<Int>

    @Query(
        """
        SELECT c.* FROM CardEntity c
        JOIN DeckEntity d ON d.id = c.deckId
        LEFT JOIN CardSrsStateEntity s ON s.cardId = c.id
        WHERE c.status != 'Learned' AND d.isArchived = 0
          AND (s.cardId IS NULL
               OR s.easyWordFront = 0 OR s.easyTranslationFront = 0
               OR (d.learningMode = 'Hard' AND s.typingPassed = 0)
               OR (s.easyDayCount < :requiredEasyDays AND s.lastEasyDay < :todayEpochDay))
        """
    )
    suspend fun getCardsToStudyToday(todayEpochDay: Long, requiredEasyDays: Int): List<CardEntity>

    /**
     * Every not-yet-learned card, with no day gating — the practice (quiz) pool. Practice
     * never writes SRS state, so there is nothing for it to wait a day for.
     */
    @Query(
        """
        SELECT c.* FROM CardEntity c
        JOIN DeckEntity d ON d.id = c.deckId
        WHERE c.status != 'Learned' AND d.isArchived = 0
        """
    )
    suspend fun getUnlearnedCards(): List<CardEntity>

    @Query("SELECT DISTINCT word FROM CardEntity")
    suspend fun getAllCardWords(): List<String>

    @Query("SELECT COUNT(*) FROM CardEntity WHERE deckId = :deckId AND status = 'Learned'")
    suspend fun getLearnedCardsCount(deckId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity)

    /** Inserts several cards atomically (e.g. a batch generated by AI or scanned from a photo). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>)

    @Update
    suspend fun updateCard(card: CardEntity)

    @Query("DELETE FROM CardEntity WHERE id = :id")
    suspend fun deleteCard(id: String)

    @Query("DELETE FROM CardEntity WHERE deckId = :deckId")
    suspend fun deleteCardsForDeck(deckId: String)

    /**
     * Deletes cards and archives their words into DeletedWordEntity atomically, so
     * future deck generation keeps skipping words the learner explicitly removed.
     */
    @Transaction
    suspend fun deleteCardsArchivingWords(deletedWords: List<DeletedWordEntity>, cardIds: List<String>) {
        deletedWords.forEach { insertDeletedWord(it) }
        cardIds.forEach { deleteCard(it) }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeletedWord(word: DeletedWordEntity)

    @Query("SELECT DISTINCT word FROM DeletedWordEntity")
    suspend fun getAllDeletedWords(): List<String>
}
