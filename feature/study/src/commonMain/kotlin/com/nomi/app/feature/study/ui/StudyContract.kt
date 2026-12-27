package com.nomi.app.feature.study.ui

import androidx.compose.runtime.Immutable
import com.nomi.app.core.domain.study.StudyCompletion
import com.nomi.app.core.domain.study.StudyProgress
import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyStage

@Immutable
data class StudyUiState(
    val deckName: String = "",
    val session: StudySession = StudySession(),
    val streakDays: Int = 0,
    // Reviews already completed today before this run started. The top bar shows
    // today's total progress (this + the current session), so it survives an app
    // restart mid-day instead of resetting the count to zero each time.
    val studiedTodayBaseline: Int = 0,
    val dailyTarget: Int = 0,
    // Each deck's learning language, keyed by deck id. The Home "Study" session mixes
    // cards from every deck, so the language is a property of the card's deck rather
    // than of the session — Card itself carries none.
    val deckLanguages: Map<String, Language> = emptyMap(),
    // Each deck's display name, keyed by deck id. Only used by the "All cards" session
    // to label which deck a card belongs to; empty otherwise (see [isAllCardsMode]).
    val deckNamesById: Map<String, String> = emptyMap(),
    // True for the Home "Study" session (a null deckId), which mixes cards from every
    // deck. In that mode each card shows its deck name; a single-deck run doesn't, since
    // the deck is already named in the top bar.
    val isAllCardsMode: Boolean = false,
    // The learning mode the session runs under, captured once at start so a settings
    // change mid-session can't flip the stage structure under the learner.
    val learningMode: LearningMode = LearningMode.Simple,
    // Which stage the learner is in. Cards always comes first; Typing exists only in
    // Hard mode and is entered via the stage-done dialog or the explicit skip.
    val stage: StudyStage = StudyStage.Cards,
    // Step percent, the per-stage word counts behind the "Cards 11/40" / "Typing 7/40" chips
    // and the words still waiting for another day.
    val totalWords: Int = 0,
    val progress: StudyProgress = StudyProgress(),
    // Non-null once the current stage's queue is exhausted; drives the end dialog.
    val completion: StudyCompletion? = null,
    val isLoaded: Boolean = false
)

sealed interface StudyAction {
    data class Rated(val rating: CardRating) : StudyAction

    /**
     * The next rating comes from the Good/Easy/Again buttons rather than a swipe. The swipe
     * stack replays button presses as swipes, so the intent can only be told apart here.
     */
    data object RatingButtonPressed : StudyAction
    data class SpeakRequested(val card: Card) : StudyAction
    data class LearningModeSelected(val mode: LearningMode) : StudyAction

    /** Another pass over what's left of the current stage. */
    data object ContinueWithRemaining : StudyAction

    /** Enters the typing stage, after the cards stage or as an explicit skip. */
    data object TypingStageRequested : StudyAction

    /** The screen came back to the foreground; the top bar may be a day old. */
    data object Resumed : StudyAction

    /** A high point worth a store-review ask: the daily goal, or nothing left to study. */
    data object HighPointReached : StudyAction
}

sealed interface StudyEffect {
    /** A deck's last word was just learned and the deck was archived. */
    data class DeckArchived(val deckName: String) : StudyEffect
}
