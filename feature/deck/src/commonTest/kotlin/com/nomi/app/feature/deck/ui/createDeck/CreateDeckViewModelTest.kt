package com.nomi.app.feature.deck.ui.createDeck

import app.cash.turbine.test
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSettingsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.core.testing.runViewModelTest
import com.nomi.app.feature.deck.FakeDeckGenerator
import com.nomi.app.feature.deck.FakeSourceContentReader
import com.nomi.app.feature.deck.domain.CardSource
import com.nomi.app.feature.deck.domain.GenerateCardsUseCase
import com.nomi.app.feature.deck.generatedCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreateDeckViewModelTest {
    private val decks = FakeDeckRepository()
    private val settings = FakeSettingsRepository().apply {
        learningLanguage = Language.Spanish
        learningMode = LearningMode.Hard
    }
    private val analytics = RecordingAnalyticsService()
    private val generator = FakeDeckGenerator(cards = listOf(generatedCard("hola"), generatedCard("adios")))

    private fun viewModel() = CreateDeckViewModel(
        repository = decks,
        generateCards = GenerateCardsUseCase(
            deckGenerator = generator,
            contentReader = FakeSourceContentReader(),
            connectivity = { true },
            deckRepository = decks,
            analytics = analytics
        ),
        settings = settings,
        analytics = analytics
    )

    private fun submit(method: DeckCreationMethod, source: CardSource?, name: String = "Saludos") =
        CreateDeckAction.Submit(
            method = method,
            name = name,
            learningLanguage = Language.Spanish,
            nativeLanguage = Language.Ukrainian,
            level = LanguageLevel.A2,
            source = source,
            skipKnownWords = false
        )

    @Test
    fun formDefaultsComeFromTheLearnersProfile() {
        val state = viewModel().uiState.value

        assertEquals(Language.Spanish, state.defaultLearningLanguage)
        assertEquals(Language.Ukrainian, state.defaultNativeLanguage)
    }

    @Test
    fun manualDeckIsCreatedEmptyWithNoSummary() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.effects.test {
            viewModel.onAction(submit(DeckCreationMethod.Manual, source = null))

            val created = awaitItem() as CreateDeckEffect.DeckCreated
            assertNull(created.result)
            assertEquals(created.deckId, decks.currentDecks.single().id)
        }
        val deck = decks.currentDecks.single()
        assertEquals("Saludos", deck.name)
        assertEquals(DeckSource.Manual, deck.sourceType)
        // The app-wide default is snapshotted onto the deck at creation.
        assertEquals(LearningMode.Hard, deck.learningMode)
        assertTrue(decks.currentCards.isEmpty())
        assertTrue(generator.titleRequests.isEmpty())
        assertFalse(viewModel.uiState.value.isProcessing)
    }

    @Test
    fun generatedDeckIsSavedWithItsCardsAndSummarised() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.effects.test {
            viewModel.onAction(submit(DeckCreationMethod.AI, CardSource.Topic(wordCount = 2)))

            val created = awaitItem() as CreateDeckEffect.DeckCreated
            assertEquals(2, created.result?.added)
            assertEquals(0, created.result?.skipped)
        }
        val deck = decks.currentDecks.single()
        assertEquals(DeckSource.AIGenerated, deck.sourceType)
        assertEquals(listOf("hola", "adios"), decks.currentCards.map { it.word })
        assertTrue(decks.currentCards.all { it.deckId == deck.id })
    }

    @Test
    fun firstDeckIsReportedAsSuch() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(submit(DeckCreationMethod.Manual, source = null))
        viewModel.onAction(submit(DeckCreationMethod.Manual, source = null, name = "Second"))

        val firstFlags = analytics.eventsNamed(AnalyticsEvents.DECK_CREATED).map { it.params.values }
        assertEquals(2, firstFlags.size)
        assertTrue(firstFlags[0] != firstFlags[1])
    }
}
