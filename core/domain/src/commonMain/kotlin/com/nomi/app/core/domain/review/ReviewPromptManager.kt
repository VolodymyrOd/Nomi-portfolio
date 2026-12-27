package com.nomi.app.core.domain.review

import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.review.ReviewPromptPolicy
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Persistence side of [ReviewPromptPolicy]: counts the learner's high points and, when the
 * rules allow one, opens the store's review sheet.
 *
 * [onSuccess] is the only entry point — call it at each genuine success moment. Calling it
 * twice for the same moment is harmless: the second call only bumps the counter, because
 * the ask recorded by the first already closes the day gap.
 */
class ReviewPromptManager(
    private val settings: SettingsRepository,
    private val launcher: AppReviewLauncher,
    private val analytics: AnalyticsService
) {

    /**
     * Records one success moment and asks for a review if [ReviewPromptPolicy] allows it.
     * [streakDays] is the streak the moment happened under; a shorter one just counts
     * towards the next opportunity.
     */
    suspend fun onSuccess(
        streakDays: Int,
        now: Long = currentTimeMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ) {
        val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(timeZone).date
        val successCount = settings.reviewSuccessCount + 1
        settings.reviewSuccessCount = successCount

        val shouldAsk = ReviewPromptPolicy.shouldAsk(
            streakDays = streakDays,
            successCount = successCount,
            askCount = settings.reviewAskCount,
            lastAskedEpochDay = settings.reviewLastAskedEpochDay,
            today = today
        )
        if (!shouldAsk) return

        // Written before launching, never after: the sheet reports no outcome and can fail
        // silently, and an ask left unrecorded would be retried at the very next success —
        // exactly the nagging the day gap exists to prevent.
        settings.reviewLastAskedEpochDay = today.toEpochDays()
        settings.reviewAskCount += 1
        // Only that the sheet was requested: neither store reports whether it was shown or
        // what the learner did, so there is no acceptance event to pair this with.
        analytics.logEvent(AnalyticsEvents.REVIEW_PROMPT_SHOWN)
        launcher.requestReview()
    }
}
