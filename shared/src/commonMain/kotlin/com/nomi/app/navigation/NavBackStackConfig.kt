package com.nomi.app.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.nomi.app.feature.deck.navigation.deckNavKeys
import com.nomi.app.feature.home.navigation.homeNavKeys
import com.nomi.app.feature.onboarding.navigation.onboardingNavKeys
import com.nomi.app.feature.profile.navigation.profileNavKeys
import com.nomi.app.feature.statistics.navigation.statisticsNavKeys
import com.nomi.app.feature.study.navigation.studyNavKeys
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Saved-state configuration for `rememberNavBackStack`. Non-Android targets can't use
 * reflection, so every [NavKey] subtype must be registered for polymorphic serialization.
 * Each feature registers its own keys; a new feature module adds one line here.
 */
val navSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            homeNavKeys()
            statisticsNavKeys()
            profileNavKeys()
            studyNavKeys()
            deckNavKeys()
            onboardingNavKeys()
        }
    }
}
