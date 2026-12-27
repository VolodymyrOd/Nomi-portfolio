package com.nomi.app.core.domain.usecase

import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSrsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Each of these writes can move the widget's numbers, so each must refresh it exactly once. */
class ProgressUseCasesTest {

    private val srs = FakeSrsRepository()
    private val decks = FakeDeckRepository()
    private val widget = CountingWidgetRefresher()

    private val deck = Deck(
        id = "deck",
        name = "Travel",
        cardsToReview = 0,
        totalCards = 1,
        progressPercent = 0,
        sourceType = DeckSource.Manual
    )
    private val learningCard =
        Card(id = "a", deckId = "deck", word = "a", translation = "a", status = CardStatus.Learning)

    @Test
    fun practiceAnswerIsLoggedAndRefreshesTheWidget() = runTest {
        RecordPracticeAnswerUseCase(srs, widget)(learningCard, CardRating.Good)

        assertEquals(listOf("a"), srs.practiceAnswers)
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun settingANewStatusWritesItAndRefreshesTheWidget() = runTest {
        SetCardStatusUseCase(srs, widget)(learningCard, CardStatus.Learned)

        assertEquals(listOf("a" to CardStatus.Learned), srs.manualStatusChanges)
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun settingTheStatusTheCardAlreadyHasDoesNothing() = runTest {
        SetCardStatusUseCase(srs, widget)(learningCard, CardStatus.Learning)

        assertTrue(srs.manualStatusChanges.isEmpty())
        assertEquals(0, widget.refreshCount)
    }

    @Test
    fun changingTheLearningModeUpdatesTheDeckAndRefreshesTheWidget() = runTest {
        decks.insertDeck(deck)

        ChangeDeckLearningModeUseCase(decks, widget)("deck", LearningMode.Hard)

        assertEquals(LearningMode.Hard, decks.currentDecks.single().learningMode)
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun resettingOneDeckPutsItsWordsBackToNew() = runTest {
        decks.createDeckWithCards(deck, listOf(learningCard))

        ResetProgressUseCase(decks, widget).deck("deck")

        assertEquals(CardStatus.New, decks.currentCards.single().status)
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun resettingEverythingCoversEveryDeck() = runTest {
        decks.createDeckWithCards(deck, listOf(learningCard))

        ResetProgressUseCase(decks, widget).everything()

        assertEquals(1, decks.resetAllCount)
        assertEquals(CardStatus.New, decks.currentCards.single().status)
        assertEquals(1, widget.refreshCount)
    }
}
