package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.StageQueueBuilder
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StageQueueBuilderTest {

    private fun card(id: String, deckId: String = "deck") =
        Card(id = id, deckId = deckId, word = id, translation = "t-$id")

    private val today = 19_670L

    private fun state(
        id: String,
        easyWord: Boolean = false,
        easyTranslation: Boolean = false,
        typing: Boolean = false,
        easyDays: Int = if (easyWord && easyTranslation) 2 else if (easyWord || easyTranslation) 1 else 0,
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

    // ==================== Cards queue ====================

    @Test
    fun cardsQueueContainsBothDirectionsForNewWords() {
        val cards = listOf(card("a"), card("b"))

        val queue = StageQueueBuilder.buildCardsQueue(cards, emptyMap(), today)

        assertEquals(4, queue.size)
        assertEquals(setOf("a", "b"), queue.map { it.card.id }.toSet())
        assertEquals(2, queue.count { it.front == ResolvedCardFront.Word })
        assertEquals(2, queue.count { it.front == ResolvedCardFront.Translation })
    }

    @Test
    fun cardsQueueShowsAllWordFrontsBeforeTranslationFronts() {
        val cards = (1..5).map { card("c$it") }

        val queue = StageQueueBuilder.buildCardsQueue(cards, emptyMap(), today)

        val lastWordFront = queue.indexOfLast { it.front == ResolvedCardFront.Word }
        val firstTranslationFront = queue.indexOfFirst { it.front == ResolvedCardFront.Translation }
        assertTrue(lastWordFront < firstTranslationFront)
    }

    @Test
    fun cardsQueueSkipsPassedDirections() {
        val cards = listOf(card("a"), card("b"))
        val states = mapOf(
            "a" to state("a", easyWord = true),
            "b" to state("b", easyWord = true, easyTranslation = true)
        )

        val queue = StageQueueBuilder.buildCardsQueue(cards, states, today)

        // "a" only needs the translation-front pass; "b" is done with cards entirely.
        assertEquals(1, queue.size)
        assertEquals("a", queue.single().card.id)
        assertEquals(ResolvedCardFront.Translation, queue.single().front)
    }

    @Test
    fun struggledItemsComeFirstWithinTheirBlock() {
        val cards = (1..6).map { card("c$it") }
        val struggledKey = "c5:Word"

        val queue = StageQueueBuilder.buildCardsQueue(cards, emptyMap(), today, struggled = setOf(struggledKey))

        assertEquals(struggledKey, queue.first().key)
    }

    @Test
    fun priorityDeckCardsLeadEachDirectionBlock() {
        val cards = (1..4).map { card("s$it", deckId = "simple") } +
            (1..4).map { card("h$it", deckId = "hard") }

        val queue = StageQueueBuilder.buildCardsQueue(
            cards, emptyMap(), today, priorityDeckIds = setOf("hard")
        )

        // Within the word-front block, then again within the translation-front block,
        // every Hard-deck card precedes every Simple-deck one.
        ResolvedCardFront.entries.forEach { front ->
            val block = queue.filter { it.front == front }
            val lastHard = block.indexOfLast { it.card.deckId == "hard" }
            val firstSimple = block.indexOfFirst { it.card.deckId == "simple" }
            assertTrue(lastHard < firstSimple, "block for $front is not hard-first: $block")
        }
    }

    @Test
    fun struggledItemsOutrankPriorityDecks() {
        val cards = (1..4).map { card("h$it", deckId = "hard") } +
            listOf(card("s1", deckId = "simple"))
        val struggledKey = "s1:Word"

        val queue = StageQueueBuilder.buildCardsQueue(
            cards, emptyMap(), today, setOf(struggledKey), setOf("hard")
        )

        assertEquals(struggledKey, queue.first().key)
    }

    // ==================== Typing queue ====================

    @Test
    fun typingQueueDrillsUntypedWordsTranslationFirst() {
        val cards = listOf(card("a"), card("b"))
        val states = mapOf("a" to state("a", typing = true))

        val queue = StageQueueBuilder.buildTypingQueue(cards, states)

        assertEquals(1, queue.size)
        assertEquals("b", queue.single().card.id)
        assertEquals(ResolvedCardFront.Translation, queue.single().front)
    }

    // ==================== New-day confirmation ====================

    @Test
    fun crammedWordIsNotQueuedAgainOnTheSameDay() {
        val cards = listOf(card("a"))
        val states = mapOf("a" to state("a", easyWord = true, easyTranslation = true, easyDays = 1))

        val queue = StageQueueBuilder.buildCardsQueue(cards, states, today)

        // Both directions passed today: nothing left to do until tomorrow.
        assertTrue(queue.isEmpty())
    }

    @Test
    fun crammedWordYieldsExactlyOneConfirmationItemOnALaterDay() {
        val cards = listOf(card("a"))
        val states = mapOf(
            "a" to state(
                "a", easyWord = true, easyTranslation = true, easyDays = 1, lastEasyDay = today - 1
            )
        )

        val queue = StageQueueBuilder.buildCardsQueue(cards, states, today)

        assertEquals(1, queue.size)
        assertEquals("a", queue.single().card.id)
        assertEquals(ResolvedCardFront.Word, queue.single().front)
    }

    @Test
    fun confirmationsLeadTheQueue() {
        val cards = listOf(card("fresh"), card("awaiting"))
        val states = mapOf(
            "awaiting" to state(
                "awaiting", easyWord = true, easyTranslation = true, easyDays = 1, lastEasyDay = today - 1
            )
        )

        val queue = StageQueueBuilder.buildCardsQueue(cards, states, today)

        assertEquals("awaiting", queue.first().card.id)
    }

    @Test
    fun confirmedWordIsNeverQueued() {
        val cards = listOf(card("a"))
        val states = mapOf(
            "a" to state(
                "a", easyWord = true, easyTranslation = true, easyDays = 2, lastEasyDay = today - 5
            )
        )

        assertTrue(StageQueueBuilder.buildCardsQueue(cards, states, today).isEmpty())
        assertFalse(StageQueueBuilder.needsNewDayConfirmation(states["a"], today))
    }

    @Test
    fun aHalfPassedWordNeedsNoConfirmation() {
        // Only one direction done: the missing direction is what brings it back, and it can
        // still be finished today.
        val state = state("a", easyWord = true, easyDays = 1)

        assertFalse(StageQueueBuilder.needsNewDayConfirmation(state, today + 1))
    }

    // ==================== Learned rule ====================

    @Test
    fun simpleModeLearnsAfterBothDirectionsOnTwoDays() {
        assertTrue(
            StageQueueBuilder.isWordLearned(
                LearningMode.Simple,
                easyWordFront = true,
                easyTranslationFront = true,
                typingPassed = false,
                easyDayCount = 2
            )
        )
        assertFalse(
            StageQueueBuilder.isWordLearned(
                LearningMode.Simple,
                easyWordFront = true,
                easyTranslationFront = false,
                typingPassed = true,
                easyDayCount = 2
            )
        )
    }

    @Test
    fun oneEasyDayIsNeverEnough() {
        LearningMode.entries.forEach { mode ->
            assertFalse(
                StageQueueBuilder.isWordLearned(
                    mode,
                    easyWordFront = true,
                    easyTranslationFront = true,
                    typingPassed = true,
                    easyDayCount = 1
                ),
                "$mode should not learn a word crammed into a single day"
            )
        }
    }

    @Test
    fun hardModeAlsoRequiresTyping() {
        assertFalse(
            StageQueueBuilder.isWordLearned(
                LearningMode.Hard,
                easyWordFront = true,
                easyTranslationFront = true,
                typingPassed = false,
                easyDayCount = 2
            )
        )
        assertTrue(
            StageQueueBuilder.isWordLearned(
                LearningMode.Hard,
                easyWordFront = true,
                easyTranslationFront = true,
                typingPassed = true,
                easyDayCount = 2
            )
        )
    }

    // ==================== Step-based progress ====================

    @Test
    fun hardModeProgressCountsDirectionOneAsAQuarter() {
        // Every word passed direction 1 only → one of Hard mode's four steps.
        val cards = (1..3).map { card("c$it") }
        val states = cards.associate { it.id to state(it.id, easyWord = true) }

        val doneSteps = cards.sumOf { StageQueueBuilder.completedSteps(states[it.id], LearningMode.Hard) }
        val percent = doneSteps * 100 / (cards.size * LearningMode.Hard.stepsPerWord)

        assertEquals(25, percent)
    }

    @Test
    fun crammedWordIsOneStepShortOfDone() {
        // Both directions and typing passed, all in one day: three of four steps.
        val crammed = state("a", easyWord = true, easyTranslation = true, typing = true, easyDays = 1)

        assertEquals(3, StageQueueBuilder.completedSteps(crammed, LearningMode.Hard))
        assertEquals(2, StageQueueBuilder.completedSteps(crammed, LearningMode.Simple))
    }

    @Test
    fun confirmationOnASecondDayCompletesTheSteps() {
        val confirmed = state("a", easyWord = true, easyTranslation = true, typing = true, easyDays = 2)

        assertEquals(LearningMode.Hard.stepsPerWord, StageQueueBuilder.completedSteps(confirmed, LearningMode.Hard))
        assertEquals(
            LearningMode.Simple.stepsPerWord,
            StageQueueBuilder.completedSteps(confirmed, LearningMode.Simple)
        )
    }

    @Test
    fun simpleModeIgnoresTypingStep() {
        val typedOnly = state("a", typing = true)

        assertEquals(0, StageQueueBuilder.completedSteps(typedOnly, LearningMode.Simple))
        assertEquals(1, StageQueueBuilder.completedSteps(typedOnly, LearningMode.Hard))
    }

    @Test
    fun unstudiedWordHasNoCompletedSteps() {
        assertEquals(0, StageQueueBuilder.completedSteps(null, LearningMode.Hard))
    }
}
