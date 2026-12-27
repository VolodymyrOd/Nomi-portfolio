package com.nomi.app.core.notifications

import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.reminder.ReminderContextProvider
import com.nomi.app.core.domain.reminder.ReminderOccurrence
import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.model.ReminderMessageKind
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Instant

/**
 * UNUserNotificationCenter-based reminders. iOS runs no app code at delivery time,
 * so the daily-target check cannot happen then; instead a rolling [ReminderPlanner
 * .IOS_WINDOW_DAYS]-day window of one-shot requests is scheduled, and every call to
 * [refresh] (app foreground, settings change, target reached) rebuilds it — dropping
 * today's remaining slots once the target is met. If the app is never opened, zero
 * words were learned and the pre-scheduled reminders are correct by definition.
 */
actual class ReminderScheduler(
    private val settings: SettingsRepository,
    private val srsRepository: SrsRepository,
    private val contextProvider: ReminderContextProvider
) {
    private val center: UNUserNotificationCenter
        get() = UNUserNotificationCenter.currentNotificationCenter()

    actual suspend fun refresh() {
        if (!isAuthorized()) {
            // Requests added while unauthorized never display; keep the center clean.
            cancelAll()
            return
        }

        val now = currentTimeMillis()
        val timeZone = TimeZone.currentSystemDefault()
        // Message text is baked at schedule time; every refresh (app open, review
        // recorded, settings/language change) re-bakes it with fresh numbers.
        val reminderContext = contextProvider.context(now, timeZone)
        val skipToday = !ReminderPlanner.shouldNotify(reminderContext.reviewsToday, settings.dailyTarget)

        // Future days' due counts come from the current SRS states: a card due on
        // Wednesday is already known today. Reviews done in between only shrink the
        // count, and each of those app opens re-runs this refresh anyway.
        val states = srsRepository.getAllSrsStates().values
        val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(timeZone).date

        cancelAll()
        ReminderPlanner.occurrencesForWindow(
            slots = ReminderPlanner.activeSlots(
                settings.remindersEnabled, settings.autoRemindersEnabled, settings.reminderTimeMinutes
            ),
            nowMillis = now,
            timeZone = timeZone,
            skipToday = skipToday
        ).forEach { occurrence ->
            val content = if (occurrence.date == today) {
                ReminderMessages.resolve(reminderContext)
            } else {
                // Whether the streak survives until a future day is unknowable now,
                // so pre-scheduled days only tell the due-count or generic story.
                val endOfDay = occurrence.date.plus(1, DateTimeUnit.DAY)
                    .atStartOfDayIn(timeZone).toEpochMilliseconds()
                val dueCount = states.count { it.dueAt < endOfDay }.toLong()
                // Nothing is studied yet on a future day, so the whole target is still
                // ahead; reviewsToday = 1 only suppresses the streak story (see above).
                val cardsToStudy = ReminderPlanner.cardsToTarget(
                    reviewsToday = 0, dueCount = dueCount, dailyTarget = settings.dailyTarget
                )
                ReminderMessages.resolve(
                    ReminderPlanner.messageKind(
                        reviewsToday = 1, cardsToStudy = cardsToStudy, streakDays = 0
                    ),
                    cardsToStudy = cardsToStudy,
                    streakDays = 0
                )
            }
            center.addNotificationRequest(
                occurrence.toRequest(content.title, content.body, content.kind),
                withCompletionHandler = null
            )
        }
    }

    actual suspend fun cancelAll() {
        val reminderIds = pendingReminderIds()
        if (reminderIds.isNotEmpty()) {
            center.removePendingNotificationRequestsWithIdentifiers(reminderIds)
        }
    }

    private suspend fun isAuthorized(): Boolean = suspendCancellableCoroutine { cont ->
        center.getNotificationSettingsWithCompletionHandler { notificationSettings ->
            val status = notificationSettings?.authorizationStatus
            cont.resume(
                status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional
            )
        }
    }

    /** Only this feature's requests — never clobber unrelated pending notifications. */
    private suspend fun pendingReminderIds(): List<String> = suspendCancellableCoroutine { cont ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            cont.resume(
                requests.orEmpty()
                    .filterIsInstance<UNNotificationRequest>()
                    .map { it.identifier }
                    .filter { it.startsWith(IDENTIFIER_PREFIX) }
            )
        }
    }

    private fun ReminderOccurrence.toRequest(
        title: String,
        body: String,
        kind: ReminderMessageKind
    ): UNNotificationRequest {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(if (slot.withSound) UNNotificationSound.defaultSound else null)
            // Read back by NotificationOpenReporter in the Swift app when the learner taps this,
            // so reminder-driven opens can be told apart by which story brought them in.
            setUserInfo(mapOf(ReminderNotificationKeys.KIND to kind.name))
        }
        // NSDateComponents has its own `date` property, which would shadow ours in apply {}.
        val occurrenceDate = date
        val components = NSDateComponents().apply {
            year = occurrenceDate.year.toLong()
            month = occurrenceDate.month.number.toLong()
            day = occurrenceDate.day.toLong()
            hour = slot.hour.toLong()
            minute = slot.minute.toLong()
        }
        return UNNotificationRequest.requestWithIdentifier(
            identifier = "$IDENTIFIER_PREFIX.s${slot.id}.$date",
            content = content,
            trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                components, repeats = false
            )
        )
    }

    private companion object {
        const val IDENTIFIER_PREFIX = "com.nomi.app.reminder"
    }
}
