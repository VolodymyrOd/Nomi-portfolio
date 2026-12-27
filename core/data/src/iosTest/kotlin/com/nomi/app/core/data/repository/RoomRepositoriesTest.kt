package com.nomi.app.core.data.repository

import androidx.room3.Room
import com.nomi.app.core.database.NomiDatabase
import com.nomi.app.core.database.buildNomiDatabase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The repositories against a real in-memory database, so the SQL, the transactions and the
 * foreign keys are the ones that ship. The fakes in `core:testing` mirror these contracts;
 * this is where the contracts themselves are pinned down.
 */
class RoomRepositoriesTest {
    private val database: NomiDatabase =
        Room.inMemoryDatabaseBuilder<NomiDatabase>().buildNomiDatabase(Dispatchers.Default)
    private val decks = RoomDeckRepository(database.deckDao(), database.studyProgressDao())
    private val srs = RoomSrsRepository(database.studyProgressDao())

    @AfterTest
    fun close() = database.close()

    private fun deck(id: String = "deck") = Deck(
        id = id,
        name = "Travel",
        cardsToReview = 0,
        totalCards = 0,
        progressPercent = 0,
        sourceType = DeckSource.Manual
    )

    private fun card(id: String, deckId: String = "deck") =
        Card(id = id, deckId = deckId, word = id, translation = "$id-uk")

    private suspend fun review(card: Card, rating: CardRating = CardRating.Good, now: Long = NOON) =
        srs.recordReview(
            card = card,
            rating = rating,
            front = ResolvedCardFront.Word,
            stage = StudyStage.Cards,
            mode = LearningMode.Simple,
            now = now,
            todayEpochDay = 0
        )

    @Test
    fun aDeckIsStoredWithItsCardsAndDerivedCounts() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate"), card("ticket")))

        val stored = decks.getDeckById("deck")

        assertEquals("Travel", stored?.name)
        assertEquals(2, stored?.totalCards)
        // Nothing studied yet, so every word is waiting.
        assertEquals(2, stored?.cardsToReview)
        assertEquals(0, stored?.learnedCards)
        assertEquals(setOf("gate", "ticket"), decks.getCardsForDeck("deck").map { it.word }.toSet())
        assertEquals(2, decks.observeTotalCardsToReview().first())
    }

    @Test
    fun deletingADeckTakesItsCardsAndTheirProgressWithIt() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))
        review(card("gate"))

        decks.deleteDeck("deck")

        assertNull(decks.getDeckById("deck"))
        assertTrue(decks.getCardsForDeck("deck").isEmpty())
        // The SRS row goes by foreign-key cascade; the review history is meant to outlive it.
        assertTrue(srs.getAllSrsStates().isEmpty())
        assertEquals(1, srs.countReviewsSince(0))
    }

    @Test
    fun removedWordsAreRememberedSoGenerationSkipsThem() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("Gate"), card("ticket")))

        decks.deleteCardsAndArchiveWords(decks.getCardsForDeck("deck").filter { it.word == "Gate" })

        assertEquals(listOf("ticket"), decks.getCardsForDeck("deck").map { it.word })
        assertEquals(setOf("gate", "ticket"), decks.getExistingWords())
    }

    @Test
    fun aReviewWritesStateLogAndCardSnapshotTogether() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))

        val state = review(card("gate"))

        assertEquals(state, srs.getSrsStatesForDeck("deck")["gate"])
        assertEquals(listOf("gate"), srs.getReviewLogsSince(0).map { it.cardId })
        // The status on the card is a denormalized copy of the SRS state.
        assertEquals(state.status, decks.getCardById("gate")?.status)
        assertEquals(1, state.repetitions)
    }

    @Test
    fun aSecondReviewBuildsOnTheFirst() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))

        review(card("gate"))
        val second = review(card("gate"), now = NOON + 1)

        assertEquals(2, second.repetitions)
        assertEquals(2, srs.countReviewsSince(0))
        assertEquals(1, srs.getAllSrsStates().size)
    }

    @Test
    fun practiceAnswersAreLoggedButChangeNoProgress() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))

        srs.recordPracticeAnswer(card("gate"), CardRating.Good, now = NOON)

        assertEquals(1, srs.countReviewsSince(0))
        assertTrue(srs.getAllSrsStates().isEmpty())
        assertEquals(CardStatus.New, decks.getCardById("gate")?.status)
    }

    @Test
    fun resettingADeckClearsProgressButKeepsHistory() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))
        review(card("gate"))
        decks.setDeckArchived("deck", archived = true)
        assertTrue(decks.hasProgress("deck"))

        decks.resetDeckProgress("deck")

        assertFalse(decks.hasProgress("deck"))
        assertEquals(CardStatus.New, decks.getCardById("gate")?.status)
        // Starting over is not a reason to lose the days actually studied...
        assertEquals(1, srs.countReviewsSince(0))
        // ...and a deck asked to be studied again must not stay hidden.
        assertEquals(false, decks.getDeckById("deck")?.isArchived)
    }

    @Test
    fun archivedDecksAreLeftOutOfTheStudyPool() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))
        decks.createDeckWithCards(deck("old"), listOf(card("hello", deckId = "old")))

        decks.setDeckArchived("old", archived = true)

        assertEquals(1, decks.observeTotalCardsToReview().first())
        assertEquals(listOf("gate"), decks.getCardsToStudyToday().map { it.word })
        assertEquals(listOf("gate"), decks.getUnlearnedCards().map { it.word })
    }

    @Test
    fun aManualStatusMovesTheSrsRowAndTheSnapshotTogether() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate")))

        srs.setCardStatusManually(card("gate"), CardStatus.Learned, now = NOON, todayEpochDay = 0)
        assertEquals(CardStatus.Learned, decks.getCardById("gate")?.status)
        assertEquals(CardStatus.Learned, srs.getAllSrsStates()["gate"]?.status)
        assertTrue(decks.isDeckFullyLearned("deck"))

        srs.setCardStatusManually(card("gate"), CardStatus.New, now = NOON, todayEpochDay = 0)
        assertEquals(CardStatus.New, decks.getCardById("gate")?.status)
        // New is the absence of a row, not a row saying New.
        assertTrue(srs.getAllSrsStates().isEmpty())
        // A hand-set status is not a review.
        assertEquals(0, srs.countReviewsSince(0))
    }

    @Test
    fun deletingTheAccountEmptiesEveryTable() = runTest {
        decks.createDeckWithCards(deck(), listOf(card("gate"), card("ticket")))
        review(card("gate"))
        decks.deleteCardsAndArchiveWords(decks.getCardsForDeck("deck").filter { it.word == "ticket" })

        database.userDataDao().deleteAllUserData()

        assertTrue(decks.getAllDecks().isEmpty())
        assertTrue(srs.getAllSrsStates().isEmpty())
        assertEquals(0, srs.countReviewsSince(0))
        assertTrue(decks.getExistingWords().isEmpty())
    }

    private companion object {
        const val NOON = 12 * 60 * 60 * 1000L
    }
}
