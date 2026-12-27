package com.nomi.app.core.domain.study

import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyStage
import kotlin.math.max
import kotlin.math.round

/**
 * Pure SM-2 scheduler adapted to the app's three swipe ratings
 * (Again = left, Good = up, Easy = right). No clock, no I/O — given the previous
 * state and a rating it deterministically returns the next state, which makes the
 * whole spaced-repetition policy unit-testable in isolation.
 *
 * Status is driven by per-step mastery rather than by interval alone (single
 * source of truth: [StageQueueBuilder.isWordLearned]):
 * - In the cards stage, Easy marks the direction that was on the front as passed;
 *   Good and Again never change direction flags — step progress is monotonic
 *   within a stage, Again only re-queues the card in the session and applies the
 *   SM-2 relearn penalty (a lapse if the card had graduated before).
 * - In the typing stage, any non-Again rating marks the typing step as passed.
 * - Every Easy on a calendar day the card has not seen an Easy on before counts one
 *   more day toward mastery; Good and Again never add or take one back.
 * - A card is [CardStatus.Learned] once every step of the learning mode is passed —
 *   both directions in Simple mode, both directions plus typing in Hard mode — and
 *   those Easy ratings span [StageQueueBuilder.REQUIRED_EASY_DAYS] different days.
 *
 * The SM-2 interval/ease math is unchanged; it still governs when the card next
 * comes due — the step flags only decide the status.
 */
object SrsScheduler {

    const val DEFAULT_EASE_FACTOR = 2.5
    const val MIN_EASE_FACTOR = 1.3
    const val AGAIN_EASE_PENALTY = 0.2
    const val EASY_EASE_BONUS = 0.15
    const val EASY_INTERVAL_MULTIPLIER = 1.3

    /** SM-2 graduation ladder: first Good → 1 day, second Good → 6 days, then interval × ease. */
    const val FIRST_GOOD_INTERVAL_DAYS = 1.0
    const val SECOND_GOOD_INTERVAL_DAYS = 6.0
    const val FIRST_EASY_INTERVAL_DAYS = 4.0

    /** A forgotten card comes back within the same study day. */
    const val RELEARN_INTERVAL_DAYS = 10.0 / (24 * 60)

    /** Interval at which a card counts as mastered (Anki's "mature" threshold). */
    const val MATURE_INTERVAL_DAYS = 21.0

    const val DAY_MILLIS = 86_400_000L

    /**
     * Returns the card's next SRS state after answering with [rating] at [now],
     * where [front] is the side that was showing when the answer was given and
     * [todayEpochDay] is the learner's local calendar day of [now] (the unit the
     * two-different-days rule counts in). [previous] is null for a card that has never
     * been reviewed.
     */
    fun schedule(
        cardId: String,
        deckId: String,
        previous: CardSrsState?,
        rating: CardRating,
        front: ResolvedCardFront,
        stage: StudyStage,
        mode: LearningMode,
        now: Long,
        todayEpochDay: Long
    ): CardSrsState {
        val ease = previous?.easeFactor ?: DEFAULT_EASE_FACTOR
        val interval = previous?.intervalDays ?: 0.0
        val repetitions = previous?.repetitions ?: 0
        val lapses = previous?.lapses ?: 0

        // Step flags are monotonic: only the matching stage can set them, nothing
        // clears them. Easy marks the shown direction; a correct typing answer
        // (anything but Again) marks the typing step.
        val prevEasyWord = previous?.easyWordFront ?: false
        val prevEasyTranslation = previous?.easyTranslationFront ?: false
        val prevTypingPassed = previous?.typingPassed ?: false
        val easyWord = prevEasyWord ||
            (stage == StudyStage.Cards && rating == CardRating.Easy && front == ResolvedCardFront.Word)
        val easyTranslation = prevEasyTranslation ||
            (stage == StudyStage.Cards && rating == CardRating.Easy && front == ResolvedCardFront.Translation)
        val typingPassed = prevTypingPassed ||
            (stage == StudyStage.Typing && rating != CardRating.Again)
        // The day rule, monotonic like the step flags: an Easy on a day this card has
        // not been rated Easy on before adds one day toward mastery. Several Easys in one
        // sitting count once, and Again never takes a day back — it only re-queues the
        // card and applies the SM-2 relearn penalty.
        val prevEasyDayCount = previous?.easyDayCount ?: 0
        val prevLastEasyDay = previous?.lastEasyDay ?: 0L
        val isNewEasyDay = rating == CardRating.Easy &&
            (prevEasyDayCount == 0 || todayEpochDay > prevLastEasyDay)
        val easyDayCount = if (isNewEasyDay) prevEasyDayCount + 1 else prevEasyDayCount
        val lastEasyDay = if (isNewEasyDay) todayEpochDay else prevLastEasyDay
        val status =
            if (StageQueueBuilder.isWordLearned(
                    mode, easyWord, easyTranslation, typingPassed, easyDayCount
                )
            ) {
                CardStatus.Learned
            } else {
                CardStatus.Learning
            }

        return when (rating) {
            CardRating.Again -> CardSrsState(
                cardId = cardId,
                deckId = deckId,
                status = status,
                easeFactor = max(MIN_EASE_FACTOR, ease - AGAIN_EASE_PENALTY),
                intervalDays = RELEARN_INTERVAL_DAYS,
                repetitions = 0,
                // Only a card that had graduated (repetitions > 0) counts as a lapse.
                lapses = if (repetitions > 0) lapses + 1 else lapses,
                dueAt = now + (RELEARN_INTERVAL_DAYS * DAY_MILLIS).toLong(),
                lastReviewedAt = now,
                easyWordFront = easyWord,
                easyTranslationFront = easyTranslation,
                typingPassed = typingPassed,
                easyDayCount = easyDayCount,
                lastEasyDay = lastEasyDay
            )

            CardRating.Good -> {
                val newInterval = when (repetitions) {
                    0 -> FIRST_GOOD_INTERVAL_DAYS
                    1 -> SECOND_GOOD_INTERVAL_DAYS
                    else -> grow(interval, ease)
                }
                CardSrsState(
                    cardId = cardId,
                    deckId = deckId,
                    status = status,
                    easeFactor = ease,
                    intervalDays = newInterval,
                    repetitions = repetitions + 1,
                    lapses = lapses,
                    dueAt = now + (newInterval * DAY_MILLIS).toLong(),
                    lastReviewedAt = now,
                    easyWordFront = easyWord,
                    easyTranslationFront = easyTranslation,
                    typingPassed = typingPassed,
                    easyDayCount = easyDayCount,
                    lastEasyDay = lastEasyDay
                )
            }

            CardRating.Easy -> {
                val newInterval = if (repetitions == 0) {
                    FIRST_EASY_INTERVAL_DAYS
                } else {
                    grow(interval, ease * EASY_INTERVAL_MULTIPLIER)
                }
                CardSrsState(
                    cardId = cardId,
                    deckId = deckId,
                    status = status,
                    easeFactor = ease + EASY_EASE_BONUS,
                    intervalDays = newInterval,
                    repetitions = repetitions + 1,
                    lapses = lapses,
                    dueAt = now + (newInterval * DAY_MILLIS).toLong(),
                    lastReviewedAt = now,
                    easyWordFront = easyWord,
                    easyTranslationFront = easyTranslation,
                    typingPassed = typingPassed,
                    easyDayCount = easyDayCount,
                    lastEasyDay = lastEasyDay
                )
            }
        }
    }

    /** Grows an interval by [factor], always advancing at least one full day. */
    private fun grow(interval: Double, factor: Double): Double =
        max(round(interval * factor), interval + 1.0)
}
