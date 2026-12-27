package com.nomi.app.core.model

import kotlinx.serialization.Serializable

/**
 * The extra-practice formats offered alongside the main learning flow. Neither touches
 * SRS progress — they are optional reinforcement over the session's still-unlearned words.
 *
 * - [Quiz]: multiple-choice recall, always available.
 * - [Typing]: type the word from its translation, always available — including in Simple
 *   mode, whose learning path has no typing stage of its own.
 * - [Cards]: flashcard review, offered only once the cards stage is done, so it can't be
 *   mistaken for the flashcards still waiting in the main flow.
 */
@Serializable
enum class PracticeMode { Quiz, Cards, Typing }
