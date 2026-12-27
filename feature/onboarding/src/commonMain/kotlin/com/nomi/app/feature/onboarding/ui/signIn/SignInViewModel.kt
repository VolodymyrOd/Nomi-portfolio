package com.nomi.app.feature.onboarding.ui.signIn

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsErrorType
import com.nomi.app.core.analytics.logAnonymousUpgraded
import com.nomi.app.core.analytics.logLogin
import com.nomi.app.core.analytics.logSignInFailed
import com.nomi.app.core.analytics.logSignUp
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.auth.NomiAuthErrors
import com.nomi.app.core.auth.linkWithAppleSuspend
import com.nomi.app.core.auth.linkWithEmailSuspend
import com.nomi.app.core.auth.linkWithGoogleSuspend
import com.nomi.app.core.auth.signInAnonymouslySuspend
import com.nomi.app.core.auth.signInWithAppleSuspend
import com.nomi.app.core.auth.signInWithEmailSuspend
import com.nomi.app.core.auth.signInWithGoogleSuspend
import com.nomi.app.core.auth.signUpWithEmailSuspend
import com.nomi.app.core.common.KmpLogger
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.resources.Res
import com.nomi.app.resources.error_generic
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

@Immutable
data class SignInUiState(
    /** Drives whether the screen offers the Apple button; true only on iOS. */
    val isAppleSignInAvailable: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface SignInAction {
    data class EmailSubmitted(
        val email: String,
        val password: String,
        val isSignUp: Boolean
    ) : SignInAction

    data object GoogleClicked : SignInAction
    data object AppleClicked : SignInAction
    data object SkipClicked : SignInAction
}

sealed interface SignInEffect {
    data object SignedIn : SignInEffect
}

class SignInViewModel(
    private val authProvider: AuthProvider,
    private val authState: AuthState,
    private val analytics: AnalyticsService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SignInUiState(isAppleSignInAvailable = authProvider.isAppleSignInAvailable())
    )
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SignInEffect>(Channel.BUFFERED)
    val effects: Flow<SignInEffect> = _effects.receiveAsFlow()

    fun onAction(action: SignInAction) {
        when (action) {
            is SignInAction.EmailSubmitted -> signIn(action.email, action.password, action.isSignUp)
            SignInAction.GoogleClicked -> signInWithGoogle()
            SignInAction.AppleClicked -> signInWithApple()
            SignInAction.SkipClicked -> skipSignIn()
        }
    }

    private fun signIn(email: String, password: String, isSignUp: Boolean) =
        launchAuth(METHOD_EMAIL) {
            // check if the user is already signed in anonymously
            val currentUser = authProvider.getCurrentUser()

            if (currentUser != null && currentUser.isAnonymous) {
                // An upgrade in place, not a new account: this is the number that says whether
                // guest-first onboarding ever converts.
                val user = authProvider.linkWithEmailSuspend(email, password)
                analytics.logAnonymousUpgraded(METHOD_EMAIL)
                user
            } else {
                if (isSignUp) {
                    val user = authProvider.signUpWithEmailSuspend(email, password)
                    analytics.logSignUp(METHOD_EMAIL)
                    user
                } else {
                    val user = authProvider.signInWithEmailSuspend(email, password)
                    analytics.logLogin(METHOD_EMAIL)
                    user
                }
            }
        }

    private fun signInWithGoogle() = launchAuth(METHOD_GOOGLE) {
        val currentUser = authProvider.getCurrentUser()

        if (currentUser != null && currentUser.isAnonymous) {
            val user = authProvider.linkWithGoogleSuspend()
            analytics.logAnonymousUpgraded(METHOD_GOOGLE)
            user
        } else {
            val user = authProvider.signInWithGoogleSuspend()
            analytics.logLogin(METHOD_GOOGLE)
            user
        }
    }

    private fun signInWithApple() = launchAuth(METHOD_APPLE) {
        val currentUser = authProvider.getCurrentUser()

        if (currentUser != null && currentUser.isAnonymous) {
            val user = authProvider.linkWithAppleSuspend()
            analytics.logAnonymousUpgraded(METHOD_APPLE)
            user
        } else {
            val user = authProvider.signInWithAppleSuspend()
            analytics.logLogin(METHOD_APPLE)
            user
        }
    }

    private fun skipSignIn() = launchAuth(METHOD_ANONYMOUS) {
        // If the user is already anonymous, just succeed without creating a new anonymous profile
        val currentUser = authProvider.getCurrentUser()
        if (currentUser != null && currentUser.isAnonymous) {
            currentUser
        } else {
            val user = authProvider.signInAnonymouslySuspend()
            analytics.logLogin(METHOD_ANONYMOUS)
            user
        }
    }

    private fun launchAuth(method: String, block: suspend () -> AuthUser) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                runSuspendCatching {
                    block()
                    // linkWith* upgrades the account in place, keeping the same uid, and Firebase's
                    // iOS listener skips same-uid changes — so without this the Profile tab would
                    // still show the guest header right after a successful sign-in.
                    authState.refresh()
                    _effects.send(SignInEffect.SignedIn)
                }.onFailure { e ->
                    if (e.message == NomiAuthErrors.CANCELLED) {
                        // Backing out of the Apple/Google sheet is a normal choice, not an error.
                        KmpLogger.d("launchAuth", "$method cancelled by user")
                    } else {
                        // The exception's own message is shown to the learner but never reported: it is
                        // provider text that can carry the address they typed.
                        analytics.logSignInFailed(method, e.analyticsErrorType())
                        KmpLogger.d("launchAuth", e.message ?: "empty")
                        val message = e.message ?: getString(Res.string.error_generic)
                        _uiState.update { it.copy(errorMessage = message) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private companion object {
        const val METHOD_EMAIL = "email"
        const val METHOD_GOOGLE = "google"
        const val METHOD_APPLE = "apple"
        const val METHOD_ANONYMOUS = "anonymous"
    }
}
