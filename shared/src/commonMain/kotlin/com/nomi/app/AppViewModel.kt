package com.nomi.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.UserPropertiesRefresher
import com.nomi.app.core.analytics.logDeckCreationStarted
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.AppLanguage
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.ui.navigation.AppNavKey
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * State and side effects that belong to the app shell rather than to any one screen: the
 * theme and UI language the whole tree is drawn in, screen-view reporting, and keeping study
 * reminders armed.
 */
class AppViewModel(
    private val settings: SettingsRepository,
    private val reminders: ReminderRefresher,
    private val analytics: AnalyticsService,
    userProperties: UserPropertiesRefresher
) : ViewModel() {

    val theme: StateFlow<AppTheme> = settings.theme

    val appLanguage: StateFlow<AppLanguage> = settings.appLanguage

    init {
        // GA4 stamps the current user properties onto every event that follows, so a startup
        // snapshot is what the whole session reports anyway. The UI language is one of those
        // properties, hence the refresh on every switch; onboarding refreshes them itself,
        // since that is the one time the rest of the profile fills in mid-session.
        settings.appLanguage
            .onEach { userProperties.refresh() }
            .launchIn(viewModelScope)
    }

    /**
     * Re-arms study reminders on every cold start and foreground return. The shell also calls
     * this after a language switch, which re-bakes the iOS notification strings in the new
     * language.
     */
    fun onAppResumed() {
        if (settings.onboardingCompleted) {
            viewModelScope.launch { reminders.refresh() }
        }
    }

    /** One screen_view for the whole app, whichever way the route came to the front. */
    fun onRouteShown(route: AppNavKey) {
        analytics.logScreenView(route.screenName, route.analyticsParams)
    }

    /**
     * Distinct from reaching Statistics via the bottom bar: this is the streak itself pulling
     * people in.
     */
    fun onStreakPillTapped() {
        analytics.logEvent(AnalyticsEvents.STREAK_PILL_TAPPED)
    }

    /**
     * Top of the creation funnel: which of the seven sources people actually reach for, and
     * from where, before anything can fail on them.
     */
    fun onDeckCreationStarted(method: DeckCreationMethod, entryPoint: String) {
        analytics.logDeckCreationStarted(method, entryPoint = entryPoint)
    }
}
