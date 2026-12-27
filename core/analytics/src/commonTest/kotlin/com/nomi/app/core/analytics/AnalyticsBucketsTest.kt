package com.nomi.app.core.analytics

import com.nomi.app.core.analytics.AnalyticsBuckets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Bucket labels become GA4 dimension values, so they have to stay inside the 36-character limit,
 * cover every input without gaps, and never move once data has been collected against them.
 */
class AnalyticsBucketsTest {

    @Test
    fun countCoversZeroThroughLargeCollections() {
        assertEquals("0", AnalyticsBuckets.count(0))
        assertEquals("0", AnalyticsBuckets.count(-1))
        assertEquals("1-2", AnalyticsBuckets.count(1))
        assertEquals("1-2", AnalyticsBuckets.count(2))
        assertEquals("3-5", AnalyticsBuckets.count(3))
        assertEquals("21-50", AnalyticsBuckets.count(50))
        assertEquals("100+", AnalyticsBuckets.count(101))
    }

    @Test
    fun dailyTargetCoversTheStepperRange() {
        // The stepper is clamped to 10..100 in steps of ten, so every reachable value must land
        // in a bucket rather than falling through to a default.
        (10..100 step 10).forEach { target ->
            assertTrue(
                AnalyticsBuckets.dailyTarget(target).isNotBlank(),
                "daily target $target has no bucket"
            )
        }
        assertEquals("10-20", AnalyticsBuckets.dailyTarget(10))
        assertEquals("81-100", AnalyticsBuckets.dailyTarget(100))
    }

    @Test
    fun streakSeparatesTheThresholdsThePoliciesCareAbout() {
        assertEquals("0", AnalyticsBuckets.streak(0))
        assertEquals("1", AnalyticsBuckets.streak(1))
        // ReviewPromptPolicy asks at streak >= 3, so 3 and 4 must not share a bucket.
        assertEquals("2-3", AnalyticsBuckets.streak(3))
        assertEquals("4-7", AnalyticsBuckets.streak(4))
        assertEquals("90+", AnalyticsBuckets.streak(365))
    }

    @Test
    fun charCountMarksTheUsableWindowsEdges() {
        // The import pipeline rejects under 200 and truncates over 20_000; both edges have to be
        // visible in reports, otherwise a wave of "no_text" failures has no explanation.
        assertEquals("under_min", AnalyticsBuckets.charCount(199))
        assertEquals("200-1k", AnalyticsBuckets.charCount(200))
        assertEquals("10k-20k", AnalyticsBuckets.charCount(20_000))
        assertEquals("over_max", AnalyticsBuckets.charCount(20_001))
    }

    @Test
    fun accuracyHandlesAnEmptyRun() {
        assertEquals("n_a", AnalyticsBuckets.accuracy(correct = 0, total = 0))
        assertEquals("0-24", AnalyticsBuckets.accuracy(correct = 0, total = 10))
        assertEquals("90-100", AnalyticsBuckets.accuracy(correct = 10, total = 10))
        assertEquals("50-74", AnalyticsBuckets.accuracy(correct = 5, total = 10))
    }

    @Test
    fun timeOfDayCoversEveryMinuteOfTheDay() {
        (0 until 24 * 60).forEach { minute ->
            assertTrue(
                AnalyticsBuckets.timeOfDay(minute).isNotBlank(),
                "minute $minute has no bucket"
            )
        }
        assertEquals("night", AnalyticsBuckets.timeOfDay(0))
        assertEquals("evening", AnalyticsBuckets.timeOfDay(17 * 60))
        assertEquals("late_evening", AnalyticsBuckets.timeOfDay(23 * 60 + 59))
    }

    @Test
    fun everyLabelFitsTheGa4ValueLimit() {
        val labels = buildList {
            (0..200).forEach { add(AnalyticsBuckets.count(it)) }
            (10..100).forEach { add(AnalyticsBuckets.dailyTarget(it)) }
            (0..400).forEach { add(AnalyticsBuckets.streak(it)) }
            listOf(0, 199, 500, 3_000, 8_000, 15_000, 30_000).forEach {
                add(AnalyticsBuckets.charCount(it))
            }
            (0 until 24 * 60 step 30).forEach { add(AnalyticsBuckets.timeOfDay(it)) }
        }
        labels.forEach { label ->
            assertTrue(label.length <= 36, "'$label' exceeds the GA4 36-character value limit")
        }
    }
}
