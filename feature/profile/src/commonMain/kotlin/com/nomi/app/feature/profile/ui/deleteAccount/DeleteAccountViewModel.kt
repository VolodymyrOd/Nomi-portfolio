package com.nomi.app.feature.profile.ui.deleteAccount

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsErrorType
import com.nomi.app.core.analytics.authMethodValue
import com.nomi.app.core.analytics.logAccountDeleteFailed
import com.nomi.app.core.analytics.logAccountDeleted
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.auth.NomiAuthErrors
import com.nomi.app.core.auth.deleteAccountSuspend
import com.nomi.app.core.common.KmpLogger
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.gateway.AccountDataWiper
import com.nomi.app.resources.Res
import com.nomi.app.resources.delete_account_error_password_required
import com.nomi.app.resources.delete_account_error_wrong_account
import com.nomi.app.resources.delete_account_error_wrong_password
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
data class DeleteAccountUiState(
    /** Guests are deleted without any credential, so the screen explains that instead of asking. */
    val isGuest: Boolean = false,
    val requiresPassword: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface DeleteAccountAction {
    /** [password] is blank for accounts that re-authenticate through their provider's sheet. */
    data class DeleteConfirmed(val password: String) : DeleteAccountAction
}

sealed interface DeleteAccountEffect {
    data object Deleted : DeleteAccountEffect
}

/**
 * Drives the irreversible account-deletion flow: re-authenticate, delete the Firebase user, then
 * erase everything the account left on this device.
 *
 * Modelled on `SignInViewModel.launchAuth`, and for the same reasons - the failure modes are the
 * platform auth SDK's, reported across the Obj-C boundary on iOS.
 */
class DeleteAccountViewModel(
    private val authProvider: AuthProvider,
    private val authState: AuthState,
    private val dataWiper: AccountDataWiper,
    private val analytics: AnalyticsService
) : ViewModel() {

    private val user = authProvider.getCurrentUser()

    private val _uiState = MutableStateFlow(
        DeleteAccountUiState(
            isGuest = user?.isAnonymous ?: false,
            requiresPassword = user?.isAnonymous != true && user?.providerId == PROVIDER_PASSWORD
        )
    )
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    private val _effects = Channel<DeleteAccountEffect>(Channel.BUFFERED)
    val effects: Flow<DeleteAccountEffect> = _effects.receiveAsFlow()

    fun onAction(action: DeleteAccountAction) {
        when (action) {
            is DeleteAccountAction.DeleteConfirmed -> deleteAccount(action.password)
        }
    }

    private fun deleteAccount(password: String) {
        if (_uiState.value.isLoading) return
        // Read before the delete: afterwards there is no user and this reports "signed_out".
        val method = authState.currentUser.value.authMethodValue()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                runSuspendCatching {
                    authProvider.deleteAccountSuspend(password.takeIf { it.isNotBlank() })
                    // Order is load-bearing: anything before this point can be retried, nothing after
                    // it can be undone, so the local wipe only ever follows a successful remote delete.
                    dataWiper.wipe()
                    // Harmless when the SDK already cleared the session, and it guarantees the state
                    // flow sees null even if a platform listener de-duplicates the transition.
                    authProvider.signOut()
                    authState.refresh()
                    analytics.logAccountDeleted(method)
                    _effects.send(DeleteAccountEffect.Deleted)
                }.onFailure { e ->
                    handleFailure(e, method)
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun handleFailure(e: Throwable, method: String) {
        when (e.message) {
            NomiAuthErrors.CANCELLED ->
                // Backing out of the Apple/Google sheet is a normal choice, not an error.
                KmpLogger.d("deleteAccount", "cancelled by user")

            NomiAuthErrors.REQUIRES_PASSWORD -> {
                // The account carries a password provider the profile header never showed.
                val message = getString(Res.string.delete_account_error_password_required)
                _uiState.update { it.copy(requiresPassword = true, errorMessage = message) }
            }

            NomiAuthErrors.WRONG_PASSWORD ->
                showError(getString(Res.string.delete_account_error_wrong_password))

            NomiAuthErrors.WRONG_ACCOUNT ->
                showError(getString(Res.string.delete_account_error_wrong_account))

            else -> {
                // The exception's own message is shown to the learner but never reported: it is
                // provider text that can carry the address they signed up with.
                analytics.logAccountDeleteFailed(method, e.analyticsErrorType())
                KmpLogger.d("deleteAccount", e.message ?: "empty")
                showError(e.message ?: getString(Res.string.error_generic))
            }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private companion object {
        const val PROVIDER_PASSWORD = "password"
    }
}
