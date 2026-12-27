package com.nomi.app.core.domain.study

import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import kotlin.math.max
import kotlin.math.min

/**
 * Turns a status the learner picked by hand into the SRS state that has to back it.
 *
 * Pure, like [SrsScheduler] and [StageQueueBuilder]: no clock, no I/O — the caller passes
 * the current time and local day in.
 *
 * The written status alone is not enough. `StudyProgressDao.recomputeSrsStatuses`
 * re-derives Learned/Learning from the per-step flags whenever a deck's learning mode
 * changes, so a hand-set status whose flags disagree with it would silently flip back.
 * Every state built here therefore satisfies [StageQueueBuilder.isWordLearned] exactly
 * when its status says Learned.
 */
object ManualCardStatus {

    /**
     * The state to store for [target], or null when the row must be deleted — a card
     * without an SRS row is [CardStatus.New], which is what "start this word over" means.
     */
    fun stateFor(
        cardId: String,
        deckId: String,
        previous: CardSrsState?,
        target: CardStatus,
        now: Long,
        todayEpochDay: Long
    ): CardSrsState? = when (target) {
        CardStatus.New -> null
        CardStatus.Learned -> learned(cardId, deckId, previous, now, todayEpochDay)
        CardStatus.Learning -> learning(cardId, deckId, previous, now)
    }

    /**
     * Every step passed, including typing: the deck may be in Simple mode today, but the
     * learner can switch it to Hard tomorrow, and a word they marked as known should not
     * be demoted by that switch.
     */
    private fun learned(
        cardId: String,
        deckId: String,
        previous: CardSrsState?,
        now: Long,
        todayEpochDay: Long
    ): CardSrsState {
        val interval = max(previous?.intervalDays ?: 0.0, SrsScheduler.MATURE_INTERVAL_DAYS)
        return CardSrsState(
            cardId = cardId,
            deckId = deckId,
            status = CardStatus.Learned,
            easeFactor = previous?.easeFactor ?: SrsScheduler.DEFAULT_EASE_FACTOR,
            intervalDays = interval,
            repetitions = max(previous?.repetitions ?: 0, 1),
            lapses = previous?.lapses ?: 0,
            dueAt = now + (interval * SrsScheduler.DAY_MILLIS).toLong(),
            lastReviewedAt = now,
            easyWordFront = true,
            easyTranslationFront = true,
            typingPassed = true,
            easyDayCount = StageQueueBuilder.REQUIRED_EASY_DAYS,
            lastEasyDay = todayEpochDay
        )
    }

    /**
     * Back into the queue without throwing away what the word already earned. Demoting a
     * learned word keeps its direction flags and only takes away the multi-day
     * confirmation (lastEasyDay = 0 makes it due for one today); promoting a brand-new
     * word starts it at a single passed step rather than inventing progress.
     */
    private fun learning(
        cardId: String,
        deckId: String,
        previous: CardSrsState?,
        now: Long
    ): CardSrsState = if (previous == null) {
        CardSrsState(
            cardId = cardId,
            deckId = deckId,
            status = CardStatus.Learning,
            easeFactor = SrsScheduler.DEFAULT_EASE_FACTOR,
            intervalDays = SrsScheduler.FIRST_GOOD_INTERVAL_DAYS,
            repetitions = 1,
            lapses = 0,
            dueAt = now,
            lastReviewedAt = now,
            easyWordFront = true,
            easyTranslationFront = false,
            typingPassed = false,
            easyDayCount = 0,
            lastEasyDay = 0
        )
    } else {
        previous.copy(
            status = CardStatus.Learning,
            easyDayCount = min(previous.easyDayCount, StageQueueBuilder.REQUIRED_EASY_DAYS - 1),
            lastEasyDay = 0,
            dueAt = now,
            lastReviewedAt = now
        )
    }
}
