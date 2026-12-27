package com.nomi.app.feature.study.ui

import androidx.lifecycle.ViewModelStore
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.domain.review.AppReviewLauncher
import com.nomi.app.core.domain.review.ReviewPromptManager
import com.nomi.app.core.domain.study.StudyCompletion
import com.nomi.app.core.domain.usecase.ChangeDeckLearningModeUseCase
import com.nomi.app.core.domain.usecase.LoadStudySessionUseCase
import com.nomi.app.core.domain.usecase.RecordReviewUseCase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyStage
import com.nomi.app.core.speech.TextToSpeechService
import com.nomi.app.core.speech.ttsTag
import com.nomi.app.core.testing.CountingReminderRefresher
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSettingsRepository
import com.nomi.app.core.testing.FakeSrsRepository
import com.nomi.app.core.testing.FakeStatisticsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.core.testing.TestDispatcherProvider
import com.nomi.app.core.testing.emptyOverallStatistics
import com.nomi.app.core.testing.runViewModelTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class RecordingTextToSpeech : TextToSpeechService {
    val warmedUp = mutableListOf<String>()
    val spoken = mutableListOf<Pair<String, String>>()
    var stopCount = 0

    override fun warmUp(languageCode: String) {
        warmedUp += languageCode
    }

    override fun speak(text: String, languageCode: String) {
        spoken += text to languageCode
    }

    override fun stop() {
        stopCount++
    }

    override fun shutdown() = Unit
}

private class CountingReviewLauncher : AppReviewLauncher {
    var requests = 0

    override suspend fun requestReview() {
        requests++
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest {
    private val decks = FakeDeckRepository()
    private val srs = FakeSrsRepository(clock = { NOON })
    private val statistics = FakeStatisticsRepository()
    private val settings = FakeSettingsRepository().apply { dailyTarget = 30 }
    private val analytics = RecordingAnalyticsService()
    private val tts = RecordingTextToSpeech()
    private val widget = CountingWidgetRefresher()

    private val deck = Deck(
        id = "deck",
        name = "Viajes",
        cardsToReview = 2,
        totalCards = 2,
        progressPercent = 0,
        sourceType = DeckSource.Manual,
        learningLanguage = Language.Spanish
    )

    private fun card(id: String) = Card(id = id, deckId = deck.id, word = id, translation = "$id-uk")

    private suspend fun seed(vararg cardIds: String) {
        decks.insertDeck(deck)
        decks.insertCards(cardIds.map(::card))
    }

    private fun TestScope.viewModel(deckId: String? = deck.id) = StudyViewModel(
        loadStudySession = LoadStudySessionUseCase(decks, srs, settings),
        statisticsRepository = statistics,
        settings = settings,
        recordReview = RecordReviewUseCase(
            srsRepository = srs,
            deckRepository = decks,
            settings = settings,
            analytics = analytics,
            reminders = CountingReminderRefresher(),
            widget = widget,
            clock = { NOON },
            timeZone = { TimeZone.UTC }
        ),
        changeDeckLearningMode = ChangeDeckLearningModeUseCase(decks, widget),
        tts = tts,
        reviewPrompt = ReviewPromptManager(settings, CountingReviewLauncher(), analytics),
        analytics = analytics,
        dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        deckId = deckId
    )

    @Test
    fun loadsTheDecksQueueAndWarmsUpItsVoice() = runViewModelTest {
        seed("hola", "adios")
        statistics.overall.value = emptyOverallStatistics(streakDays = 3, reviewsToday = 5)

        val state = viewModel().uiState.value

        assertTrue(state.isLoaded)
        assertEquals("Viajes", state.deckName)
        assertFalse(state.isAllCardsMode)
        assertEquals(2, state.totalWords)
        assertNotNull(state.session.currentItem)
        assertNull(state.completion)
        assertEquals(StudyStage.Cards, state.stage)
        assertEquals(30, state.dailyTarget)
        assertEquals(3, state.streakDays)
        assertEquals(5, state.studiedTodayBaseline)
        assertEquals(listOf(Language.Spanish.ttsTag()), tts.warmedUp)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.STUDY_SESSION_STARTED).size)
    }

    @Test
    fun anEmptyDeckIsDoneStraightAway() = runViewModelTest {
        seed()

        val state = viewModel().uiState.value

        assertEquals(StudyCompletion.AllDone, state.completion)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.STUDY_SESSION_COMPLETED).size)
    }

    @Test
    fun aMixedSessionDrawsFromEveryDeck() = runViewModelTest {
        seed("hola")
        decks.insertDeck(deck.copy(id = "other", name = "Comida"))
        decks.insertCard(card("pan").copy(deckId = "other"))

        val state = viewModel(deckId = null).uiState.value

        assertTrue(state.isAllCardsMode)
        assertEquals(2, state.totalWords)
        assertEquals(mapOf("deck" to "Viajes", "other" to "Comida"), state.deckNamesById)
    }

    @Test
    fun ratingRecordsTheReviewAndMovesOn() = runViewModelTest {
        seed("hola", "adios")
        val viewModel = viewModel()
        val first = viewModel.uiState.value.session.currentItem

        viewModel.onAction(StudyAction.Rated(CardRating.Good))

        val state = viewModel.uiState.value
        assertEquals(1, state.session.cardsStudied)
        assertTrue(state.session.currentItem != first)
        assertEquals(listOf(first?.card?.id), srs.currentLogs.map { it.cardId })
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun ratingEverythingEndsTheStageWithACompletion() = runViewModelTest {
        seed("hola", "adios")
        srs.statusAfterReview = CardStatus.Learned
        val viewModel = viewModel()

        var guard = 0
        while (viewModel.uiState.value.session.currentItem != null && guard++ < MAX_RATINGS) {
            viewModel.onAction(StudyAction.Rated(CardRating.Easy))
        }

        assertNotNull(viewModel.uiState.value.completion)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.STUDY_SESSION_COMPLETED).size)
    }

    @Test
    fun speakingUsesTheLanguageOfTheCardsDeck() = runViewModelTest {
        seed("hola")
        val viewModel = viewModel()

        viewModel.onAction(StudyAction.SpeakRequested(card("hola")))
        // A card whose deck is gone has no language to speak in.
        viewModel.onAction(StudyAction.SpeakRequested(card("hola").copy(deckId = "missing")))

        assertEquals(listOf("hola" to Language.Spanish.ttsTag()), tts.spoken)
    }

    @Test
    fun switchingASingleDeckToHardIsSavedOnTheDeck() = runViewModelTest {
        seed("hola")
        val viewModel = viewModel()

        viewModel.onAction(StudyAction.LearningModeSelected(LearningMode.Hard))

        assertEquals(LearningMode.Hard, viewModel.uiState.value.learningMode)
        assertEquals(LearningMode.Hard, decks.getDeckById(deck.id)?.learningMode)
    }

    @Test
    fun switchingTheMixedSessionTouchesNoDeck() = runViewModelTest {
        seed("hola")
        val viewModel = viewModel(deckId = null)

        viewModel.onAction(StudyAction.LearningModeSelected(LearningMode.Hard))

        assertEquals(LearningMode.Hard, viewModel.uiState.value.learningMode)
        assertEquals(LearningMode.Simple, decks.getDeckById(deck.id)?.learningMode)
    }

    @Test
    fun leavingMidSessionIsReportedAndSilencesSpeech() = runViewModelTest {
        seed("hola", "adios")
        val store = ViewModelStore()
        store.put("study", viewModel())

        store.clear()

        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.STUDY_SESSION_ABANDONED).size)
        assertEquals(1, tts.stopCount)
    }

    @Test
    fun leavingAfterFinishingIsNotAnAbandonment() = runViewModelTest {
        seed()
        val store = ViewModelStore()
        store.put("study", viewModel())

        store.clear()

        assertTrue(analytics.eventsNamed(AnalyticsEvents.STUDY_SESSION_ABANDONED).isEmpty())
    }

    private companion object {
        const val NOON = 12 * 60 * 60 * 1000L
        const val MAX_RATINGS = 50
    }
}
