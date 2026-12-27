package com.nomi.app.feature.profile.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.profile.ui.PrivacyScreen
import com.nomi.app.feature.profile.ui.ProfileRoute
import com.nomi.app.feature.profile.ui.ProfileViewModel
import com.nomi.app.feature.profile.ui.UserGuideScreen
import com.nomi.app.feature.profile.ui.deleteAccount.DeleteAccountRoute
import com.nomi.app.feature.profile.ui.deleteAccount.DeleteAccountViewModel
import com.nomi.app.feature.profile.ui.settings.SettingsRoute
import com.nomi.app.feature.profile.ui.settings.SettingsViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass
import org.koin.compose.viewmodel.koinViewModel

@Serializable
data object ProfileNavKey : AppNavKey {
    override val screenName: String get() = "profile"
}

@Serializable
data object SettingsNavKey : AppNavKey {
    override val screenName: String get() = "settings"
}

@Serializable
data object UserGuideNavKey : AppNavKey {
    override val screenName: String get() = "user_guide"
}

@Serializable
data object PrivacyNavKey : AppNavKey {
    override val screenName: String get() = "privacy"
}

@Serializable
data object DeleteAccountNavKey : AppNavKey {
    override val screenName: String get() = "delete_account"
}

fun PolymorphicModuleBuilder<NavKey>.profileNavKeys() {
    subclass(ProfileNavKey::class)
    subclass(SettingsNavKey::class)
    subclass(UserGuideNavKey::class)
    subclass(PrivacyNavKey::class)
    subclass(DeleteAccountNavKey::class)
}

fun EntryProviderScope<NavKey>.profileEntries(
    onNavigate: (AppNavKey) -> Unit,
    onBack: () -> Unit,
    /** Pushed rather than reset, so a guest can back out of sign-in to Profile. */
    onNavigateToSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    entry<ProfileNavKey> {
        ProfileRoute(
            viewModel = koinViewModel<ProfileViewModel>(),
            onNavigateToSettings = { onNavigate(SettingsNavKey) },
            onNavigateToUserGuide = { onNavigate(UserGuideNavKey) },
            onNavigateToPrivacy = { onNavigate(PrivacyNavKey) },
            onNavigateToSignIn = onNavigateToSignIn,
            onSignedOut = onSignedOut,
            onNavigateToDeleteAccount = { onNavigate(DeleteAccountNavKey) }
        )
    }

    entry<SettingsNavKey> {
        SettingsRoute(viewModel = koinViewModel<SettingsViewModel>(), onNavigateBack = onBack)
    }

    entry<UserGuideNavKey> { UserGuideScreen(onNavigateBack = onBack) }

    entry<PrivacyNavKey> { PrivacyScreen(onNavigateBack = onBack) }

    entry<DeleteAccountNavKey> {
        DeleteAccountRoute(
            viewModel = koinViewModel<DeleteAccountViewModel>(),
            onNavigateBack = onBack,
            onDeleted = onAccountDeleted
        )
    }
}
