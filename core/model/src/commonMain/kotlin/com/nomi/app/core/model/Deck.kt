package com.nomi.app.core.model

import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode

/**
 * Represents a flashcard deck
 */
data class Deck(
    val id: String,
    val name: String,
    /**
     * Cards with study work available today. Excludes learned words and words that are
     * only waiting for a later day's confirming Easy, so this is never larger than what a
     * study session would actually queue up.
     */
    val cardsToReview: Int,
    val totalCards: Int,
    /** Words that count as learned; see StageQueueBuilder.isWordLearned. */
    val learnedCards: Int = 0,
    /** Share of completed learning steps (card directions + typing in Hard mode), 0–100. */
    val progressPercent: Int,
    val sourceType: DeckSource,
    val learningLanguage: Language = Language.English,
    val nativeLanguage: Language = Language.Ukrainian,
    // This deck's learning mode. Snapshotted from the app-wide default when the deck
    // is created; changing the default later never touches existing decks. Changing a
    // deck's own mode recomputes only that deck's Learned/progress figures.
    val learningMode: LearningMode = LearningMode.Simple,
    val createdAt: Long = 0L,
    val isCompleted: Boolean = false,
    val isArchived: Boolean = false
)

/**
 * Source type for deck creation
 */
enum class DeckSource(val displayName: String) {
    LevelPreset("Level preset"),
    PhotoImport("Photo import"),
    TextImport("Text import"),
    AIGenerated("AI generated"),
    Manual("Manual"),
    YouTube("YouTube"),
    FileImport("File import"),
    UrlImport("Web page"),
    PdfImport("PDF import")
}
