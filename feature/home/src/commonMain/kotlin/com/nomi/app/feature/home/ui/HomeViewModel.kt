package com.nomi.app.feature.home.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logDeckArchived
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logNotificationPermissionResult
import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.gateway.WidgetRefresher
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import com.nomi.app.core.model.Deck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    // Active (non-archived) decks — the main "Your decks" list.
    val decks: List<Deck> = emptyList(),
    // Archived decks — shown under a collapsible "Archived" section below the active ones.
    val archivedDecks: List<Deck> = emptyList(),
    val cardsToReview: Int = 0,
    val streakDays: Int = 0,
    val reviewsToday: Int = 0,
    val dailyTarget: Int = 40,
    // False until the first DB emission arrives. Without it the initial state is
    // indistinguishable from "user has no decks" and the empty state flashes on every
    // entry to Home.
    val isLoaded: Boolean = false,
    // The one-shot notification permission prompt is still owed to this learner.
    val shouldPromptForNotifications: Boolean = false
)

sealed interface HomeAction {
    data class DeckArchived(val deckId: String) : HomeAction
    data class DeckUnarchived(val deckId: String) : HomeAction
    data object NotificationPromptShown : HomeAction
    data class NotificationPermissionResult(val granted: Boolean) : HomeAction
}

class HomeViewModel(
    private val repository: DeckRepository,
    statisticsRepository: StatisticsRepository,
    private val settings: SettingsRepository,
    widgetRefresher: WidgetRefresher,
    private val reminders: ReminderRefresher,
    dispatchers: DispatcherProvider,
    private val analytics: AnalyticsService
) : ViewModel() {

    init {
        // Home is the app's entry screen, so this doubles as the "app opened" widget
        // refresh — it catches day rollovers the per-review refreshes can't see.
        viewModelScope.launch { widgetRefresher.refresh() }
    }

    // Automatic reminders default to ON, so the first Home visit after onboarding has to ask
    // for permission and arm the schedule; afterwards Settings owns the permission flow.
    private val notificationPromptPending = MutableStateFlow(!settings.notificationPromptShown)

    // The deck figures depend on the learner's current calendar day (words waiting for a
    // second day's Easy are not offered today). Both deck flows read the day when they are
    // subscribed to, and WhileSubscribed below tears the upstream down shortly after Home
    // stops being collected — so returning to Home, including the morning after, resubscribes
    // and picks up the new day.
    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeDecks(),
        repository.observeTotalCardsToReview(),
        statisticsRepository.observeOverallStatistics(activityDays = STREAK_HISTORY_DAYS),
        notificationPromptPending
    ) { decks, cardsToReview, overall, promptPending ->
        // observeDecks() already orders by createdAt DESC; partition preserves that order.
        val (archived, active) = decks.partition { it.isArchived }
        HomeUiState(
            decks = active,
            archivedDecks = archived,
            cardsToReview = cardsToReview,
            streakDays = overall.streakDays,
            reviewsToday = overall.reviewsToday,
            dailyTarget = settings.dailyTarget,
            isLoaded = true,
            shouldPromptForNotifications = promptPending
        )
    }
        // combine's transform runs in the collector's context — for a ViewModel that is
        // Main. Merging the three source flows and allocating UiState on every DB change
        // is kept off the UI thread so it can't stutter the navigation transition into
        // Home, which spins these flows up as the screen enters.
        .flowOn(dispatchers.default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HomeUiState(dailyTarget = settings.dailyTarget)
        )

    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.DeckArchived -> {
                // Separated from the auto-archive the study session reports: one is a deck
                // finished, the other a deck given up on, and they mean opposite things about
                // the content.
                analytics.logDeckArchived(trigger = "swipe")
                viewModelScope.launch { repository.setDeckArchived(action.deckId, archived = true) }
            }

            is HomeAction.DeckUnarchived -> {
                analytics.logEvent(AnalyticsEvents.DECK_UNARCHIVED)
                viewModelScope.launch { repository.setDeckArchived(action.deckId, archived = false) }
            }

            HomeAction.NotificationPromptShown -> {
                settings.notificationPromptShown = true
                notificationPromptPending.value = false
                analytics.logEvent(AnalyticsEvents.NOTIFICATION_PERMISSION_PROMPTED)
            }

            is HomeAction.NotificationPermissionResult -> {
                // Reminders default to ON, so this prompt's grant rate is the ceiling on how
                // many learners the reminder system can ever reach.
                analytics.logNotificationPermissionResult(action.granted)
                if (action.granted) viewModelScope.launch { reminders.refresh() }
            }
        }
    }

    private companion object {
        /** Streak is derived from the review-log window, so give it a year of history. */
        const val STREAK_HISTORY_DAYS = 365
    }
}
