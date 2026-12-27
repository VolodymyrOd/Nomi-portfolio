package com.nomi.app.core.model

/**
 * Outcome of a card import/generation run, reported back to the learner once the write finishes.
 *
 * [skipped] counts the generated words that were dropped because the learner already has them
 * (a current card or an explicitly deleted word), so "nothing happened" is distinguishable from
 * "everything you got was already yours".
 */
data class ImportResult(
    val added: Int,
    val skipped: Int
)
