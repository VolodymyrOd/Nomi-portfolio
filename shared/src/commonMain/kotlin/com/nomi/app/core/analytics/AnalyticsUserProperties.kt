package com.nomi.app.core.analytics

import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import kotlinx.coroutines.flow.first

/**
 * Publishes the user-scoped dimensions every report is sliced by: which language is being learned,
 * at what level, in which mode, and how much content and streak the learner has accumulated.
 *
 * Refreshed once per app start rather than continuously. GA4 attaches a user property to the
 * events that follow it, so within a session the startup snapshot is what every event carries
 * anyway; re-pushing on each change would cost a database read per keystroke and change nothing in
 * the reports. [refresh] is called again after onboarding, because that is the one moment the
 * profile goes from empty to complete inside a single session.
 *
 * Counts are bucketed by [AnalyticsBuckets] — see the note there on why raw values are useless as
 * report dimensions.
 */
class AnalyticsUserProperties(
    private val analytics: AnalyticsService,
    private val settings: SettingsRepository,
    private val deckRepository: DeckRepository,
    private val statisticsRepository: StatisticsRepository,
    private val authState: AuthState
) : UserPropertiesRefresher {

    override suspend fun refresh() {
        setProfileProperties()
        setContentProperties()
    }

    /** Cheap, synchronous preferences — safe to push before any database work. */
    private fun setProfileProperties() {
        with(analytics) {
            setUserProperty(AnalyticsUserProps.LEARNING_LANGUAGE, settings.learningLanguage.code)
            setUserProperty(AnalyticsUserProps.NATIVE_LANGUAGE, settings.nativeLanguage.code)
            setUserProperty(AnalyticsUserProps.LANGUAGE_LEVEL, settings.level.code)
            setUserProperty(AnalyticsUserProps.LEARNING_MODE, settings.learningMode.analyticsValue())
            setUserProperty(
                AnalyticsUserProps.DAILY_TARGET_BUCKET,
                AnalyticsBuckets.dailyTarget(settings.dailyTarget)
            )
            setUserProperty(
                AnalyticsUserProps.INTERESTS_COUNT,
                AnalyticsBuckets.count(settings.interests.size)
            )
            setUserProperty(AnalyticsUserProps.APP_THEME, settings.theme.value.analyticsValue())
            setUserProperty(AnalyticsUserProps.APP_LANGUAGE, settings.appLanguage.value.code)
            setUserProperty(
                AnalyticsUserProps.REMINDERS_ENABLED,
                settings.remindersEnabled.toString()
            )
            // Only meaningful while reminders are on; "off" keeps the dimension readable instead
            // of reporting a schedule that never fires.
            setUserProperty(
                AnalyticsUserProps.REMINDER_MODE,
                when {
                    !settings.remindersEnabled -> "off"
                    settings.autoRemindersEnabled -> "auto"
                    else -> "custom"
                }
            )
            setUserProperty(
                AnalyticsUserProps.AUTH_METHOD,
                authState.currentUser.value.authMethodValue()
            )
        }
    }

    /** Database-backed totals; runs on the caller's background scope. */
    private suspend fun setContentProperties() {
        val decks = deckRepository.getAllDecks()
        analytics.setUserProperty(
            AnalyticsUserProps.DECK_COUNT_BUCKET,
            AnalyticsBuckets.count(decks.size)
        )
        analytics.setUserProperty(
            AnalyticsUserProps.CARD_COUNT_BUCKET,
            AnalyticsBuckets.count(decks.sumOf { it.totalCards })
        )

        // A 30-day window is all the streak needs, and it keeps this off the year-long log scan
        // the Statistics screen performs.
        val streakDays = statisticsRepository.observeOverallStatistics(activityDays = 30)
            .first()
            .streakDays
        analytics.setUserProperty(
            AnalyticsUserProps.STREAK_BUCKET,
            AnalyticsBuckets.streak(streakDays)
        )
    }
}
