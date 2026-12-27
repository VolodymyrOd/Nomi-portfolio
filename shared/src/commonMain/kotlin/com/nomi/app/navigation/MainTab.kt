package com.nomi.app.navigation

import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.home.navigation.HomeNavKey
import com.nomi.app.feature.profile.navigation.ProfileNavKey
import com.nomi.app.feature.statistics.navigation.StatisticsNavKey

/** The bottom-bar tabs. Each one owns a back stack rooted at [root]. */
enum class MainTab(val root: AppNavKey) {
    Home(HomeNavKey),
    Statistics(StatisticsNavKey),
    Profile(ProfileNavKey)
}

/** The tab this key is the root of, or null for every screen shown without the bottom bar. */
fun AppNavKey.toMainTab(): MainTab? = MainTab.entries.firstOrNull { it.root == this }
