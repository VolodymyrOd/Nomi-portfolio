package com.nomi.app.core.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps [AuthProvider]'s callback-based auth-state listener into a [StateFlow] for UI
 * consumption. Kept separate from [AuthProvider] so the Swift-implemented protocol never has
 * to deal with Kotlin coroutines/Flow types.
 */
class AuthState(private val provider: AuthProvider) {
    // Seeded synchronously so the very first read never reports a restored session as signed out.
    private val _currentUser = MutableStateFlow(provider.getCurrentUser())
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    init {
        provider.addAuthStateListener { _currentUser.value = it }
    }

    /**
     * Re-reads the session straight from the SDK.
     *
     * Upgrading an anonymous account with `linkWith*` keeps the same uid, and Firebase's iOS
     * state-change listener de-duplicates by uid — so that one transition, the guest becoming a
     * real user, is the one it never reports. Call this after any successful auth operation so
     * the flow does not depend on listener semantics that differ per platform.
     */
    fun refresh() {
        _currentUser.value = provider.getCurrentUser()
    }
}
