package com.nomi.app.core.model

/**
 * How much work it takes to learn a word. Progress is measured in per-word steps, and
 * every mode ends with the same final step: an Easy on a second, later calendar day
 * (StageQueueBuilder.REQUIRED_EASY_DAYS), which a single sitting cannot buy.
 * - [Simple]: pass the flashcard in both directions, then confirm on a later day (3 steps).
 * - [Hard]: Simple plus a typing stage (4 steps per word).
 */
enum class LearningMode {
    Simple,
    Hard;

    val stepsPerWord: Int
        get() = when (this) {
            Simple -> 3
            Hard -> 4
        }

    val requiresTyping: Boolean get() = this == Hard
}
