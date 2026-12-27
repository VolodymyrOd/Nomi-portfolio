package com.nomi.app.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction

/** Whole-database wipes, used when the account is deleted. */
@Dao
interface UserDataDao {

    @Query("DELETE FROM ReviewLogEntity")
    suspend fun deleteAllReviewLogs()

    @Query("DELETE FROM DeletedWordEntity")
    suspend fun deleteAllDeletedWords()

    @Query("DELETE FROM CardSrsStateEntity")
    suspend fun deleteAllSrsStates()

    @Query("DELETE FROM CardEntity")
    suspend fun deleteAllCards()

    @Query("DELETE FROM DeckEntity")
    suspend fun deleteAllDecks()

    /**
     * Wipes every table when the account is deleted.
     *
     * [ReviewLogEntity] and [DeletedWordEntity] carry no foreign key on purpose - statistics and
     * the deleted-word memory are meant to outlive the cards they came from - so a cascade from
     * [DeckEntity] would leave both behind. They are deleted explicitly, and first, so the
     * transaction fails closed rather than half-done.
     */
    @Transaction
    suspend fun deleteAllUserData() {
        deleteAllReviewLogs()
        deleteAllDeletedWords()
        deleteAllSrsStates()
        deleteAllCards()
        deleteAllDecks()
    }
}
