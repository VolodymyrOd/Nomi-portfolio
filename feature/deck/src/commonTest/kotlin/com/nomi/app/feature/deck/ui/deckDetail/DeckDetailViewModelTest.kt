package com.nomi.app.feature.deck.ui.deckDetail

import app.cash.turbine.test
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.domain.usecase.SetCardStatusUseCase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardSortOrder
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSrsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.core.testing.TestDispatcherProvider
import com.nomi.app.core.testing.keepCollected
import com.nomi.app.core.testing.runViewModelTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DeckDetailViewModelTest {
    private val decks = FakeDeckRepository()
    private val srs = FakeSrsRepository()
    private val analytics = RecordingAnalyticsService()
    private var online = true

    private val deck = Deck(
        id = "deck",
        name = "Travel",
        cardsToReview = 0,
        totalCards = 3,
        progressPercent = 0,
        sourceType = DeckSource.Manual
    )

    private val cards = listOf(
        card("1", "gate", CardStatus.Learned),
        card("2", "ticket", CardStatus.Learning),
        card("3", "aisle", CardStatus.New)
    )

    private fun card(id: String, word: String, status: CardStatus) =
        Card(id = id, deckId = deck.id, word = word, translation = word, status = status)

    private suspend fun TestScope.viewModel(): DeckDetailViewModel {
        decks.insertDeck(deck)
        decks.insertCards(cards)
        val viewModel = DeckDetailViewModel(
            repository = decks,
            setCardStatusUseCase = SetCardStatusUseCase(srs, CountingWidgetRefresher()),
            connectivity = { online },
            analytics = analytics,
            dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
            deckId = deck.id
        )
        keepCollected(viewModel.uiState)
        return viewModel
    }

    @Test
    fun showsTheDeckWithItsStatusCounts() = runViewModelTest {
        val state = viewModel().uiState.value

        assertEquals("Travel", state.deck?.name)
        assertEquals(listOf("gate", "ticket", "aisle"), state.cards.map { it.word })
        assertEquals(1, state.learnedCount)
        assertEquals(1, state.learningCount)
        assertEquals(1, state.newCount)
    }

    @Test
    fun sortingReordersTheListAndIsReportedOnce() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(DeckDetailAction.SortOrderSelected(CardSortOrder.Alphabetical))
        viewModel.onAction(DeckDetailAction.SortOrderSelected(CardSortOrder.Alphabetical))

        assertEquals(listOf("aisle", "gate", "ticket"), viewModel.uiState.value.cards.map { it.word })
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.DECK_SORT_CHANGED).size)
    }

    @Test
    fun swipingACardAwayOnlyHidesIt() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(DeckDetailAction.CardSwipedAway("2"))

        val state = viewModel.uiState.value
        assertEquals(listOf("gate", "aisle"), state.cards.map { it.word })
        assertEquals(1, state.pendingRemovedCount)
        assertEquals(0, state.learningCount)
        assertEquals(3, decks.currentCards.size)
    }

    @Test
    fun cancellingRestoresTheCardsAndBumpsTheRestoreToken() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.onAction(DeckDetailAction.CardSwipedAway("2"))

        viewModel.onAction(DeckDetailAction.RemovalCancelled)

        val state = viewModel.uiState.value
        assertEquals(3, state.cards.size)
        assertEquals(0, state.pendingRemovedCount)
        assertEquals(1, state.restoreToken)
    }

    @Test
    fun confirmingDeletesTheCardsAndRemembersTheirWords() = runViewModelTest {
        val viewModel = viewModel()
        viewModel.onAction(DeckDetailAction.CardSwipedAway("2"))
        viewModel.onAction(DeckDetailAction.RemovalRequested)
        assertTrue(viewModel.uiState.value.showDeleteConfirmDialog)

        viewModel.onAction(DeckDetailAction.RemovalConfirmed)

        val state = viewModel.uiState.value
        assertFalse(state.showDeleteConfirmDialog)
        assertEquals(0, state.pendingRemovedCount)
        assertEquals(listOf("1", "3"), decks.currentCards.map { it.id })
        // The word stays known, so a later generation does not offer it again.
        assertTrue("ticket" in decks.getExistingWords())
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.CARDS_REMOVED).size)
    }

    @Test
    fun confirmingWithNothingSwipedDeletesNothing() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(DeckDetailAction.RemovalConfirmed)

        assertEquals(3, decks.currentCards.size)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.CARDS_REMOVED).isEmpty())
    }

    @Test
    fun changingAStatusGoesThroughTheSrsStore() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(DeckDetailAction.CardStatusSelected(cards[2], CardStatus.Learned))
        // Picking the status the card already has is not a change.
        viewModel.onAction(DeckDetailAction.CardStatusSelected(cards[0], CardStatus.Learned))

        assertEquals(listOf("3" to CardStatus.Learned), srs.manualStatusChanges)
    }

    @Test
    fun generationOpensWhileOnline() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.effects.test {
            viewModel.onAction(DeckDetailAction.GenerateCardsRequested(DeckCreationMethod.Url))

            assertEquals(DeckDetailEffect.OpenGenerateCards(DeckCreationMethod.Url), awaitItem())
        }
    }

    @Test
    fun generationIsTurnedBackOffline() = runViewModelTest {
        online = false
        val viewModel = viewModel()

        viewModel.effects.test {
            viewModel.onAction(DeckDetailAction.GenerateCardsRequested(DeckCreationMethod.AI))

            assertEquals(DeckDetailEffect.GenerationUnavailableOffline, awaitItem())
        }
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.IMPORT_BLOCKED_OFFLINE).size)
    }
}
