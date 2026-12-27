package com.nomi.app.core.domain.reminder

import com.nomi.app.core.model.ReminderMessageKind

/**
 * Everything the reminder needs to know about the learner's day.
 * Produced by [ReminderContextProvider]; consumed by [ReminderPlanner.messageKind].
 */
data class ReminderContext(
    val reviewsToday: Long,
    val dueCount: Long,
    val streakDays: Int,
    val dailyTarget: Int
) {
    /**
     * The number a reminder quotes: cards still missing for today's target, not the
     * whole due backlog.
     */
    val cardsToStudy: Long
        get() = ReminderPlanner.cardsToTarget(reviewsToday, dueCount, dailyTarget)

    val kind: ReminderMessageKind
        get() = ReminderPlanner.messageKind(reviewsToday, cardsToStudy, streakDays)
}
