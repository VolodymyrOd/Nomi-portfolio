package com.nomi.app.core.notifications

import com.nomi.app.core.domain.reminder.ReminderContext
import com.nomi.app.core.model.ReminderMessageKind
import com.nomi.app.resources.Res
import com.nomi.app.resources.notification_due_cards_body
import com.nomi.app.resources.notification_reminder_body
import com.nomi.app.resources.notification_reminder_title
import com.nomi.app.resources.notification_streak_risk_body
import com.nomi.app.resources.notification_streak_risk_body_due
import com.nomi.app.resources.notification_streak_risk_title
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/** Resolved notification text, ready to hand to the platform notification API. */
data class ReminderContent(
    val title: String,
    val body: String,
    /** Which story this text tells; carried so a notification tap can be attributed to it. */
    val kind: ReminderMessageKind
)

/**
 * Payload key carrying [ReminderMessageKind.name] on a delivered reminder. Shared by both
 * platforms — Android puts it on the launch Intent, iOS in the notification's userInfo — so the
 * tap can be attributed to the story that earned it.
 */
object ReminderNotificationKeys {
    const val KIND = "nomi_reminder_kind"
}

/** Turns a message kind plus its numbers into localized notification text. */
object ReminderMessages {

    /** [cardsToStudy] is always the target-bounded count, never the raw due backlog. */
    suspend fun resolve(
        kind: ReminderMessageKind,
        cardsToStudy: Long,
        streakDays: Int
    ): ReminderContent =
        when (kind) {
            ReminderMessageKind.StreakAtRisk -> ReminderContent(
                kind = kind,
                title = getString(Res.string.notification_streak_risk_title, streakDays),
                body = if (cardsToStudy > 0) {
                    getPluralString(
                        Res.plurals.notification_streak_risk_body_due,
                        cardsToStudy.toInt(),
                        cardsToStudy.toInt()
                    )
                } else {
                    getString(Res.string.notification_streak_risk_body)
                }
            )
            ReminderMessageKind.DueCards -> ReminderContent(
                kind = kind,
                title = getString(Res.string.notification_reminder_title),
                body = getPluralString(
                    Res.plurals.notification_due_cards_body,
                    cardsToStudy.toInt(),
                    cardsToStudy.toInt()
                )
            )
            ReminderMessageKind.Generic -> ReminderContent(
                kind = kind,
                title = getString(Res.string.notification_reminder_title),
                body = getString(Res.string.notification_reminder_body)
            )
        }

    suspend fun resolve(context: ReminderContext): ReminderContent =
        resolve(context.kind, context.cardsToStudy, context.streakDays)
}
