package com.nomi.app.core.domain.reminder

import com.nomi.app.core.domain.reminder.ReminderPlanner
import com.nomi.app.core.domain.reminder.ReminderSlot
import com.nomi.app.core.model.ReminderMessageKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReminderPlannerTest {

    private val zone = TimeZone.UTC
    private val dayMillis = 24 * 60 * 60 * 1000L

    // 2023-11-15T00:00:00Z, a clean UTC day boundary keeps expectations readable.
    private val todayStart = 1_700_006_400_000L

    private fun at(hour: Int, minute: Int = 0) =
        todayStart + (hour * 60 + minute) * 60_000L

    // ==================== Active slots ====================

    @Test
    fun masterSwitchOffDisablesEverySlot() {
        assertEquals(
            emptyList(),
            ReminderPlanner.activeSlots(
                remindersEnabled = false, autoEnabled = true, customMinutesOfDay = 17 * 60
            )
        )
        assertEquals(
            emptyList(),
            ReminderPlanner.activeSlots(
                remindersEnabled = false, autoEnabled = false, customMinutesOfDay = 17 * 60
            )
        )
    }

    @Test
    fun autoModeUsesTheFixedSchedule() {
        val slots = ReminderPlanner.activeSlots(
            remindersEnabled = true, autoEnabled = true, customMinutesOfDay = 17 * 60
        )

        assertEquals(
            listOf(
                ReminderSlot(id = 1, hour = 10, minute = 0, withSound = false),
                ReminderSlot(id = 2, hour = 19, minute = 0, withSound = true),
                ReminderSlot(id = 3, hour = 21, minute = 0, withSound = true)
            ),
            slots
        )
    }

    @Test
    fun manualModeUsesOneCustomSlotWithSound() {
        val slots = ReminderPlanner.activeSlots(
            remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 17 * 60
        )

        assertEquals(
            listOf(ReminderSlot(id = ReminderPlanner.CUSTOM_SLOT_ID, hour = 17, minute = 0, withSound = true)),
            slots
        )
    }

    @Test
    fun customSlotSplitsMinutesOfDay() {
        val slots = ReminderPlanner.activeSlots(
            remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 9 * 60 + 45
        )

        assertEquals(9, slots.single().hour)
        assertEquals(45, slots.single().minute)
    }

    // ==================== Quiet hours ====================

    @Test
    fun quietWindowCoversMidnightUntilSeven() {
        assertTrue(ReminderPlanner.isQuietHour(0))
        assertTrue(ReminderPlanner.isQuietHour(3))
        assertTrue(ReminderPlanner.isQuietHour(6))
        assertFalse(ReminderPlanner.isQuietHour(7))
        assertFalse(ReminderPlanner.isQuietHour(23))
    }

    @Test
    fun customSlotInsideQuietHoursMovesToSeven() {
        val slot = ReminderPlanner.activeSlots(
            remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 2 * 60 + 30
        ).single()

        assertEquals(7, slot.hour)
        assertEquals(0, slot.minute)
    }

    @Test
    fun customSlotAtTheEdgesOfTheQuietWindow() {
        // 00:00 is inside the window and shifts; 07:00 is the first allowed minute and stays.
        assertEquals(
            7,
            ReminderPlanner.activeSlots(
                remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 0
            ).single().hour
        )
        val allowed = ReminderPlanner.activeSlots(
            remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 7 * 60
        ).single()
        assertEquals(7, allowed.hour)
        assertEquals(0, allowed.minute)
        // 06:59 shifts and loses its minute; 23:30 is untouched.
        assertEquals(
            7 to 0,
            ReminderPlanner.activeSlots(
                remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 6 * 60 + 59
            ).single().let { it.hour to it.minute }
        )
        assertEquals(
            23 to 30,
            ReminderPlanner.activeSlots(
                remindersEnabled = true, autoEnabled = false, customMinutesOfDay = 23 * 60 + 30
            ).single().let { it.hour to it.minute }
        )
    }

    @Test
    fun quietTimeGuardReadsTheClockInZone() {
        assertTrue(ReminderPlanner.isQuietTime(at(3), zone))
        assertTrue(ReminderPlanner.isQuietTime(at(6, 59), zone))
        assertFalse(ReminderPlanner.isQuietTime(at(7), zone))
        assertFalse(ReminderPlanner.isQuietTime(at(21), zone))
    }

    // ==================== shouldNotify ====================

    @Test
    fun notifiesOnlyBelowTheDailyTarget() {
        assertTrue(ReminderPlanner.shouldNotify(reviewsToday = 0, dailyTarget = 40))
        assertTrue(ReminderPlanner.shouldNotify(reviewsToday = 39, dailyTarget = 40))
        assertFalse(ReminderPlanner.shouldNotify(reviewsToday = 40, dailyTarget = 40))
        assertFalse(ReminderPlanner.shouldNotify(reviewsToday = 41, dailyTarget = 40))
    }

    // ==================== Day boundary ====================

    @Test
    fun startOfDayMatchesTheUtcDayBoundary() {
        assertEquals(todayStart, ReminderPlanner.startOfDayMillis(at(12), zone))
        assertEquals(todayStart, ReminderPlanner.startOfDayMillis(at(23, 59), zone))
    }

    // ==================== Next occurrence (Android alarms) ====================

    @Test
    fun nextOccurrenceIsTodayWhileStillAhead() {
        val slot = ReminderSlot(id = 1, hour = 10, minute = 0, withSound = false)

        assertEquals(at(10), ReminderPlanner.nextOccurrenceMillis(slot, at(9), zone))
    }

    @Test
    fun nextOccurrenceRollsToTomorrowAtTheExactSlotTime() {
        val slot = ReminderSlot(id = 1, hour = 10, minute = 0, withSound = false)

        assertEquals(at(10) + dayMillis, ReminderPlanner.nextOccurrenceMillis(slot, at(10), zone))
    }

    @Test
    fun nextOccurrenceRollsToTomorrowOncePassed() {
        val slot = ReminderSlot(id = 2, hour = 19, minute = 0, withSound = true)

        assertEquals(at(19) + dayMillis, ReminderPlanner.nextOccurrenceMillis(slot, at(22), zone))
    }

    // ==================== Occurrence window (iOS) ====================

    @Test
    fun windowJustAfterMidnightKeepsEveryOccurrence() {
        val occurrences = ReminderPlanner.occurrencesForWindow(
            slots = ReminderPlanner.AUTO_SLOTS,
            nowMillis = todayStart + 1,
            timeZone = zone,
            days = 14,
            skipToday = false
        )

        assertEquals(42, occurrences.size)
        assertEquals(LocalDate(2023, 11, 15), occurrences.first().date)
    }

    @Test
    fun windowPrunesTodayByTimeOfDay() {
        val occurrences = ReminderPlanner.occurrencesForWindow(
            slots = ReminderPlanner.AUTO_SLOTS,
            nowMillis = at(20),
            timeZone = zone,
            days = 14,
            skipToday = false
        )

        // Today only 21:00 is still ahead; 13 full days follow.
        assertEquals(1 + 13 * 3, occurrences.size)
        assertEquals(21, occurrences.first().slot.hour)
        assertEquals(LocalDate(2023, 11, 15), occurrences.first().date)
    }

    @Test
    fun skipTodayDropsOnlyDayZero() {
        val occurrences = ReminderPlanner.occurrencesForWindow(
            slots = ReminderPlanner.AUTO_SLOTS,
            nowMillis = at(9),
            timeZone = zone,
            days = 14,
            skipToday = true
        )

        assertEquals(13 * 3, occurrences.size)
        assertEquals(LocalDate(2023, 11, 16), occurrences.first().date)
    }

    @Test
    fun windowCrossesTheMonthBoundary() {
        // Now = 2023-11-25; a 14-day window must run through 2023-12-08.
        val occurrences = ReminderPlanner.occurrencesForWindow(
            slots = ReminderPlanner.AUTO_SLOTS,
            nowMillis = todayStart + 10 * dayMillis + 1,
            timeZone = zone,
            days = 14,
            skipToday = false
        )

        assertEquals(42, occurrences.size)
        assertEquals(LocalDate(2023, 12, 8), occurrences.last().date)
    }

    // ==================== Cards quoted in the message ====================

    @Test
    fun quotedCountIsWhatIsLeftOfTheDailyTarget() {
        // A big backlog is never quoted in full — only the rest of today's target.
        assertEquals(
            40L,
            ReminderPlanner.cardsToTarget(reviewsToday = 0, dueCount = 312, dailyTarget = 40)
        )
        assertEquals(
            15L,
            ReminderPlanner.cardsToTarget(reviewsToday = 25, dueCount = 312, dailyTarget = 40)
        )
    }

    @Test
    fun quotedCountNeverExceedsWhatIsActuallyDue() {
        assertEquals(
            7L,
            ReminderPlanner.cardsToTarget(reviewsToday = 0, dueCount = 7, dailyTarget = 40)
        )
    }

    @Test
    fun quotedCountBottomsOutAtZeroOnceTheTargetIsMet() {
        assertEquals(
            0L,
            ReminderPlanner.cardsToTarget(reviewsToday = 40, dueCount = 312, dailyTarget = 40)
        )
        assertEquals(
            0L,
            ReminderPlanner.cardsToTarget(reviewsToday = 55, dueCount = 312, dailyTarget = 40)
        )
    }

    // ==================== Message selection ====================

    @Test
    fun untouchedStreakBeatsEverything() {
        assertEquals(
            ReminderMessageKind.StreakAtRisk,
            ReminderPlanner.messageKind(reviewsToday = 0, cardsToStudy = 12, streakDays = 5)
        )
        assertEquals(
            ReminderMessageKind.StreakAtRisk,
            ReminderPlanner.messageKind(reviewsToday = 0, cardsToStudy = 0, streakDays = 1)
        )
    }

    @Test
    fun streakStoryNeedsAStreakAndAnUntouchedDay() {
        // Already studied today: the streak is safe, so tell the due-cards story.
        assertEquals(
            ReminderMessageKind.DueCards,
            ReminderPlanner.messageKind(reviewsToday = 3, cardsToStudy = 12, streakDays = 5)
        )
        // No streak to lose: due cards speak for themselves.
        assertEquals(
            ReminderMessageKind.DueCards,
            ReminderPlanner.messageKind(reviewsToday = 0, cardsToStudy = 12, streakDays = 0)
        )
    }

    @Test
    fun genericWhenThereIsNothingSpecificToSay() {
        assertEquals(
            ReminderMessageKind.Generic,
            ReminderPlanner.messageKind(reviewsToday = 3, cardsToStudy = 0, streakDays = 0)
        )
    }
}
