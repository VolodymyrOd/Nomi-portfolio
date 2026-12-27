package com.nomi.app.feature.onboarding.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.onboarding.ui.SplashRoute
import com.nomi.app.feature.onboarding.ui.SplashViewModel
import com.nomi.app.feature.onboarding.ui.onboarding.OnboardingRoute
import com.nomi.app.feature.onboarding.ui.onboarding.OnboardingViewModel
import com.nomi.app.feature.onboarding.ui.signIn.SignInRoute
import com.nomi.app.feature.onboarding.ui.signIn.SignInViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass
import org.koin.compose.viewmodel.koinViewModel

@Serializable
data object SplashNavKey : AppNavKey {
    override val screenName: String get() = "splash"
}

@Serializable
data object OnboardingNavKey : AppNavKey {
    override val screenName: String get() = "onboarding"
}

@Serializable
data object SignInNavKey : AppNavKey {
    override val screenName: String get() = "sign_in"
}

fun PolymorphicModuleBuilder<NavKey>.onboardingNavKeys() {
    subclass(SplashNavKey::class)
    subclass(OnboardingNavKey::class)
    subclass(SignInNavKey::class)
}

/**
 * The entry flow replaces the back stack at every step, so its moves are passed in as
 * [resetTo] rather than pushed: there is nothing sensible to go back to from any of them.
 */
fun EntryProviderScope<NavKey>.onboardingEntries(
    resetTo: (AppNavKey) -> Unit,
    onBack: () -> Unit,
    onEnterApp: () -> Unit
) {
    entry<SplashNavKey> {
        SplashRoute(
            viewModel = koinViewModel<SplashViewModel>(),
            onNavigateToOnboarding = { resetTo(OnboardingNavKey) },
            onNavigateToSignIn = { resetTo(SignInNavKey) },
            onNavigateToHome = onEnterApp
        )
    }

    entry<OnboardingNavKey> {
        OnboardingRoute(
            viewModel = koinViewModel<OnboardingViewModel>(),
            onNavigateToHome = onEnterApp
        )
    }

    entry<SignInNavKey> {
        SignInRoute(
            viewModel = koinViewModel<SignInViewModel>(),
            onNavigateBack = onBack,
            onSignInSuccess = onEnterApp
        )
    }
}
