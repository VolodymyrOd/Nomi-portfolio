package com.nomi.app.feature.study.ui.practice

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logPracticeCompleted
import com.nomi.app.core.analytics.logPracticeStarted
import com.nomi.app.core.analytics.logTtsPlayed
import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.study.StageQueueBuilder
import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.domain.usecase.RecordPracticeAnswerUseCase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyItem
import com.nomi.app.core.speech.TextToSpeechService
import com.nomi.app.core.speech.ttsTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class PracticeUiState(
    // The drill format this run was opened in; fixed for its lifetime.
    val mode: PracticeMode,
    val deckName: String = "",
    val session: StudySession = StudySession(),
    // Every word in the deck, used as the quiz's distractor pool. Kept full even as
    // words are learned and drop out of the question queue, so the multiple-choice
    // options stay varied instead of shrinking with the queue.
    val quizPool: List<Card> = emptyList(),
    val deckLanguages: Map<String, Language> = emptyMap(),
    val deckNamesById: Map<String, String> = emptyMap(),
    // True for the mixed "All cards" practice (a null deckId), where each card shows
    // which deck it came from.
    val isAllCardsMode: Boolean = false,
    // Answers given in this run. The only number practice reports — it says how much
    // work was done, never how far along the deck is.
    val answered: Int = 0,
    val isLoaded: Boolean = false
)

sealed interface PracticeAction {
    data class Rated(val rating: CardRating) : PracticeAction
    data class SpeakRequested(val card: Card) : PracticeAction
}

/**
 * Drives the extra-practice screen: a drill over the deck's still-unlearned words in one
 * of the [PracticeMode] formats.
 *
 * Deliberately separate from StudyViewModel rather than an overlay on it. Practice never
 * touches SRS state, stages or the deck percent — answers are logged for the streak and
 * the daily count, and nothing else — so it owns no stage machinery, no completion states
 * and no progress. The queue reshuffles forever; the learner leaves when they're done.
 */
class PracticeViewModel(
    private val repository: DeckRepository,
    private val srsRepository: SrsRepository,
    private val recordPracticeAnswer: RecordPracticeAnswerUseCase,
    private val tts: TextToSpeechService,
    private val analytics: AnalyticsService,
    private val dispatchers: DispatcherProvider,
    private val deckId: String?,
    private val mode: PracticeMode
) : ViewModel() {

    private val _uiState = MutableStateFlow(PracticeUiState(mode = mode))
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private var allCards: List<Card> = emptyList()
    private var deckModesById: Map<String, LearningMode> = emptyMap()
    private val statesById = mutableMapOf<String, CardSrsState>()

    /** Run tallies for the completion event; practice has no end state to hang them off. */
    private var correctThisRun = 0

    init {
        // Same one-shot load as the study session: an observing query would reshuffle the
        // queue underneath the learner as answers are recorded.
        viewModelScope.launch(dispatchers.default) {
            val deckName: String
            val cards: List<Card>
            val states: Map<String, CardSrsState>
            if (deckId == null) {
                deckName = "All cards"
                cards = repository.getUnlearnedCards()
                states = srsRepository.getAllSrsStates()
            } else {
                deckName = repository.getDeckById(deckId)?.name ?: "Study"
                cards = repository.getCardsForDeck(deckId)
                states = srsRepository.getSrsStatesForDeck(deckId)
            }
            allCards = cards
            statesById.clear()
            cards.forEach { card -> states[card.id]?.let { statesById[card.id] = it } }

            val allDecks = repository.getAllDecks()
            val deckLanguages = allDecks.associate { it.id to it.learningLanguage }
            deckModesById = allDecks.associate { it.id to it.learningMode }

            // Warm the voices this run can speak so the first speaker tap plays instantly.
            cards.mapNotNull { deckLanguages[it.deckId] }
                .distinct()
                .forEach { tts.warmUp(it.ttsTag()) }

            val queue = buildQueue()
            _uiState.update {
                it.copy(
                    deckName = deckName,
                    session = StudySession(queue),
                    quizPool = cards,
                    deckLanguages = deckLanguages,
                    deckNamesById = allDecks.associate { deck -> deck.id to deck.name },
                    isAllCardsMode = deckId == null,
                    isLoaded = true
                )
            }
            // Which of the three formats people actually pick — the whole reason practice is
            // instrumented, since all three cost the same to maintain.
            analytics.logPracticeStarted(mode = mode, cardCount = queue.size)
        }
    }

    fun onAction(action: PracticeAction) {
        when (action) {
            is PracticeAction.Rated -> applyRating(action.rating)
            is PracticeAction.SpeakRequested -> speakWord(action.card)
        }
    }

    /**
     * An answer: logged for streak and daily activity, but never written to SRS flags or
     * card status. Exhausting the queue reshuffles it — practice has no completion.
     */
    private fun applyRating(rating: CardRating) {
        val item = _uiState.value.session.currentItem ?: return
        if (rating != CardRating.Again) correctThisRun++
        _uiState.update { state ->
            val next = state.session.rate(rating)
            state.copy(
                session = if (next.currentItem == null) StudySession(buildQueue()) else next,
                answered = state.answered + 1
            )
        }
        viewModelScope.launch {
            recordPracticeAnswer(item.card, rating)
        }
    }

    /**
     * Speaks [card]'s word in its deck's learning language. Only ever the word: the
     * translation is in the learner's native language, so pronouncing it teaches nothing.
     */
    private fun speakWord(card: Card) {
        val language = _uiState.value.deckLanguages[card.deckId] ?: return
        analytics.logTtsPlayed(screen = "practice")
        tts.speak(card.word, language.ttsTag())
    }

    override fun onCleared() {
        // Practice has no completion state — the queue reshuffles forever — so leaving the
        // screen is the only moment the run can be measured. A run with no answers is skipped:
        // it is a mis-tap, not practice.
        val answered = _uiState.value.answered
        if (answered > 0) {
            analytics.logPracticeCompleted(
                mode = mode,
                cardCount = answered,
                correctCount = correctThisRun
            )
        }
        // Leaving the screen must silence the current word — including one still queued
        // behind a slow engine init on Android.
        tts.stop()
        super.onCleared()
    }

    /**
     * The still-unlearned words, direction fixed per card id so a word always shows the
     * same way within a run. A word already learned under its deck's mode drops out — it is
     * no longer in the study pool — but if that empties the queue we fall back to every
     * word, so practice always has something to show.
     *
     * [PracticeMode.Typing] is the exception on direction: like the typing stage it always
     * puts the translation up front, so the learner produces the learning-language word
     * rather than typing their own language back.
     */
    private fun buildQueue(): List<StudyItem> {
        val unlearned = allCards.filter { card ->
            val state = statesById[card.id]
            !StageQueueBuilder.isWordLearned(
                mode = deckModesById[card.deckId] ?: LearningMode.Simple,
                easyWordFront = state?.easyWordFront == true,
                easyTranslationFront = state?.easyTranslationFront == true,
                typingPassed = state?.typingPassed == true,
                easyDayCount = state?.easyDayCount ?: 0
            )
        }
        return unlearned.ifEmpty { allCards }
            .map { card ->
                val front = when {
                    mode == PracticeMode.Typing -> ResolvedCardFront.Translation
                    card.id.hashCode() % 2 == 0 -> ResolvedCardFront.Word
                    else -> ResolvedCardFront.Translation
                }
                StudyItem(card, front)
            }
            .shuffled()
    }
}
