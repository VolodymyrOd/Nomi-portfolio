package com.nomi.app.core.database

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity
data class DeckEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sourceType: String,
    val learningLanguageCode: String,
    val nativeLanguageCode: String,
    val createdAt: Long,
    val isCompleted: Boolean = false,
    // Whether the deck is archived (hidden from the active deck list and excluded from
    // the Home "study all" session).
    val isArchived: Boolean = false,
    // Learning mode for THIS deck (LearningMode.name). Snapshotted from the app-wide
    // default at creation; changing the default afterward never touches existing decks.
    // The learner can change it per deck, which recomputes only this deck's statuses.
    val learningMode: String = "Simple"
)

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class CardEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val word: String,
    val translation: String,
    val description: String?,
    val pictureUrl: String?,
    val notes: String?,
    val status: String = "New",
    val nextReviewAt: Long?,
    // Phonetic transcription of `word` (e.g. "/əˈbʌndənt/"). Nullable: generation
    // may omit it for languages where it adds nothing.
    val transcription: String?,
    // Example sentence in the learning language showing `word` in context. Nullable:
    // generation responses that omit it simply have none.
    val example: String? = null,
)

/**
 * SRS tracking state, one row per studied card. Kept separate from CardEntity so
 * learning progress is independent of card content; a card without a row is New.
 */
@Entity(
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class CardSrsStateEntity(
    @PrimaryKey val cardId: String,
    val deckId: String,
    val status: String,
    val easeFactor: Double,
    val intervalDays: Double,
    val repetitions: Int,
    val lapses: Int,
    val dueAt: Long,
    val lastReviewedAt: Long,
    // Per-direction "Easy" mastery: a card is Learned only once it has been rated
    // Easy in both the word-first and translation-first directions (plus, in Hard
    // learning mode, passed the typing stage).
    val easyWordFront: Boolean = false,
    val easyTranslationFront: Boolean = false,
    // True once the word was typed correctly in the typing stage. Only required for
    // Learned status in Hard learning mode.
    val typingPassed: Boolean = false,
    // Distinct local calendar days that carried an Easy rating, and the last of them as a
    // local epoch day. Learned requires two such days (StageQueueBuilder.REQUIRED_EASY_DAYS):
    // passing both directions in one sitting proves nothing about overnight retention.
    val easyDayCount: Int = 0,
    val lastEasyDay: Long = 0
)

/** Append-only review history. No FK on purpose: statistics survive card deletion. */
@Entity(indices = [Index("reviewedAt"), Index("deckId")])
data class ReviewLogEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val deckId: String,
    val rating: String,
    val reviewedAt: Long,
    val intervalBeforeDays: Double,
    val intervalAfterDays: Double,
    val easeFactorAfter: Double
)

/**
 * Words the learner explicitly deleted from a deck. No FK on purpose: the record
 * must survive card and deck deletion so future deck generation can keep skipping
 * these words ("skip learned and deleted").
 */
@Entity(indices = [Index("word")])
data class DeletedWordEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val word: String,
    val translation: String,
    val deletedAt: Long
)

/** A deck row joined with its card counts; see DeckDao.observeDecksWithStats. */
data class DeckWithStats(
    @Embedded val deck: DeckEntity,
    val totalCards: Int,
    val learnedCount: Int,
    // Per-step progress sums over the deck's cards, used for the stage-based
    // deck percent (steps done / steps per word × total).
    val wordFrontPassedCount: Int,
    val translationFrontPassedCount: Int,
    val typingPassedCount: Int,
    // Cards whose Easy ratings already span the required number of different days —
    // the last learning step, counted like the ones above.
    val confirmedCount: Int,
    // Cards with study work available today. Excludes learned cards and cards that only
    // wait for the new-day confirming Easy, so the "N to review" figures never promise a
    // session that would open empty.
    val pendingTodayCount: Int
)
