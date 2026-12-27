package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.SrsScheduler
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyStage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SrsSchedulerTest {

    private val now = 1_700_000_000_000L
    private val today = 19_670L

    private fun schedule(
        previous: CardSrsState?,
        rating: CardRating,
        front: ResolvedCardFront = ResolvedCardFront.Word,
        stage: StudyStage = StudyStage.Cards,
        mode: LearningMode = LearningMode.Simple,
        day: Long = today
    ) = SrsScheduler.schedule("card", "deck", previous, rating, front, stage, mode, now, day)

    @Test
    fun firstGoodGraduatesToOneDayLearning() {
        val state = schedule(previous = null, rating = CardRating.Good)

        assertEquals(1.0, state.intervalDays)
        assertEquals(CardStatus.Learning, state.status)
        assertEquals(1, state.repetitions)
        assertEquals(SrsScheduler.DEFAULT_EASE_FACTOR, state.easeFactor)
        assertEquals(now + SrsScheduler.DAY_MILLIS, state.dueAt)
    }

    @Test
    fun goodLadderFollowsSm2Intervals() {
        var state = schedule(null, CardRating.Good)
        assertEquals(1.0, state.intervalDays)

        state = schedule(state, CardRating.Good)
        assertEquals(6.0, state.intervalDays)

        state = schedule(state, CardRating.Good)
        assertEquals(15.0, state.intervalDays) // 6 × 2.5

        state = schedule(state, CardRating.Good)
        assertEquals(38.0, state.intervalDays) // round(15 × 2.5)
        // Good never eases a direction, so the card stays Learning no matter how long
        // the interval grows — mastery requires an Easy in both directions.
        assertEquals(CardStatus.Learning, state.status)
    }

    @Test
    fun easyInOneDirectionMarksThatDirectionButStaysLearning() {
        val state = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)

        assertEquals(CardStatus.Learning, state.status)
        assertTrue(state.easyWordFront)
        assertFalse(state.easyTranslationFront)
        assertEquals(SrsScheduler.FIRST_EASY_INTERVAL_DAYS, state.intervalDays)
        assertEquals(SrsScheduler.DEFAULT_EASE_FACTOR + SrsScheduler.EASY_EASE_BONUS, state.easeFactor)
    }

    @Test
    fun easyInBothDirectionsOnDifferentDaysMarksLearnedInSimpleMode() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        assertEquals(CardStatus.Learning, wordEased.status)

        val bothEased = schedule(
            wordEased, CardRating.Easy, front = ResolvedCardFront.Translation, day = today + 1
        )

        assertEquals(CardStatus.Learned, bothEased.status)
        assertTrue(bothEased.easyWordFront)
        assertTrue(bothEased.easyTranslationFront)
        assertEquals(2, bothEased.easyDayCount)
    }

    @Test
    fun easyInBothDirectionsOnOneDayStaysLearning() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        val bothEased = schedule(wordEased, CardRating.Easy, front = ResolvedCardFront.Translation)

        // Every step passed, but a single sitting proves nothing about overnight retention.
        assertTrue(bothEased.easyWordFront)
        assertTrue(bothEased.easyTranslationFront)
        assertEquals(1, bothEased.easyDayCount)
        assertEquals(today, bothEased.lastEasyDay)
        assertEquals(CardStatus.Learning, bothEased.status)
    }

    @Test
    fun confirmingEasyOnALaterDayLearnsACrammedWord() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        val crammed = schedule(wordEased, CardRating.Easy, front = ResolvedCardFront.Translation)
        assertEquals(CardStatus.Learning, crammed.status)

        val confirmed = schedule(crammed, CardRating.Easy, day = today + 3)

        assertEquals(2, confirmed.easyDayCount)
        assertEquals(today + 3, confirmed.lastEasyDay)
        assertEquals(CardStatus.Learned, confirmed.status)
    }

    @Test
    fun repeatedEasyOnTheSameDayCountsOneDay() {
        var state = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        repeat(3) { state = schedule(state, CardRating.Easy, front = ResolvedCardFront.Translation) }

        assertEquals(1, state.easyDayCount)
        assertEquals(CardStatus.Learning, state.status)
    }

    @Test
    fun goodAndAgainNeverCountAnEasyDay() {
        val eased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)

        val afterGood = schedule(eased, CardRating.Good, day = today + 1)
        assertEquals(1, afterGood.easyDayCount)
        assertEquals(today, afterGood.lastEasyDay)

        val afterAgain = schedule(afterGood, CardRating.Again, day = today + 2)
        assertEquals(1, afterAgain.easyDayCount)
        assertEquals(today, afterAgain.lastEasyDay)
    }

    @Test
    fun againNeverTakesBackACountedEasyDay() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        val learned = schedule(
            wordEased, CardRating.Easy, front = ResolvedCardFront.Translation, day = today + 1
        )
        assertEquals(CardStatus.Learned, learned.status)

        val lapsed = schedule(learned, CardRating.Again, day = today + 2)

        // The day count is monotonic like the step flags; forgetting only costs interval
        // and ease, so the word stays learned.
        assertEquals(2, lapsed.easyDayCount)
        assertEquals(CardStatus.Learned, lapsed.status)
    }

    @Test
    fun hardModeAlsoRequiresTypingForLearned() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word, mode = LearningMode.Hard)
        val bothEased = schedule(
            wordEased,
            CardRating.Easy,
            front = ResolvedCardFront.Translation,
            mode = LearningMode.Hard,
            day = today + 1
        )
        // Both directions passed on two days, but the typing step is still missing.
        assertEquals(2, bothEased.easyDayCount)
        assertEquals(CardStatus.Learning, bothEased.status)

        val typed = schedule(
            bothEased, CardRating.Good, stage = StudyStage.Typing, mode = LearningMode.Hard, day = today + 1
        )
        assertTrue(typed.typingPassed)
        assertEquals(CardStatus.Learned, typed.status)
    }

    @Test
    fun hardModeStillNeedsTypingAfterTwoEasyDays() {
        var state = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word, mode = LearningMode.Hard)
        state = schedule(
            state,
            CardRating.Easy,
            front = ResolvedCardFront.Translation,
            mode = LearningMode.Hard,
            day = today + 1
        )
        state = schedule(state, CardRating.Easy, mode = LearningMode.Hard, day = today + 2)

        assertEquals(3, state.easyDayCount)
        assertFalse(state.typingPassed)
        assertEquals(CardStatus.Learning, state.status)
    }

    @Test
    fun typingStageMarksTypingOnlyOnNonAgain() {
        val wrong = schedule(null, CardRating.Again, stage = StudyStage.Typing, mode = LearningMode.Hard)
        assertFalse(wrong.typingPassed)

        val correct = schedule(wrong, CardRating.Good, stage = StudyStage.Typing, mode = LearningMode.Hard)
        assertTrue(correct.typingPassed)
        // Typing never touches the card-direction flags.
        assertFalse(correct.easyWordFront)
        assertFalse(correct.easyTranslationFront)
    }

    @Test
    fun cardsStageNeverSetsTypingFlag() {
        val state = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word, mode = LearningMode.Hard)

        assertFalse(state.typingPassed)
    }

    @Test
    fun goodOnLearnedCardKeepsItLearned() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)
        val learned = schedule(
            wordEased, CardRating.Easy, front = ResolvedCardFront.Translation, day = today + 1
        )
        assertEquals(CardStatus.Learned, learned.status)

        val state = schedule(learned, CardRating.Good, day = today + 1)

        assertEquals(CardStatus.Learned, state.status)
        assertTrue(state.easyWordFront)
        assertTrue(state.easyTranslationFront)
        assertTrue(state.intervalDays > learned.intervalDays)
    }

    @Test
    fun againPreservesPassedDirectionsButAppliesRelearnPenalty() {
        val wordEased = schedule(null, CardRating.Easy, front = ResolvedCardFront.Word)

        val lapsed = schedule(wordEased, CardRating.Again)

        // Step progress is monotonic: Again re-queues in the session and hits the SM-2
        // relearn penalty, but never takes back a passed direction.
        assertTrue(lapsed.easyWordFront)
        assertFalse(lapsed.easyTranslationFront)
        assertEquals(CardStatus.Learning, lapsed.status)
        assertEquals(SrsScheduler.RELEARN_INTERVAL_DAYS, lapsed.intervalDays)
    }

    @Test
    fun againOnGraduatedCardCountsALapseAndDemotes() {
        val graduated = schedule(null, CardRating.Good)

        val state = schedule(graduated, CardRating.Again)

        assertEquals(CardStatus.Learning, state.status)
        assertEquals(0, state.repetitions)
        assertEquals(1, state.lapses)
        assertEquals(SrsScheduler.DEFAULT_EASE_FACTOR - SrsScheduler.AGAIN_EASE_PENALTY, state.easeFactor)
        assertEquals(SrsScheduler.RELEARN_INTERVAL_DAYS, state.intervalDays)
        assertTrue(state.dueAt < now + SrsScheduler.DAY_MILLIS)
    }

    @Test
    fun againOnNewCardIsNotALapse() {
        val state = schedule(null, CardRating.Again)

        assertEquals(0, state.lapses)
        assertEquals(CardStatus.Learning, state.status)
    }

    @Test
    fun easeFactorNeverDropsBelowMinimum() {
        var state = schedule(null, CardRating.Good)
        repeat(10) { state = schedule(state, CardRating.Again) }

        assertEquals(SrsScheduler.MIN_EASE_FACTOR, state.easeFactor)
    }

    @Test
    fun relearnedCardGraduatesBackAtOneDay() {
        val lapsed = schedule(schedule(null, CardRating.Good), CardRating.Again)

        val state = schedule(lapsed, CardRating.Good)

        assertEquals(1.0, state.intervalDays)
        assertEquals(1, state.repetitions)
        assertEquals(1, state.lapses) // lapse history is preserved
    }

    @Test
    fun intervalAlwaysAdvancesAtLeastOneDayEvenAtMinimumEase() {
        // Ease at floor: 1 day × 1.3 rounds to 1, which would repeat forever
        // without the +1 day guarantee.
        var state = schedule(null, CardRating.Good)
        repeat(10) { state = schedule(state, CardRating.Again) }
        state = schedule(state, CardRating.Good) // back to 1 day
        state = schedule(state, CardRating.Good) // 6 days
        val before = state.intervalDays

        state = schedule(state, CardRating.Good)

        assertTrue(state.intervalDays >= before + 1.0)
    }
}
