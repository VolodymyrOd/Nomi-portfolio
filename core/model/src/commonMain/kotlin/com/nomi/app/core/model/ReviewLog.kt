package com.nomi.app.core.model

/**
 * Immutable record of one answered card. Logs are append-only and survive card
 * deletion, forming the raw dataset for all statistics (daily activity, retention,
 * streaks). Interval snapshots let analytics distinguish learning-step answers
 * (intervalBeforeDays < 1) from real memory tests without replaying the scheduler.
 */
data class ReviewLog(
    val id: String,
    val cardId: String,
    val deckId: String,
    val rating: CardRating,
    val reviewedAt: Long,
    /** Interval the card carried when it was shown; 0.0 means first-ever exposure. */
    val intervalBeforeDays: Double,
    /** Interval assigned by the scheduler as a result of this answer. */
    val intervalAfterDays: Double,
    val easeFactorAfter: Double
)
