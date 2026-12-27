package com.nomi.app.core.domain.reminder

import com.nomi.app.core.model.ReminderMessageKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A daily reminder definition. [id] is stable — platforms key alarms/request identifiers off it. */
data class ReminderSlot(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val withSound: Boolean
)

/** A concrete calendar occurrence of [slot] on [date]; used for the iOS scheduling window. */
data class ReminderOccurrence(
    val slot: ReminderSlot,
    val date: LocalDate
)

/**
 * Pure scheduling rules for the study reminders. Time zone and "now" are always
 * passed in (same convention as StatisticsCalculator), so both platform schedulers
 * share one deterministic, unit-testable source of truth.
 */
object ReminderPlanner {

    /** Fixed schedule while "Automatic reminders" is on: 10:00 silent, evenings with sound. */
    val AUTO_SLOTS = listOf(
        ReminderSlot(id = 1, hour = 10, minute = 0, withSound = false),
        ReminderSlot(id = 2, hour = 19, minute = 0, withSound = true),
        ReminderSlot(id = 3, hour = 21, minute = 0, withSound = true)
    )

    const val CUSTOM_SLOT_ID = 4

    /**
     * Quiet hours: nothing is delivered from [QUIET_START_HOUR] up to [QUIET_END_HOUR].
     * A slot falling inside the window is pushed to its end rather than dropped — the
     * user still asked to be reminded, just not while asleep.
     */
    const val QUIET_START_HOUR = 0
    const val QUIET_END_HOUR = 7

    /** Every slot id a platform may have armed; cancel all of these when rescheduling. */
    val ALL_SLOT_IDS: List<Int> = AUTO_SLOTS.map { it.id } + CUSTOM_SLOT_ID

    /**
     * iOS pre-schedules one-shot requests this many days ahead. 3 slots x 14 days = 42
     * pending requests, safely under the OS cap of 64 per app.
     */
    const val IOS_WINDOW_DAYS = 14

    fun activeSlots(
        remindersEnabled: Boolean,
        autoEnabled: Boolean,
        customMinutesOfDay: Int
    ): List<ReminderSlot> =
        if (!remindersEnabled) {
            emptyList()
        } else if (autoEnabled) {
            AUTO_SLOTS.map { it.outsideQuietHours() }
        } else {
            listOf(
                ReminderSlot(
                    id = CUSTOM_SLOT_ID,
                    hour = customMinutesOfDay / 60,
                    minute = customMinutesOfDay % 60,
                    withSound = true
                ).outsideQuietHours()
            )
        }

    /** True while the clock reads inside the quiet window (start inclusive, end exclusive). */
    fun isQuietHour(hour: Int): Boolean = hour in QUIET_START_HOUR until QUIET_END_HOUR

    /** True if [nowMillis] falls in the quiet window in [timeZone]; used as a delivery-time guard. */
    fun isQuietTime(nowMillis: Long, timeZone: TimeZone): Boolean =
        isQuietHour(Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(timeZone).hour)

    /** Moves a slot out of the quiet window to its first allowed minute; others pass through. */
    private fun ReminderSlot.outsideQuietHours(): ReminderSlot =
        if (isQuietHour(hour)) copy(hour = QUIET_END_HOUR, minute = 0) else this

    /** A reminder is only worth showing while the user is still below the daily target. */
    fun shouldNotify(reviewsToday: Long, dailyTarget: Int): Boolean = reviewsToday < dailyTarget

    /**
     * How many cards a reminder should ask for: what is left of today's target, capped
     * by what is actually due. The whole backlog reads as a chore ("312 cards"); the
     * target is the promise the user made to themselves and the number the Home ring shows.
     */
    fun cardsToTarget(reviewsToday: Long, dueCount: Long, dailyTarget: Int): Long =
        minOf(dueCount, (dailyTarget - reviewsToday).coerceAtLeast(0L))

    /**
     * Which story this reminder should tell, most motivating first: an untouched
     * streak about to break beats a card count, which beats the generic nudge.
     * [cardsToStudy] is the target-bounded count from [cardsToTarget], so a met
     * target never produces a "0 cards" body. Pure so both platform schedulers pick
     * identically (Android at fire time, iOS at schedule time).
     */
    fun messageKind(reviewsToday: Long, cardsToStudy: Long, streakDays: Int): ReminderMessageKind =
        when {
            streakDays > 0 && reviewsToday == 0L -> ReminderMessageKind.StreakAtRisk
            cardsToStudy > 0 -> ReminderMessageKind.DueCards
            else -> ReminderMessageKind.Generic
        }

    /** Same day-boundary formula as the statistics screen, so "reviews today" matches the Home ring. */
    fun startOfDayMillis(nowMillis: Long, timeZone: TimeZone): Long =
        localDate(nowMillis, timeZone).atStartOfDayIn(timeZone).toEpochMilliseconds()

    /** Start of tomorrow; anything due before it counts as "due today" in reminders. */
    fun startOfNextDayMillis(nowMillis: Long, timeZone: TimeZone): Long =
        localDate(nowMillis, timeZone)
            .plus(1, DateTimeUnit.DAY)
            .atStartOfDayIn(timeZone)
            .toEpochMilliseconds()

    /** Epoch millis of the next time [slot] fires: today if still strictly ahead of now, else tomorrow. */
    fun nextOccurrenceMillis(slot: ReminderSlot, nowMillis: Long, timeZone: TimeZone): Long {
        val today = localDate(nowMillis, timeZone)
        val todayAt = occurrenceMillis(slot, today, timeZone)
        return if (todayAt > nowMillis) {
            todayAt
        } else {
            occurrenceMillis(slot, today.plus(1, DateTimeUnit.DAY), timeZone)
        }
    }

    fun occurrenceMillis(slot: ReminderSlot, date: LocalDate, timeZone: TimeZone): Long =
        LocalDateTime(date, LocalTime(slot.hour, slot.minute))
            .toInstant(timeZone)
            .toEpochMilliseconds()

    /**
     * Concrete occurrences for the next [days] days. Day 0 keeps only slots still ahead
     * of now — or none at all when [skipToday] (daily target already met).
     */
    fun occurrencesForWindow(
        slots: List<ReminderSlot>,
        nowMillis: Long,
        timeZone: TimeZone,
        days: Int = IOS_WINDOW_DAYS,
        skipToday: Boolean
    ): List<ReminderOccurrence> {
        val today = localDate(nowMillis, timeZone)
        return (0 until days).flatMap { dayOffset ->
            val date = today.plus(dayOffset, DateTimeUnit.DAY)
            slots.mapNotNull { slot ->
                val dropped = dayOffset == 0 &&
                    (skipToday || occurrenceMillis(slot, date, timeZone) <= nowMillis)
                if (dropped) null else ReminderOccurrence(slot, date)
            }
        }
    }

    private fun localDate(nowMillis: Long, timeZone: TimeZone): LocalDate =
        Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(timeZone).date
}
