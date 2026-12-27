package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.QuizEngine
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.ResolvedCardFront
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuizEngineTest {

    private fun card(id: String, word: String, translation: String) =
        Card(id = id, deckId = "deck", word = word, translation = translation)

    private val pool = listOf(
        card("1", "house", "дім, будинок"),
        card("2", "cat", "кіт"),
        card("3", "dog", "пес"),
        card("4", "tree", "дерево"),
        card("5", "sun", "сонце"),
        card("6", "moon", "місяць")
    )

    // ==================== Choices ====================

    @Test
    fun choicesContainTheCorrectAnswerAndAreDistinct() {
        val target = pool[1]
        val choices = QuizEngine.buildChoices(target, pool, ResolvedCardFront.Word, Random(1))

        assertEquals(QuizEngine.CHOICE_COUNT, choices.size)
        assertTrue(choices.contains("кіт"))
        assertEquals(choices.size, choices.map(QuizEngine::normalize).distinct().size)
    }

    @Test
    fun choicesFollowTheCardDirection() {
        val target = pool[1]
        val choices = QuizEngine.buildChoices(target, pool, ResolvedCardFront.Translation, Random(1))

        // Translation on the front means the learner picks the foreign word.
        assertTrue(choices.contains("cat"))
        assertTrue(choices.none { it == "кіт" })
    }

    @Test
    fun smallPoolStillProducesAQuestion() {
        val tiny = pool.take(2)
        val choices = QuizEngine.buildChoices(tiny[0], tiny, ResolvedCardFront.Word, Random(1))

        assertEquals(2, choices.size)
        assertTrue(choices.contains("дім, будинок"))
    }

    @Test
    fun duplicateAnswersInPoolAreNotOfferedTwice() {
        val withDuplicates = pool + card("7", "home", "кіт") + card("8", "kitty", "КІТ ")
        val target = pool[1]
        val choices = QuizEngine.buildChoices(target, withDuplicates, ResolvedCardFront.Word, Random(2))

        assertEquals(1, choices.count { QuizEngine.normalize(it) == "кіт" })
    }

    // ==================== Typed answers ====================

    @Test
    fun typedAnswerIgnoresCaseAndWhitespace() {
        val target = pool[1]

        assertTrue(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Translation, "  Cat "))
        assertTrue(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Word, "КіТ"))
        assertFalse(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Word, "пес"))
    }

    @Test
    fun anyListedVariantCounts() {
        val target = pool[0] // "дім, будинок"

        assertTrue(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Word, "дім"))
        assertTrue(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Word, "будинок"))
        assertFalse(QuizEngine.isTypedCorrect(target, ResolvedCardFront.Word, "хата"))
    }

    @Test
    fun blankAnswerIsNeverCorrect() {
        assertFalse(QuizEngine.isTypedCorrect(pool[1], ResolvedCardFront.Word, "   "))
    }

    @Test
    fun innerWhitespaceIsCollapsed() {
        val phrase = card("9", "give up", "здаватися")

        assertTrue(QuizEngine.isTypedCorrect(phrase, ResolvedCardFront.Translation, "give   up"))
    }
}
