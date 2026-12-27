package com.nomi.app.core.domain.study

import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyItem

/**
 * Builds stage queues and holds the single source of truth for what "learned"
 * means per [LearningMode]. Pure functions — no clock, no I/O; the current calendar
 * day is passed in where the day rule needs it.
 */
object StageQueueBuilder {

    /**
     * Distinct calendar days with an Easy rating that a word needs before it counts as
     * learned. Two: passing both directions in one sitting says nothing about whether
     * the word survived a night, so the last step is always a later day's confirmation.
     */
    const val REQUIRED_EASY_DAYS = 2

    /** Direction shown for the new-day confirmation card; see [needsNewDayConfirmation]. */
    private val CONFIRMATION_FRONT = ResolvedCardFront.Word

    /**
     * Cards-stage queue: for every word, one entry per direction that has not been
     * passed yet (rated Easy), plus one confirmation entry for every word that only
     * needs a later day's Easy ([needsNewDayConfirmation]). Confirmations lead — they
     * are the entries that actually turn words Learned today — then all word-front
     * entries, then all translation-front ones, so the learner finishes one direction
     * before starting the other. Within each block, entries whose key is in [struggled]
     * (rated Again on the previous pass) come first; the rest are shuffled.
     *
     * Cards belonging to [priorityDeckIds] are pulled to the front of each group. The
     * mixed "All cards" session uses this for Hard-mode decks, whose words carry an
     * extra typing step and so are worth reaching while the learner is freshest.
     *
     * [todayEpochDay] has no default on purpose: a caller that forgot to pass the
     * current day would silently drop every confirmation from the queue.
     */
    fun buildCardsQueue(
        cards: List<Card>,
        states: Map<String, CardSrsState>,
        todayEpochDay: Long,
        struggled: Set<String> = emptySet(),
        priorityDeckIds: Set<String> = emptySet()
    ): List<StudyItem> {
        val confirmations = cards
            .filter { needsNewDayConfirmation(states[it.id], todayEpochDay) }
            .map { StudyItem(it, CONFIRMATION_FRONT) }
        val wordFirst = cards
            .filter { states[it.id]?.easyWordFront != true }
            .map { StudyItem(it, ResolvedCardFront.Word) }
        val translationFirst = cards
            .filter { states[it.id]?.easyTranslationFront != true }
            .map { StudyItem(it, ResolvedCardFront.Translation) }
        return orderBlock(confirmations, struggled, priorityDeckIds) +
            orderBlock(wordFirst, struggled, priorityDeckIds) +
            orderBlock(translationFirst, struggled, priorityDeckIds)
    }

    /**
     * Typing-stage queue: words not yet typed correctly, always shown with the
     * translation on the front so the learner produces the learning-language word.
     * Cards from [priorityDeckIds] lead, as in the cards stage.
     */
    fun buildTypingQueue(
        cards: List<Card>,
        states: Map<String, CardSrsState>,
        priorityDeckIds: Set<String> = emptySet()
    ): List<StudyItem> = byDeckPriority(
        cards
            .filter { states[it.id]?.typingPassed != true }
            .map { StudyItem(it, ResolvedCardFront.Translation) },
        priorityDeckIds
    )

    /**
     * A word is learned once every step of the given [mode] is passed *and* its Easy
     * ratings span at least [REQUIRED_EASY_DAYS] different calendar days.
     */
    fun isWordLearned(
        mode: LearningMode,
        easyWordFront: Boolean,
        easyTranslationFront: Boolean,
        typingPassed: Boolean,
        easyDayCount: Int
    ): Boolean = easyWordFront && easyTranslationFront &&
        (!mode.requiresTyping || typingPassed) &&
        easyDayCount >= REQUIRED_EASY_DAYS

    /**
     * True when both directions are already passed but every Easy so far landed on a
     * single calendar day, and that day is not [todayEpochDay]: the word needs one
     * confirming Easy today. Deliberately ignores `dueAt` — the study queue never gated
     * on it, so waiting a day is the only requirement.
     */
    fun needsNewDayConfirmation(state: CardSrsState?, todayEpochDay: Long): Boolean {
        if (state == null) return false
        if (!state.easyWordFront || !state.easyTranslationFront) return false
        if (state.easyDayCount >= REQUIRED_EASY_DAYS) return false
        return state.lastEasyDay < todayEpochDay
    }

    /**
     * How many of the [mode]'s per-word steps this state has completed (null state = 0).
     * The new-day confirmation counts as the last step, so a word crammed in one sitting
     * reads as one step short of done rather than as finished-but-not-learned.
     */
    fun completedSteps(state: CardSrsState?, mode: LearningMode): Int {
        if (state == null) return 0
        var steps = 0
        if (state.easyWordFront) steps++
        if (state.easyTranslationFront) steps++
        if (mode.requiresTyping && state.typingPassed) steps++
        if (state.easyDayCount >= REQUIRED_EASY_DAYS) steps++
        return steps
    }

    private fun orderBlock(
        items: List<StudyItem>,
        struggled: Set<String>,
        priorityDeckIds: Set<String>
    ): List<StudyItem> {
        if (struggled.isEmpty()) return byDeckPriority(items, priorityDeckIds)
        val (hard, rest) = items.partition { it.key in struggled }
        return byDeckPriority(hard, priorityDeckIds) + byDeckPriority(rest, priorityDeckIds)
    }

    private fun byDeckPriority(
        items: List<StudyItem>,
        priorityDeckIds: Set<String>
    ): List<StudyItem> {
        if (priorityDeckIds.isEmpty()) return items.shuffled()
        val (priority, rest) = items.partition { it.card.deckId in priorityDeckIds }
        return priority.shuffled() + rest.shuffled()
    }
}
