package com.nomi.app.core.domain.study

import com.nomi.app.core.model.Card
import com.nomi.app.core.model.ResolvedCardFront
import kotlin.random.Random

/**
 * Pure logic for the active-recall study modes (multiple-choice quiz and typing).
 * Same convention as the rest of the study domain: no clock, no I/O, deterministic
 * given a [Random], so everything is unit-testable and identical on both platforms.
 *
 * The direction of a question follows the card's resolved front: a card fronted
 * with the word asks for its translation, and vice versa.
 */
object QuizEngine {

    /** Choices per quiz question, including the correct one (fewer if the pool is small). */
    const val CHOICE_COUNT = 4

    /** The text the learner is shown and asked about. */
    fun promptText(card: Card, front: ResolvedCardFront): String =
        if (front == ResolvedCardFront.Word) card.word else card.translation

    /** The text the learner must recall. */
    fun answerText(card: Card, front: ResolvedCardFront): String =
        if (front == ResolvedCardFront.Word) card.translation else card.word

    /**
     * Builds the choice list for [card]: the correct answer plus up to
     * [CHOICE_COUNT] − 1 distractors drawn from [pool]'s same-direction answers.
     * Distractors that normalize to the correct answer (or to each other) are
     * dropped, so every visible choice is genuinely distinct.
     */
    fun buildChoices(
        card: Card,
        pool: List<Card>,
        front: ResolvedCardFront,
        random: Random
    ): List<String> {
        val correct = answerText(card, front).trim()
        val distractors = pool.asSequence()
            .filter { it.id != card.id }
            .map { answerText(it, front).trim() }
            .filter { it.isNotEmpty() && normalize(it) != normalize(correct) }
            .distinctBy { normalize(it) }
            .toList()
            .shuffled(random)
            .take(CHOICE_COUNT - 1)
        return (distractors + correct).shuffled(random)
    }

    fun isChoiceCorrect(card: Card, front: ResolvedCardFront, choice: String): Boolean =
        normalize(choice) == normalize(answerText(card, front))

    /**
     * Checks a typed answer. Card answers often list variants ("house, home"),
     * so typing any single variant counts as correct.
     */
    fun isTypedCorrect(card: Card, front: ResolvedCardFront, typed: String): Boolean {
        val normalizedTyped = normalize(typed)
        if (normalizedTyped.isEmpty()) return false
        return answerVariants(answerText(card, front)).any { it == normalizedTyped }
    }

    /** The accepted spellings of [answer]: each listed variant, normalized. */
    fun answerVariants(answer: String): List<String> =
        answer.split(',', ';', '/')
            .map(::normalize)
            .filter { it.isNotEmpty() }

    /** Case-, edge- and inner-whitespace-insensitive comparison form. */
    fun normalize(text: String): String =
        text.trim().lowercase().split(Regex("\\s+")).joinToString(" ")
}
