package com.nomi.app.core.domain.usecase

import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logDailyGoalReached
import com.nomi.app.core.analytics.logDeckArchived
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.gateway.WidgetRefresher
import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardSrsState
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyStage
import kotlinx.datetime.TimeZone

/**
 * Everything that has to happen when the learner rates a card, in the order it has to happen:
 *
 * 1. the SRS state, review log and status snapshot are written in one transaction;
 * 2. if this answer was the one that met today's target, the goal is reported and the day's
 *    remaining reminders are re-planned;
 * 3. the home-screen widget is refreshed;
 * 4. a deck whose last word just became Learned is archived.
 */
class RecordReviewUseCase(
    private val srsRepository: SrsRepository,
    private val deckRepository: DeckRepository,
    private val settings: SettingsRepository,
    private val analytics: AnalyticsService,
    private val reminders: ReminderRefresher,
    private val widget: WidgetRefresher,
    private val clock: () -> Long = ::currentTimeMillis,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() }
) {

    data class Outcome(
        val state: CardSrsState,
        /** True only for the single answer that crossed today's target. */
        val dailyGoalReached: Boolean,
        /** The deck this answer completed and archived, if it did. */
        val archivedDeck: Deck?
    )

    /** [streakDays] is only reported with the goal event; it does not affect scheduling. */
    suspend operator fun invoke(
        card: Card,
        rating: CardRating,
        front: ResolvedCardFront,
        stage: StudyStage,
        mode: LearningMode,
        streakDays: Int
    ): Outcome {
        val state = srsRepository.recordReview(card, rating, front, stage, mode)

        // Each rating adds exactly one log row, so equality fires once at the crossing;
        // recounting from the store keeps it correct across app restarts. On iOS this is what
        // removes today's remaining reminders (Android re-checks at fire time).
        val startOfDay = ReminderPlanner.startOfDayMillis(clock(), timeZone())
        val dailyTarget = settings.dailyTarget
        val goalReached = srsRepository.countReviewsSince(startOfDay).toInt() == dailyTarget
        if (goalReached) {
            analytics.logDailyGoalReached(dailyTarget = dailyTarget, streakDays = streakDays)
            reminders.refresh()
        }

        widget.refresh()

        return Outcome(state, goalReached, archiveIfFullyLearned(card.deckId))
    }

    /**
     * Runs after the review is committed so the fully-learned check sees the new status. An
     * already archived deck is left alone: only the crossing itself should be reported.
     */
    private suspend fun archiveIfFullyLearned(deckId: String): Deck? {
        val deck = deckRepository.getDeckById(deckId) ?: return null
        if (deck.isArchived || !deckRepository.isDeckFullyLearned(deckId)) return null
        deckRepository.setDeckArchived(deckId, archived = true)
        analytics.logDeckArchived(trigger = "auto_all_learned")
        return deck
    }
}
