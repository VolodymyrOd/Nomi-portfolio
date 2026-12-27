package com.nomi.app.feature.study.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logLearningModeChanged
import com.nomi.app.core.analytics.logStudySessionAbandoned
import com.nomi.app.core.analytics.logStudySessionCompleted
import com.nomi.app.core.analytics.logStudySessionStarted
import com.nomi.app.core.analytics.logStudyStageCompleted
import com.nomi.app.core.analytics.logTtsPlayed
import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import com.nomi.app.core.domain.review.ReviewPromptManager
import com.nomi.app.core.domain.study.StudyCompletion
import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.domain.study.StudySessionController
import com.nomi.app.core.domain.usecase.ChangeDeckLearningModeUseCase
import com.nomi.app.core.domain.usecase.LoadStudySessionUseCase
import com.nomi.app.core.domain.usecase.RecordReviewUseCase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyStage
import com.nomi.app.core.speech.TextToSpeechService
import com.nomi.app.core.speech.ttsTag
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudyViewModel(
    private val loadStudySession: LoadStudySessionUseCase,
    statisticsRepository: StatisticsRepository,
    private val settings: SettingsRepository,
    private val recordReview: RecordReviewUseCase,
    private val changeDeckLearningMode: ChangeDeckLearningModeUseCase,
    private val tts: TextToSpeechService,
    private val reviewPrompt: ReviewPromptManager,
    private val analytics: AnalyticsService,
    private val dispatchers: DispatcherProvider,
    private val deckId: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudyUiState())
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    // The run's rules and live per-word step flags; replaced once, when the session loads.
    private var session = StudySessionController()

    // A Channel (not a StateFlow) so each archival is delivered exactly once and never
    // replayed on re-collect.
    private val _effects = Channel<StudyEffect>(Channel.BUFFERED)
    val effects: Flow<StudyEffect> = _effects.receiveAsFlow()

    // Analytics tallies for the whole run, spanning the "keep going" restarts that reset
    // session.cardsStudied. Kept here rather than in UiState: they drive no UI, and folding
    // them in would recompose the screen on every rating for nothing.
    private val startedAtMillis = currentTimeMillis()
    private var ratingsThisRun = 0
    private var correctThisRun = 0
    private var buttonRatingsThisRun = 0

    /** Guards against re-reporting the same end-of-queue state when the UI state is recomputed. */
    private var reportedCompletion: StudyCompletion? = null

    /** Set once the run has reported an end state, so leaving afterwards isn't an abandonment. */
    private var runFinished = false

    // Bumped by [refreshTopBar] to restart the statistics collection below. The stats
    // flow only re-emits on DB changes and computes "today"/streak at emission time, so
    // after the app sat in background (say, past midnight) it would stay stale until the
    // next review; re-subscribing recomputes everything against the current clock.
    private val statsRefresh = MutableStateFlow(0)

    fun onAction(action: StudyAction) {
        when (action) {
            is StudyAction.Rated -> applyRating(action.rating)
            StudyAction.RatingButtonPressed -> buttonRatingsThisRun++
            is StudyAction.SpeakRequested -> speakWord(action.card)
            is StudyAction.LearningModeSelected -> setLearningMode(action.mode)
            StudyAction.ContinueWithRemaining -> restartWithRemaining()
            StudyAction.TypingStageRequested -> startTypingStage()
            StudyAction.Resumed -> refreshTopBar()
            StudyAction.HighPointReached -> maybeAskForReview()
        }
    }

    init {
        // Reflect the live study streak in the top bar; it updates as reviews are recorded.
        // The today baseline is latched from the first emission of each subscription: the
        // DB's reviews-today minus what this session already recorded, so adding the live
        // session count on top never double-counts.
        viewModelScope.launch {
            statsRefresh.collectLatest {
                var baselineCaptured = false
                statisticsRepository.observeOverallStatistics(activityDays = STREAK_HISTORY_DAYS)
                    .collect { overall ->
                        _uiState.update {
                            it.copy(
                                streakDays = overall.streakDays,
                                studiedTodayBaseline =
                                    if (baselineCaptured) it.studiedTodayBaseline
                                    else (overall.reviewsToday - it.session.cardsStudied)
                                        .coerceAtLeast(0)
                            )
                        }
                        baselineCaptured = true
                    }
            }
        }

        // The queue is loaded once per session on purpose: rating a card mutates the
        // database, and an observing query would reshuffle the deck mid-study.
        // Runs on Default: beyond the (already off-main) DB reads, building the queue
        // shuffles per-direction blocks — CPU work that would otherwise land on Main
        // and stutter the transition into the study screen.
        viewModelScope.launch(dispatchers.default) {
            val data = loadStudySession(deckId)
            session = data.controller
            val mode = data.mode

            // Pre-resolve the voice for every language this session will actually speak,
            // so the first speaker tap plays instantly instead of paying the engine's
            // per-language warm-up (voice-registry fault on iOS, setLanguage binder call
            // on Android).
            data.spokenLanguages.forEach { tts.warmUp(it.ttsTag()) }

            val (stage, queue) = session.start(mode)
            _uiState.update {
                it.copy(
                    deckName = data.deckName ?: if (deckId == null) "All cards" else "Study",
                    session = StudySession(queue),
                    deckLanguages = data.deckLanguages,
                    deckNamesById = data.deckNames,
                    isAllCardsMode = deckId == null,
                    learningMode = mode,
                    stage = stage,
                    totalWords = session.wordCount,
                    progress = session.progress(mode),
                    completion = if (queue.isEmpty()) StudyCompletion.AllDone else null,
                    isLoaded = true
                )
            }

            analytics.logStudySessionStarted(
                isAllDecks = deckId == null,
                mode = mode,
                cardsDue = queue.size
            )
            // A session that had nothing left to study still reaches an end state, and the
            // completion path below only runs on later state changes.
            if (queue.isEmpty()) reportCompletion(StudyCompletion.AllDone, stage, mode)
        }

        // update dailyTarget
        _uiState.update { it.copy(dailyTarget = settings.dailyTarget) }
    }

    /**
     * Re-syncs the top bar after the app returns to the foreground: re-reads the daily
     * target and restarts the statistics subscription so streak and today's count are
     * recomputed against the current clock (they'd otherwise stay frozen at whatever
     * was true when the app was hidden — wrong once midnight has passed).
     */
    private fun refreshTopBar() {
        _uiState.update { it.copy(dailyTarget = settings.dailyTarget) }
        statsRefresh.update { it + 1 }
    }

    /**
     * Signals that the learner just hit a high point — the daily goal, or a session with
     * nothing left to study. [ReviewPromptManager] decides from there whether this one is
     * worth spending a store review ask on; most are not, and it stays silent.
     *
     * Safe to call more than once for the same moment, and deliberately fire-and-forget:
     * the store owns whatever happens next and reports nothing back.
     */
    private fun maybeAskForReview() {
        viewModelScope.launch {
            reviewPrompt.onSuccess(streakDays = _uiState.value.streakDays)
        }
    }

    /**
     * Another pass over what's left of the current stage: rebuilds the queue from the
     * live step flags, putting words rated Again ahead of ones rated Good. Reviews
     * already recorded in this run are folded into the today-baseline so the top-bar
     * total stays continuous instead of jumping back.
     */
    private fun restartWithRemaining() {
        analytics.logEvent(AnalyticsEvents.STUDY_CONTINUED_REMAINING)
        // Another pass is a fresh end state to report, and leaving mid-pass is an abandonment
        // again rather than a clean finish.
        reportedCompletion = null
        runFinished = false
        val queue = session.nextPass(_uiState.value.stage)
        _uiState.update { state ->
            state.copy(
                studiedTodayBaseline = state.studiedTodayBaseline + state.session.cardsStudied,
                session = StudySession(queue),
                completion = null
            )
        }
    }

    /**
     * Enters the typing stage (Hard mode only) — either after the cards stage is done
     * or as an explicit skip. Card-direction steps simply stay unpassed when skipping;
     * the progress percent keeps reflecting that.
     */
    private fun startTypingStage() {
        if (!_uiState.value.learningMode.requiresTyping) return
        val queue = session.enterStage(StudyStage.Typing)
        reportedCompletion = null
        runFinished = false
        _uiState.update { state ->
            state.copy(
                studiedTodayBaseline = state.studiedTodayBaseline + state.session.cardsStudied,
                session = StudySession(queue),
                stage = StudyStage.Typing,
                completion = if (queue.isEmpty()) StudyCompletion.AllDone else null
            )
        }
    }

    /**
     * Switches the learning path mid-session.
     *
     * In a single-deck run the mode lives on the deck, so this both persists it and
     * re-derives that deck's cards' Learned status under the new step count (Hard
     * additionally requires the typing step) — the on-screen percent, the stage chips and
     * the completion state all move with it, immediately.
     *
     * The mixed "All cards" session spans decks that each carry their own mode, so there is
     * nothing single to write: the switch is **session-scoped**. It reshapes this run's
     * stages and percent only — no deck and no app-wide default is touched, and each card's
     * Learned status is still graded by its own deck's mode when the review is recorded.
     */
    private fun setLearningMode(mode: LearningMode) {
        if (_uiState.value.learningMode == mode) return
        // Scope matters for reading this: the mixed run's switch evaporates with the session,
        // while a single-deck switch is a lasting decision about that deck.
        analytics.logLearningModeChanged(
            from = _uiState.value.learningMode,
            to = mode,
            scope = if (deckId == null) "study_session" else "study_deck"
        )
        if (deckId != null) session.setDeckMode(deckId, mode)
        // Typing exists only in Hard: dropping to Simple while in it hands the learner back
        // to the cards stage with whatever is still unpassed there. Reviews already recorded
        // fold into the today-baseline so the top-bar total stays continuous.
        val leavingTyping =
            _uiState.value.stage == StudyStage.Typing && !mode.requiresTyping
        // Only that queue swap invalidates the current pass's "rated Again" set; staying in
        // the same stage keeps it, so a later "keep learning" still front-loads those words.
        val cardsQueue = if (leavingTyping) session.enterStage(StudyStage.Cards) else null
        _uiState.update { state ->
            val stage = if (leavingTyping) StudyStage.Cards else state.stage
            val queue = cardsQueue?.let(::StudySession) ?: state.session
            state.copy(
                learningMode = mode,
                stage = stage,
                session = queue,
                studiedTodayBaseline =
                    if (leavingTyping) state.studiedTodayBaseline + state.session.cardsStudied
                    else state.studiedTodayBaseline,
                progress = session.progress(mode),
                // Gaining or losing the typing stage changes what "done" means, so the
                // end-of-queue offer is re-derived whenever the queue is already exhausted.
                completion =
                    if (queue.currentItem == null && state.isLoaded) {
                        session.completion(stage, mode)
                    } else {
                        null
                    }
            )
        }
        // Nothing to persist for the mixed session — the switch lives and dies with the run.
        if (deckId == null) return
        viewModelScope.launch {
            changeDeckLearningMode(deckId, mode)
        }
    }

    /**
     * Speaks [card]'s word in its deck's learning language. Only ever the word: the
     * translation is in the learner's native language, so pronouncing it teaches nothing.
     * A card whose deck went missing mid-session is a silent no-op.
     */
    private fun speakWord(card: Card) {
        val language = _uiState.value.deckLanguages[card.deckId] ?: return
        analytics.logTtsPlayed(screen = "study")
        tts.speak(card.word, language.ttsTag())
    }

    override fun onCleared() {
        // A run left with cards still queued is the drop-off signal: where in the flow, and how
        // far in, people give up. Reported here so it covers every way out of the screen — back,
        // tab switch, or the system killing the activity.
        val state = _uiState.value
        if (state.isLoaded && !runFinished) {
            analytics.logStudySessionAbandoned(
                stage = state.stage,
                cardsReviewed = ratingsThisRun,
                progressPercent = state.progress.stepsPercent
            )
        }
        // Leaving the screen must silence the current word — including one still queued
        // behind a slow engine init on Android.
        tts.stop()
        super.onCleared()
    }

    private fun applyRating(rating: CardRating) {
        val state = _uiState.value
        val item = state.session.currentItem ?: return
        session.onRated(item, rating)
        ratingsThisRun++
        if (rating != CardRating.Again) correctThisRun++
        _uiState.update { it.copy(session = it.session.rate(rating)) }
        // The use case persists the answer and runs everything that follows from it: the
        // daily-goal check, reminder and widget refresh, and auto-archiving a finished deck.
        viewModelScope.launch {
            val outcome = recordReview(
                card = item.card,
                rating = rating,
                front = item.front,
                stage = state.stage,
                // The card's own deck mode decides when it counts as Learned, so a mixed
                // Home session grades each card exactly as its deck would on its own.
                mode = session.modeOf(item.card, state.learningMode),
                streakDays = _uiState.value.streakDays
            )
            session.onReviewRecorded(item.card.id, outcome.state)
            outcome.archivedDeck?.let { _effects.send(StudyEffect.DeckArchived(it.name)) }
            refreshProgressAndCompletion()
        }
    }

    /**
     * Recomputes the stage percent from the live flags and, once the queue is exhausted,
     * derives what the end dialog should offer. Runs after each review is committed.
     */
    private fun refreshProgressAndCompletion() {
        _uiState.update { state ->
            state.copy(
                progress = session.progress(state.learningMode),
                completion =
                    if (state.session.currentItem == null && state.isLoaded) {
                        session.completion(state.stage, state.learningMode)
                    } else {
                        null
                    }
            )
        }
        val state = _uiState.value
        state.completion?.let { reportCompletion(it, state.stage, state.learningMode) }
    }

    /**
     * Reports reaching the end of a queue, exactly once per end state.
     *
     * `study_session_completed` fires for each of the three branches, not only [StudyCompletion.AllDone]
     * — a learner who exhausts a pass and stops has finished something worth counting, and the
     * `completion_type` parameter is what separates "got through everything" from "ran out of this
     * pass". Filter on `all_done` for true completions.
     */
    private fun reportCompletion(completion: StudyCompletion, stage: StudyStage, mode: LearningMode) {
        if (reportedCompletion == completion) return
        reportedCompletion = completion
        runFinished = true

        // Clearing a stage is its own milestone: it is the step where Hard mode either proves
        // its worth or loses people before typing ever starts.
        when (completion) {
            is StudyCompletion.CardsStageDone -> analytics.logStudyStageCompleted(StudyStage.Cards, mode)
            is StudyCompletion.AllDone -> analytics.logStudyStageCompleted(stage, mode)
            is StudyCompletion.Remaining -> Unit
        }

        analytics.logStudySessionCompleted(
            mode = mode,
            cardsReviewed = ratingsThisRun,
            correctCount = correctThisRun,
            durationSec = (currentTimeMillis() - startedAtMillis) / 1000,
            completionType = when (completion) {
                is StudyCompletion.Remaining -> "remaining"
                is StudyCompletion.CardsStageDone -> "cards_stage_done"
                is StudyCompletion.AllDone -> "all_done"
            },
            primaryInput = if (buttonRatingsThisRun * 2 > ratingsThisRun) "buttons" else "swipe"
        )
    }

    private companion object {
        /** Streak is derived from the review-log window, so give it a year of history. */
        const val STREAK_HISTORY_DAYS = 365
    }
}
