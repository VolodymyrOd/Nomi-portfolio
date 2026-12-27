package com.nomi.app.core.analytics

/**
 * Turns raw counts into a small set of stable string labels.
 *
 * GA4 user properties are string-only, and even for event parameters an unbounded number is a poor
 * dimension: "the user has 37 decks" is never a question anyone asks, while "how do people with
 * 11-20 decks behave" is. Bucketing keeps the cardinality low enough for GA4 to use these as
 * report dimensions instead of collapsing them into `(other)`.
 */
object AnalyticsBuckets {

    /** Counts of things the learner owns: decks, cards, interests. */
    fun count(value: Int): String = when {
        value <= 0 -> "0"
        value <= 2 -> "1-2"
        value <= 5 -> "3-5"
        value <= 10 -> "6-10"
        value <= 20 -> "11-20"
        value <= 50 -> "21-50"
        value <= 100 -> "51-100"
        else -> "100+"
    }

    /** Daily target, whose stepper is clamped to 10..100 in ten-unit steps. */
    fun dailyTarget(value: Int): String = when {
        value <= 20 -> "10-20"
        value <= 40 -> "21-40"
        value <= 60 -> "41-60"
        value <= 80 -> "61-80"
        else -> "81-100"
    }

    /** Streak length, cut where the streak-freeze and review-prompt policies care about it. */
    fun streak(days: Int): String = when {
        days <= 0 -> "0"
        days == 1 -> "1"
        days <= 3 -> "2-3"
        days <= 7 -> "4-7"
        days <= 14 -> "8-14"
        days <= 30 -> "15-30"
        days <= 90 -> "31-90"
        else -> "90+"
    }

    /** Extracted source text length, against the pipeline's own 200..20_000 usable window. */
    fun charCount(chars: Int): String = when {
        chars < 200 -> "under_min"
        chars <= 1_000 -> "200-1k"
        chars <= 5_000 -> "1k-5k"
        chars <= 10_000 -> "5k-10k"
        chars <= 20_000 -> "10k-20k"
        else -> "over_max"
    }

    /** Share of correct answers, as a percentage band. */
    fun accuracy(correct: Int, total: Int): String {
        if (total <= 0) return "n_a"
        return when (correct * 100 / total) {
            in 0..24 -> "0-24"
            in 25..49 -> "25-49"
            in 50..74 -> "50-74"
            in 75..89 -> "75-89"
            else -> "90-100"
        }
    }

    /** Minute-of-day reminder time, grouped into the parts of the day a person would name. */
    fun timeOfDay(minutesOfDay: Int): String = when (minutesOfDay / 60) {
        in 0..5 -> "night"
        in 6..8 -> "early_morning"
        in 9..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..20 -> "evening"
        else -> "late_evening"
    }
}
