package com.nomi.app.feature.onboarding.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.domain.repository.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Decides where a starting app goes: onboarding, sign-in or Home. Firebase persists auth
 * sessions (including anonymous ones from "Skip") locally, so a returning guest lands straight
 * on Home instead of being asked to sign in again.
 */
class SplashViewModel(
    private val settings: SettingsRepository,
    private val authState: AuthState
) : ViewModel() {

    enum class Destination { Onboarding, SignIn, Home }

    private val _destination = Channel<Destination>(Channel.BUFFERED)
    val destination: Flow<Destination> = _destination.receiveAsFlow()

    init {
        viewModelScope.launch {
            delay(LOGO_DURATION_MS)
            // Firebase restores the session from the Keychain asynchronously, so a null here can
            // still mean "not loaded yet" rather than "signed out". Give it a bounded grace period
            // before sending someone who is already signed in back to the sign-in screen. Only a
            // genuinely signed-out user waits it out, and onboarding leaves everyone at least
            // anonymous, so that is the rare case.
            val user = authState.currentUser.value
                ?: withTimeoutOrNull(AUTH_RESTORE_GRACE_MS) {
                    authState.currentUser.filterNotNull().first()
                }
            _destination.send(
                when {
                    !settings.onboardingCompleted -> Destination.Onboarding
                    user == null -> Destination.SignIn
                    else -> Destination.Home
                }
            )
        }
    }

    private companion object {
        const val LOGO_DURATION_MS = 2000L

        /** How long the splash waits for Firebase to finish restoring a persisted session. */
        const val AUTH_RESTORE_GRACE_MS = 1500L
    }
}
