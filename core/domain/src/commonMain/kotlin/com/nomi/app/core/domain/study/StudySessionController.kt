package com.nomi.app.core.domain.study

import com.nomi.app.core.common.localEpochDay
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyItem
import com.nomi.app.core.model.StudyStage

/** What the end-of-queue dialog should offer once the current stage's queue is exhausted. */
sealed interface StudyCompletion {
    /** Some words still have unpassed steps in this stage; offer another pass. */
    data class Remaining(val wordCount: Int) : StudyCompletion

    /** Every card direction is passed and Hard mode's typing stage is still ahead. */
    data object CardsStageDone : StudyCompletion

    /** Every step of the current learning mode is passed. */
    data object AllDone : StudyCompletion
}

/** Where the session's words stand, as shown in the stage header and the completion card. */
data class StudyProgress(
    /** Share of the session's learning steps already passed (0-100). */
    val stepsPercent: Int = 0,
    /** True once every card direction is passed. */
    val cardsStageComplete: Boolean = false,
    /** Words finished with the cards stage: *both* directions passed. */
    val cardsStageDone: Int = 0,
    val typingStageDone: Int = 0,
    /**
     * Words with every step passed that are only waiting for a confirming Easy on a later
     * day. Counts words finished *today* too - that is exactly the session where the learner
     * needs to be told why they are not learned yet.
     */
    val awaitingNewDayWords: Int = 0
)

/**
 * The rules of one study run, kept apart from how it is displayed: which words are in it,
 * what each has passed so far, and - from those - the queue for each stage, the progress
 * figures and what to offer when a queue runs out.
 *
 * The word list is fixed for the run on purpose: rating a card mutates the database, and
 * re-reading it would reshuffle the deck mid-study. The per-word step flags are instead fed
 * back in through [onReviewRecorded], so nothing here ever touches the database.
 *
 * @param deckModes each deck's own learning mode. The mixed "all cards" session draws from
 *   decks that may differ, and a word counts as Learned by its own deck's rules.
 * @param priorityDeckIds decks whose words lead every queue - the Hard-mode decks of a mixed
 *   session, whose extra typing step is worth reaching while the learner is freshest.
 * @param todayEpochDay re-read on every queue build, so a session that runs past midnight
 *   starts offering that day's confirmations.
 */
class StudySessionController(
    private val cards: List<Card> = emptyList(),
    states: Map<String, CardSrsState> = emptyMap(),
    deckModes: Map<String, LearningMode> = emptyMap(),
    private val priorityDeckIds: Set<String> = emptySet(),
    private val todayEpochDay: () -> Long = { localEpochDay() }
) {
    private val statesById: MutableMap<String, CardSrsState> =
        cards.mapNotNull { card -> states[card.id]?.let { card.id to it } }.toMap().toMutableMap()

    private var deckModes: Map<String, LearningMode> = deckModes

    // Item keys rated Again at least once during the current pass. On the next pass these
    // words come first, then the ones rated Good.
    private val struggledThisPass = mutableSetOf<String>()

    val wordCount: Int get() = cards.size

    /**
     * Where a run begins. Cards always comes first; when every direction is already passed
     * it falls through to typing (Hard) - or to an empty cards queue, which means all done.
     */
    fun start(mode: LearningMode): Pair<StudyStage, List<StudyItem>> {
        val cardsQueue = cardsQueue()
        val typingQueue = if (mode.requiresTyping) typingQueue() else emptyList()
        return if (cardsQueue.isEmpty() && typingQueue.isNotEmpty()) {
            StudyStage.Typing to typingQueue
        } else {
            StudyStage.Cards to cardsQueue
        }
    }

    /** A fresh queue for [stage], e.g. when entering typing or falling back to cards. */
    fun enterStage(stage: StudyStage): List<StudyItem> {
        struggledThisPass.clear()
        return when (stage) {
            StudyStage.Cards -> cardsQueue()
            StudyStage.Typing -> typingQueue()
        }
    }

    /** Another pass over what's left of [stage], words rated Again in the last pass first. */
    fun nextPass(stage: StudyStage): List<StudyItem> {
        val queue = when (stage) {
            StudyStage.Cards -> cardsQueue(struggled = struggledThisPass)
            StudyStage.Typing -> typingQueue()
        }
        struggledThisPass.clear()
        return queue
    }

    fun onRated(item: StudyItem, rating: CardRating) {
        if (rating == CardRating.Again) struggledThisPass += item.key
    }

    /** Takes in the step flags a recorded review produced. */
    fun onReviewRecorded(cardId: String, state: CardSrsState) {
        statesById[cardId] = state
    }

    fun setDeckMode(deckId: String, mode: LearningMode) {
        deckModes = deckModes + (deckId to mode)
    }

    /** The mode [card] is graded under: its own deck's, or the session's as a fallback. */
    fun modeOf(card: Card, sessionMode: LearningMode): LearningMode =
        deckModes[card.deckId] ?: sessionMode

    fun progress(sessionMode: LearningMode): StudyProgress {
        val today = todayEpochDay()
        return StudyProgress(
            stepsPercent = stepsPercent(sessionMode),
            cardsStageComplete = StageQueueBuilder.buildCardsQueue(cards, statesById, today).isEmpty(),
            // Kept aligned with cardsStageComplete (an empty cards queue), or the chip would
            // read 40/40 while staying unchecked: a pending new-day confirmation is not done.
            cardsStageDone = cards.count {
                val state = statesById[it.id]
                state?.easyWordFront == true && state.easyTranslationFront &&
                    !StageQueueBuilder.needsNewDayConfirmation(state, today)
            },
            typingStageDone = cards.count { statesById[it.id]?.typingPassed == true },
            awaitingNewDayWords = cards.count { card ->
                val state = statesById[card.id] ?: return@count false
                state.easyWordFront && state.easyTranslationFront &&
                    (!modeOf(card, sessionMode).requiresTyping || state.typingPassed) &&
                    state.easyDayCount < StageQueueBuilder.REQUIRED_EASY_DAYS
            }
        )
    }

    /** What to offer now that [stage]'s queue is exhausted. */
    fun completion(stage: StudyStage, sessionMode: LearningMode): StudyCompletion {
        val remainingCards = StageQueueBuilder.buildCardsQueue(cards, statesById, todayEpochDay())
        val remainingTyping =
            if (sessionMode.requiresTyping) {
                StageQueueBuilder.buildTypingQueue(cards, statesById)
            } else {
                emptyList()
            }
        return when (stage) {
            StudyStage.Cards -> when {
                remainingCards.isNotEmpty() ->
                    StudyCompletion.Remaining(remainingCards.distinctBy { it.card.id }.size)

                remainingTyping.isNotEmpty() -> StudyCompletion.CardsStageDone

                else -> StudyCompletion.AllDone
            }

            StudyStage.Typing ->
                if (remainingTyping.isEmpty()) {
                    StudyCompletion.AllDone
                } else {
                    StudyCompletion.Remaining(remainingTyping.size)
                }
        }
    }

    private fun cardsQueue(struggled: Set<String> = emptySet()): List<StudyItem> =
        StageQueueBuilder.buildCardsQueue(
            cards,
            statesById,
            todayEpochDay(),
            struggled = struggled,
            priorityDeckIds = priorityDeckIds
        )

    private fun typingQueue(): List<StudyItem> =
        StageQueueBuilder.buildTypingQueue(cards, statesById, priorityDeckIds)

    private fun stepsPercent(mode: LearningMode): Int {
        if (cards.isEmpty()) return 0
        val doneSteps = cards.sumOf { StageQueueBuilder.completedSteps(statesById[it.id], mode) }
        return doneSteps * PERCENT / (cards.size * mode.stepsPerWord)
    }

    private companion object {
        const val PERCENT = 100
    }
}
