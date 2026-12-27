package com.nomi.app.core.domain.study

/**
 * Pure helpers for rendering a card's example sentence during study.
 *
 * The example sentence contains the target word, so how it renders depends on which
 * side of the card is hidden: with the word visible the occurrence is highlighted,
 * with the word hidden it is cloze-masked so the sentence works as a recall cue
 * without giving the answer away.
 */

/** Placeholder substituted for the target word in a cloze-masked example. */
const val EXAMPLE_CLOZE_MASK = "_____"

/**
 * The range of the first occurrence of [word] inside [sentence], matched
 * case-insensitively, or null when the sentence doesn't contain the word verbatim
 * (e.g. it appears inflected).
 */
fun findWordRange(sentence: String, word: String): IntRange? {
    val target = word.trim()
    if (target.isEmpty()) return null
    val index = sentence.indexOf(target, ignoreCase = true)
    return if (index >= 0) index until index + target.length else null
}

/**
 * [sentence] with the first occurrence of [word] replaced by [EXAMPLE_CLOZE_MASK],
 * or null when the word can't be located — callers should then hide the sentence
 * entirely rather than show one that spells out the hidden word.
 */
fun maskWordInExample(sentence: String, word: String): String? =
    findWordRange(sentence, word)?.let { range ->
        sentence.replaceRange(range, EXAMPLE_CLOZE_MASK)
    }
