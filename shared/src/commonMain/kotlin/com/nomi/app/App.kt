package com.nomi.app

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nomi.app.core.designsystem.theme.NomiTheme
import com.nomi.app.core.localization.changeAppLanguage
import com.nomi.app.feature.deck.navigation.CreateDeckNavKey
import com.nomi.app.feature.deck.navigation.DeckDetailNavKey
import com.nomi.app.feature.deck.navigation.DeckNavigator
import com.nomi.app.feature.deck.navigation.deckEntries
import com.nomi.app.feature.home.navigation.HomeNavKey
import com.nomi.app.feature.home.navigation.homeEntries
import com.nomi.app.feature.onboarding.navigation.OnboardingNavKey
import com.nomi.app.feature.onboarding.navigation.SignInNavKey
import com.nomi.app.feature.onboarding.navigation.onboardingEntries
import com.nomi.app.feature.profile.navigation.profileEntries
import com.nomi.app.feature.statistics.navigation.statisticsEntries
import com.nomi.app.feature.study.navigation.StudyNavKey
import com.nomi.app.feature.study.navigation.studyEntries
import com.nomi.app.navigation.AppNavigation
import com.nomi.app.navigation.MainTab
import com.nomi.app.navigation.NomiBottomNav
import com.nomi.app.navigation.rememberAppNavigation
import com.nomi.app.navigation.toMainTab
import org.koin.compose.viewmodel.koinViewModel

private const val NAV_ANIM_DURATION_MS = 300

@Composable
fun App(viewModel: AppViewModel = koinViewModel()) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    // Runs during composition (not in a LaunchedEffect) so the platform locale is
    // already switched when key() below rebuilds the tree and re-resolves strings.
    remember(appLanguage) { changeAppLanguage(appLanguage.code) }

    // Saveable per-tab back stacks: survive configuration changes and process death.
    // Hoisted above key() so navigation also survives a language switch.
    val navigation = rememberAppNavigation()

    // key() drops and rebuilds the whole tree when the language changes, forcing
    // every stringResource() to re-resolve against the new locale.
    key(appLanguage) {
        NomiTheme(theme = theme) {
            AppContent(viewModel = viewModel, navigation = navigation)
        }
    }
}

@Composable
private fun AppContent(
    viewModel: AppViewModel,
    navigation: AppNavigation
) {
    // currentRoute is derived from the tabs' NavBackStacks, which are snapshot state, so reading
    // it here makes this effect restart on every navigation - including tab switches, which
    // restore a different stack's top entry rather than pushing.
    LaunchedEffect(navigation.currentRoute) {
        viewModel.onRouteShown(navigation.currentRoute)
    }

    // Also re-runs on a language switch (key(appLanguage) rebuilds this subtree).
    LifecycleResumeEffect(Unit) {
        viewModel.onAppResumed()
        onPauseOrDispose { }
    }

    // The bottom bar is shown only while the visible route belongs to a main tab.
    val currentTab = navigation.currentRoute.toMainTab()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .then(
                    if (currentTab != null) {
                        // Floating bar footprint: 68dp bar + 12dp gap + system nav inset
                        Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = 88.dp)
                    } else Modifier
                )
        ) {
            NavDisplay(
                backStack = navigation.backStack,
                onBack = navigation::goBack,
                // Fill the remaining space so slide transitions have a stable, full-size
                // container to animate within. Without a bounded size the AnimatedContent
                // can't compute slide offsets and the transition appears frozen on iOS.
                modifier = Modifier.weight(1f).fillMaxSize(),
                // Explicit slide + fade specs. The library's iOS default relies on the
                // experimental veilOut/unveilIn APIs, which stall on Compose Multiplatform
                // iOS and make screen changes look frozen. Plain slide + fade animates
                // reliably on both platforms.
                transitionSpec = {
                    (slideInHorizontally(tween(NAV_ANIM_DURATION_MS)) { it } +
                        fadeIn(tween(NAV_ANIM_DURATION_MS))) togetherWith
                        (slideOutHorizontally(tween(NAV_ANIM_DURATION_MS)) { -it / 4 } +
                            fadeOut(tween(NAV_ANIM_DURATION_MS)))
                },
                popTransitionSpec = {
                    (slideInHorizontally(tween(NAV_ANIM_DURATION_MS)) { -it / 4 } +
                        fadeIn(tween(NAV_ANIM_DURATION_MS))) togetherWith
                        (slideOutHorizontally(tween(NAV_ANIM_DURATION_MS)) { it } +
                            fadeOut(tween(NAV_ANIM_DURATION_MS)))
                },
                predictivePopTransitionSpec = {
                    (slideInHorizontally(tween(NAV_ANIM_DURATION_MS)) { -it / 4 } +
                        fadeIn(tween(NAV_ANIM_DURATION_MS))) togetherWith
                        (slideOutHorizontally(tween(NAV_ANIM_DURATION_MS)) { it } +
                            fadeOut(tween(NAV_ANIM_DURATION_MS)))
                },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                entryProvider = entryProvider {
                    homeEntries(
                        onNavigateToDeck = { navigation.navigate(DeckDetailNavKey(it)) },
                        onNavigateToStudy = { navigation.navigate(StudyNavKey(it)) },
                        onNavigateToCreateDeck = { navigation.navigate(CreateDeckNavKey) },
                        // Statistics is a tab, so switch stacks rather than pushing a second
                        // copy of it onto the Home stack.
                        onNavigateToStatistics = {
                            viewModel.onStreakPillTapped()
                            navigation.switchTab(MainTab.Statistics)
                        }
                    )
                    statisticsEntries()
                    studyEntries(onNavigate = navigation::navigate, onBack = navigation::goBack)
                    deckEntries(
                        DeckNavigator(
                            navigate = navigation::navigate,
                            back = navigation::goBack,
                            openStudy = { navigation.navigate(StudyNavKey(it)) },
                            onDeckCreated = { navigation.resetTo(HomeNavKey, DeckDetailNavKey(it)) },
                            onDeckDeleted = { navigation.resetTo(HomeNavKey) },
                            onCreationStarted = viewModel::onDeckCreationStarted
                        )
                    )
                    profileEntries(
                        onNavigate = navigation::navigate,
                        onBack = navigation::goBack,
                        onNavigateToSignIn = { navigation.navigate(SignInNavKey) },
                        onSignedOut = { navigation.resetTo(SignInNavKey) },
                        // Onboarding, not SignIn: the wipe put onboardingCompleted back to
                        // false, and Splash routes on that before it looks at the session -
                        // so this is the state the app is actually in now.
                        onAccountDeleted = { navigation.resetTo(OnboardingNavKey) }
                    )
                    onboardingEntries(
                        resetTo = { navigation.resetTo(it) },
                        onBack = navigation::goBack,
                        onEnterApp = { navigation.resetTo(HomeNavKey) }
                    )
                }
            )
        }

        // Bottom navigation (only show on main tabs)
        if (currentTab != null) {
            NomiBottomNav(
                currentTab = currentTab,
                // Brings the tab's own back stack to the front, state intact; re-selecting
                // the current tab pops it to its root.
                onTabSelected = { navigation.switchTab(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
