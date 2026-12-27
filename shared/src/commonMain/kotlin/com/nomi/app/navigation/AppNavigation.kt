package com.nomi.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.onboarding.navigation.SplashNavKey

/**
 * Multi-back-stack navigation state for the bottom tabs (the Nav3 "multiple back stacks"
 * pattern). Each tab owns its own [NavBackStack], so switching tabs preserves the tab's
 * screens, their ViewModels and their saved UI state — the previous clear-and-rebuild
 * approach destroyed the tab's ViewModel on every switch, re-running its database queries
 * (Home alone re-collects three flows, one scanning a year of review logs) and flashing
 * empty placeholder state on every return.
 *
 * [backStack], the list handed to NavDisplay, is the concatenation of every *live* tab's
 * entries with the current tab's last. Hidden tabs' entries stay in the list, which is
 * what keeps the entry decorators from treating them as popped and clearing their state.
 *
 * Back semantics (matching Android bottom-nav guidelines): back inside a tab pops that
 * tab; back at a non-primary tab's root leaves the tab and returns to the previously
 * shown one; back at the last remaining tab's root exits the app (NavDisplay stops
 * intercepting once [backStack] has a single entry).
 *
 * The full-screen entry flow (Splash → Onboarding / SignIn) lives on the Home tab's
 * stack; those keys are the root of no [MainTab], which is what hides the bottom bar.
 */
class AppNavigation(
    private val homeStack: NavBackStack<NavKey>,
    private val statisticsStack: NavBackStack<NavKey>,
    private val profileStack: NavBackStack<NavKey>,
    /**
     * Names of the tabs whose stacks are alive, in visiting order, current tab last.
     * Kept as one comma-joined saveable String: the primitive survives configuration
     * change and process death on both platforms without a custom Saver.
     */
    private val activeTabsState: MutableState<String>
) {

    private var activeTabs: List<MainTab>
        get() = activeTabsState.value.split(SEPARATOR).map { MainTab.valueOf(it) }
        set(value) {
            activeTabsState.value = value.joinToString(SEPARATOR) { it.name }
        }

    val currentTab: MainTab get() = activeTabs.last()

    /** The flattened stack for NavDisplay: every live tab's entries, current tab's last. */
    val backStack: List<NavKey> get() = activeTabs.flatMap { stackFor(it) }

    val currentRoute: AppNavKey get() = stackFor(currentTab).lastOrNull() as? AppNavKey ?: SplashNavKey

    /** Pushes [route] onto the current tab's stack. */
    fun navigate(route: AppNavKey) {
        stackFor(currentTab).add(route)
    }

    fun goBack() {
        val stack = stackFor(currentTab)
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            // At a tab's root: leave the tab and fall back to the previously shown one.
            // Its stack (still at root) is reset on the next visit via switchTab.
            activeTabs.size > 1 -> activeTabs = activeTabs.dropLast(1)
            // else: root of the last live tab. NavDisplay only intercepts back while the
            // flattened stack has >1 entry, so this branch is unreachable from the system
            // back gesture — reaching it via an in-app back button is a no-op.
        }
    }

    /**
     * Bottom-nav selection. Re-selecting the current tab pops it to its root (the
     * expected affordance on both platforms); selecting a live tab brings it to the
     * front with its state intact; a tab not currently live starts from its root.
     */
    fun switchTab(tab: MainTab) {
        val tabs = activeTabs
        if (tab == currentTab) {
            val stack = stackFor(tab)
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            return
        }
        if (tab in tabs) {
            activeTabs = tabs - tab + tab
        } else {
            // Entries this stack held from a previous life already had their state
            // cleared when they left the flattened backStack; start clean at the root.
            val stack = stackFor(tab)
            stack.clear()
            stack.add(tab.root)
            activeTabs = tabs + tab
        }
    }

    /**
     * Hard reset: the app shows exactly [routes] and every other tab is dropped. For the
     * flows where continuity is wrong — auth transitions (splash routing, sign-in,
     * sign-out) and "deck created/deleted" jumps.
     */
    fun resetTo(vararg routes: AppNavKey) {
        val tab = routes.first().toMainTab() ?: MainTab.Home
        val stack = stackFor(tab)
        stack.clear()
        routes.forEach { stack.add(it) }
        activeTabs = listOf(tab)
    }

    private fun stackFor(tab: MainTab): NavBackStack<NavKey> = when (tab) {
        MainTab.Home -> homeStack
        MainTab.Statistics -> statisticsStack
        MainTab.Profile -> profileStack
    }

    private companion object {
        const val SEPARATOR = ","
    }
}

/**
 * Remembers the app's navigation state. Every piece is individually saveable
 * (three [rememberNavBackStack]s plus one primitive), so the whole structure survives
 * configuration changes and process death without a custom Saver.
 */
@Composable
fun rememberAppNavigation(): AppNavigation {
    val homeStack = rememberNavBackStack(navSavedStateConfiguration, SplashNavKey)
    val statisticsStack = rememberNavBackStack(navSavedStateConfiguration, MainTab.Statistics.root)
    val profileStack = rememberNavBackStack(navSavedStateConfiguration, MainTab.Profile.root)
    val activeTabsState = rememberSaveable { mutableStateOf(MainTab.Home.name) }
    return remember { AppNavigation(homeStack, statisticsStack, profileStack, activeTabsState) }
}
