package com.nomi.app.navigation

import com.nomi.app.core.analytics.AnalyticsParams
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.deck.navigation.AddCardNavKey
import com.nomi.app.feature.deck.navigation.CreateDeckNavKey
import com.nomi.app.feature.deck.navigation.CreateDeckSourceNavKey
import com.nomi.app.feature.deck.navigation.DeckDetailNavKey
import com.nomi.app.feature.deck.navigation.EditCardNavKey
import com.nomi.app.feature.deck.navigation.EditDeckNavKey
import com.nomi.app.feature.deck.navigation.GenerateCardsNavKey
import com.nomi.app.feature.home.navigation.HomeNavKey
import com.nomi.app.feature.onboarding.navigation.OnboardingNavKey
import com.nomi.app.feature.onboarding.navigation.SignInNavKey
import com.nomi.app.feature.onboarding.navigation.SplashNavKey
import com.nomi.app.feature.profile.navigation.DeleteAccountNavKey
import com.nomi.app.feature.profile.navigation.PrivacyNavKey
import com.nomi.app.feature.profile.navigation.ProfileNavKey
import com.nomi.app.feature.profile.navigation.SettingsNavKey
import com.nomi.app.feature.profile.navigation.UserGuideNavKey
import com.nomi.app.feature.statistics.navigation.StatisticsNavKey
import com.nomi.app.feature.study.navigation.PracticeNavKey
import com.nomi.app.feature.study.navigation.StudyNavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards the `screen_view` dimension. [AppNavKey] already forces a new key to name its screen,
 * but nothing stops two keys in different feature modules from choosing the *same* name, or an
 * id from leaking into the parameters - both of which silently corrupt months of collected data.
 * Only the app shell sees every feature, so this is the one place the check can live.
 */
class NavKeyAnalyticsTest {

    // Every route, with arguments that would expose an id if one were ever included.
    private val allRoutes = listOf<AppNavKey>(
        HomeNavKey,
        StatisticsNavKey,
        ProfileNavKey,
        StudyNavKey(deckId = null),
        StudyNavKey(deckId = "deck-42"),
        PracticeNavKey(deckId = "deck-42", mode = PracticeMode.Quiz),
        DeckDetailNavKey(deckId = "deck-42"),
        CreateDeckNavKey,
        CreateDeckSourceNavKey(method = DeckCreationMethod.AI),
        AddCardNavKey(deckId = "deck-42"),
        GenerateCardsNavKey(deckId = "deck-42", method = DeckCreationMethod.YouTube),
        EditCardNavKey(deckId = "deck-42", cardId = "card-7"),
        EditDeckNavKey(deckId = "deck-42"),
        SplashNavKey,
        OnboardingNavKey,
        SignInNavKey,
        SettingsNavKey,
        UserGuideNavKey,
        PrivacyNavKey,
        DeleteAccountNavKey
    )

    @Test
    fun everyRouteHasANonBlankScreenName() {
        allRoutes.forEach { route ->
            assertTrue(
                route.screenName.isNotBlank(),
                "$route has a blank analytics screen name"
            )
        }
    }

    @Test
    fun screenNamesFollowGa4Constraints() {
        allRoutes.forEach { route ->
            val name = route.screenName
            assertTrue(name.length <= 40, "$name exceeds the GA4 40-character limit")
            assertTrue(
                name.all { it.isLowerCase() || it == '_' },
                "$name is not lower snake_case"
            )
        }
    }

    @Test
    fun distinctRoutesGetDistinctScreenNames() {
        // Study(null) and Study("id") are the same screen, so compare by route type.
        val namesByType = allRoutes
            .distinctBy { it::class }
            .groupBy({ it.screenName }, { it::class.simpleName })
        val collisions = namesByType.filterValues { it.size > 1 }
        assertEquals(emptyMap(), collisions, "two routes share one screen name")
    }

    @Test
    fun noRouteLeaksContentIdentifiers() {
        allRoutes.forEach { route ->
            route.analyticsParams.forEach { (key, value) ->
                val text = value.toString()
                assertTrue(
                    "deck-42" !in text && "card-7" !in text,
                    "$route leaks a content id through '$key'"
                )
            }
        }
    }

    @Test
    fun studyScopeDistinguishesAllDecksFromOne() {
        assertEquals(
            AnalyticsParams.SCOPE_ALL,
            StudyNavKey(deckId = null).analyticsParams[AnalyticsParams.DECK_SCOPE]
        )
        assertEquals(
            AnalyticsParams.SCOPE_SINGLE,
            StudyNavKey(deckId = "deck-42").analyticsParams[AnalyticsParams.DECK_SCOPE]
        )
    }
}
