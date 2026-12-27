package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.ManualCardStatus
import com.nomi.app.core.domain.study.SrsScheduler
import com.nomi.app.core.domain.study.StageQueueBuilder
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ManualCardStatusTest {

    private val now = 1_700_000_000_000L
    private val today = 19_670L

    private fun stateFor(previous: CardSrsState?, target: CardStatus) =
        ManualCardStatus.stateFor("card", "deck", previous, target, now, today)

    private fun learnedState() = CardSrsState(
        cardId = "card",
        deckId = "deck",
        status = CardStatus.Learned,
        easeFactor = 2.6,
        intervalDays = 30.0,
        repetitions = 5,
        lapses = 1,
        dueAt = now,
        lastReviewedAt = now,
        easyWordFront = true,
        easyTranslationFront = true,
        typingPassed = true,
        easyDayCount = StageQueueBuilder.REQUIRED_EASY_DAYS,
        lastEasyDay = today
    )

    private fun isLearned(state: CardSrsState, mode: LearningMode) = StageQueueBuilder.isWordLearned(
        mode = mode,
        easyWordFront = state.easyWordFront,
        easyTranslationFront = state.easyTranslationFront,
        typingPassed = state.typingPassed,
        easyDayCount = state.easyDayCount
    )

    @Test
    fun newDropsTheSrsRow() {
        assertNull(stateFor(previous = learnedState(), target = CardStatus.New))
        assertNull(stateFor(previous = null, target = CardStatus.New))
    }

    @Test
    fun learnedSatisfiesEveryModeSoAModeSwitchCannotDemoteIt() {
        val state = assertNotNull(stateFor(previous = null, target = CardStatus.Learned))

        assertEquals(CardStatus.Learned, state.status)
        assertTrue(isLearned(state, LearningMode.Simple))
        // Hard mode also requires the typing step; a hand-set word must survive the switch.
        assertTrue(isLearned(state, LearningMode.Hard))
        assertEquals(SrsScheduler.MATURE_INTERVAL_DAYS, state.intervalDays)
        assertEquals(today, state.lastEasyDay)
    }

    @Test
    fun learnedKeepsALongerIntervalAlreadyEarned() {
        val previous = learnedState()

        val state = assertNotNull(stateFor(previous = previous, target = CardStatus.Learned))

        assertEquals(previous.intervalDays, state.intervalDays)
        assertEquals(previous.easeFactor, state.easeFactor)
    }

    @Test
    fun learningDemotesALearnedWordBackIntoTheQueue() {
        val state = assertNotNull(stateFor(previous = learnedState(), target = CardStatus.Learning))

        assertEquals(CardStatus.Learning, state.status)
        assertFalse(isLearned(state, LearningMode.Simple))
        // Both directions are still passed, so the only thing left is a confirming Easy —
        // and it is available today.
        assertTrue(StageQueueBuilder.needsNewDayConfirmation(state, today))
    }

    @Test
    fun learningStartsANewWordAtOneStep() {
        val state = assertNotNull(stateFor(previous = null, target = CardStatus.Learning))

        assertEquals(CardStatus.Learning, state.status)
        assertEquals(1, StageQueueBuilder.completedSteps(state, LearningMode.Simple))
        assertFalse(isLearned(state, LearningMode.Simple))
    }
}
