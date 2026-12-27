package com.nomi.app.core.domain.study

import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyStage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StudySessionControllerTest {

    private val today = 19_670L

    private fun card(id: String, deckId: String = "deck") =
        Card(id = id, deckId = deckId, word = id, translation = "t-$id")

    private fun state(
        id: String,
        easyWord: Boolean = false,
        easyTranslation: Boolean = false,
        typing: Boolean = false,
        easyDays: Int = if (easyWord && easyTranslation) 2 else 0,
        lastEasyDay: Long = today
    ) = CardSrsState(
        cardId = id,
        deckId = "deck",
        status = CardStatus.Learning,
        easeFactor = 2.5,
        intervalDays = 1.0,
        repetitions = 1,
        lapses = 0,
        dueAt = 0L,
        lastReviewedAt = 0L,
        easyWordFront = easyWord,
        easyTranslationFront = easyTranslation,
        typingPassed = typing,
        easyDayCount = easyDays,
        lastEasyDay = lastEasyDay
    )

    private fun controller(
        cards: List<Card>,
        states: List<CardSrsState> = emptyList(),
        deckModes: Map<String, LearningMode> = emptyMap()
    ) = StudySessionController(
        cards = cards,
        states = states.associateBy { it.cardId },
        deckModes = deckModes,
        todayEpochDay = { today }
    )

    @Test
    fun newWordsStartInCardsStageWithBothDirections() {
        val (stage, queue) = controller(listOf(card("a"), card("b"))).start(LearningMode.Simple)

        assertEquals(StudyStage.Cards, stage)
        assertEquals(4, queue.size)
    }

    @Test
    fun hardRunWithCardsAlreadyPassedStartsInTyping() {
        val session = controller(
            cards = listOf(card("a")),
            states = listOf(state("a", easyWord = true, easyTranslation = true))
        )

        val (stage, queue) = session.start(LearningMode.Hard)

        assertEquals(StudyStage.Typing, stage)
        assertEquals(1, queue.size)
    }

    @Test
    fun simpleRunWithEverythingPassedStartsWithEmptyCardsQueue() {
        val session = controller(
            cards = listOf(card("a")),
            states = listOf(state("a", easyWord = true, easyTranslation = true))
        )

        val (stage, queue) = session.start(LearningMode.Simple)

        assertEquals(StudyStage.Cards, stage)
        assertTrue(queue.isEmpty())
        assertEquals(StudyCompletion.AllDone, session.completion(stage, LearningMode.Simple))
    }

    @Test
    fun nextPassPutsWordsRatedAgainFirstAndThenForgetsThem() {
        val session = controller(listOf(card("a"), card("b"), card("c")))
        val struggled = session.start(LearningMode.Simple).second.first { it.card.id == "c" }
        session.onRated(struggled, CardRating.Again)

        assertEquals(struggled.key, session.nextPass(StudyStage.Cards).first { it.front == struggled.front }.key)

        // The set is per pass: a third pass must not keep front-loading the same word.
        val laterPasses = List(20) { session.nextPass(StudyStage.Cards).first { it.front == struggled.front }.key }
        assertTrue(laterPasses.any { it != struggled.key })
    }

    @Test
    fun recordedReviewMovesProgress() {
        val session = controller(listOf(card("a"), card("b")))
        assertEquals(0, session.progress(LearningMode.Simple).stepsPercent)

        session.onReviewRecorded("a", state("a", easyWord = true, easyTranslation = true))

        val progress = session.progress(LearningMode.Simple)
        assertEquals(50, progress.stepsPercent)
        assertEquals(1, progress.cardsStageDone)
        assertFalse(progress.cardsStageComplete)
    }

    @Test
    fun wordPassedInOneDayIsReportedAsAwaitingNewDay() {
        val session = controller(
            cards = listOf(card("a")),
            states = listOf(state("a", easyWord = true, easyTranslation = true, easyDays = 1))
        )

        assertEquals(1, session.progress(LearningMode.Simple).awaitingNewDayWords)
    }

    @Test
    fun awaitingNewDayRespectsEachDecksOwnMode() {
        // Same flags, but the Hard deck's word still owes its typing step, so it is not
        // "only waiting for another day".
        val session = controller(
            cards = listOf(card("a", deckId = "simple"), card("b", deckId = "hard")),
            states = listOf(
                state("a", easyWord = true, easyTranslation = true, easyDays = 1),
                state("b", easyWord = true, easyTranslation = true, easyDays = 1)
            ),
            deckModes = mapOf("simple" to LearningMode.Simple, "hard" to LearningMode.Hard)
        )

        assertEquals(1, session.progress(LearningMode.Hard).awaitingNewDayWords)
    }

    @Test
    fun cardsStageWithUnpassedDirectionsOffersAnotherPass() {
        val session = controller(
            cards = listOf(card("a"), card("b")),
            states = listOf(state("a", easyWord = true, easyTranslation = true))
        )

        // "b" has two unpassed directions but is one word.
        assertEquals(
            StudyCompletion.Remaining(wordCount = 1),
            session.completion(StudyStage.Cards, LearningMode.Simple)
        )
    }

    @Test
    fun finishedCardsStageInHardModePointsAtTyping() {
        val session = controller(
            cards = listOf(card("a")),
            states = listOf(state("a", easyWord = true, easyTranslation = true))
        )

        assertEquals(StudyCompletion.CardsStageDone, session.completion(StudyStage.Cards, LearningMode.Hard))
        assertEquals(StudyCompletion.AllDone, session.completion(StudyStage.Cards, LearningMode.Simple))
    }

    @Test
    fun typingStageIsDoneOnceEveryWordIsTyped() {
        val session = controller(
            cards = listOf(card("a"), card("b")),
            states = listOf(
                state("a", easyWord = true, easyTranslation = true, typing = true),
                state("b", easyWord = true, easyTranslation = true)
            )
        )
        assertEquals(StudyCompletion.Remaining(1), session.completion(StudyStage.Typing, LearningMode.Hard))

        session.onReviewRecorded("b", state("b", easyWord = true, easyTranslation = true, typing = true))

        assertEquals(StudyCompletion.AllDone, session.completion(StudyStage.Typing, LearningMode.Hard))
    }

    @Test
    fun cardIsGradedByItsDecksModeAndFollowsAModeSwitch() {
        val session = controller(listOf(card("a", deckId = "d1")), deckModes = mapOf("d1" to LearningMode.Simple))
        val word = card("a", deckId = "d1")

        assertEquals(LearningMode.Simple, session.modeOf(word, sessionMode = LearningMode.Hard))

        session.setDeckMode("d1", LearningMode.Hard)

        assertEquals(LearningMode.Hard, session.modeOf(word, sessionMode = LearningMode.Simple))
        assertEquals(LearningMode.Hard, session.modeOf(card("x", deckId = "unknown"), LearningMode.Hard))
    }
}
