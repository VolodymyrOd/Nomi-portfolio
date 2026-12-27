package com.nomi.app.core.common

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

expect fun currentTimeMillis(): Long

/**
 * The local calendar day of [nowMillis] as an epoch day — the unit the "Easy on two
 * different days" rule counts in (see StageQueueBuilder.REQUIRED_EASY_DAYS).
 *
 * Uses the same day boundary as ReminderPlanner.startOfDayMillis and the statistics
 * screen, so "today" means one thing everywhere in the app.
 */
fun localEpochDay(
    nowMillis: Long = currentTimeMillis(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(timeZone).date.toEpochDays()
