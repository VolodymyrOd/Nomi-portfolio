package com.nomi.app.core.testing

import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthUser

/**
 * A scriptable auth backend. Every operation succeeds with a user derived from its arguments
 * unless [failWith] is set, and each one is recorded in [calls] by name.
 */
@Suppress("TooManyFunctions") // one per contract method
class FakeAuthProvider(
    private var user: AuthUser? = null,
    private val appleSignInAvailable: Boolean = false
) : AuthProvider {
    private val listeners = mutableListOf<(AuthUser?) -> Unit>()

    /** The next operations fail with this instead of signing anyone in. */
    var failWith: Throwable? = null

    val calls = mutableListOf<String>()

    override fun addAuthStateListener(onChanged: (AuthUser?) -> Unit) {
        listeners += onChanged
        onChanged(user)
    }

    override fun getCurrentUser(): AuthUser? = user

    override fun signInWithEmail(
        email: String,
        password: String,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) = complete("signInWithEmail", AuthUser(uid = "email", email = email, providerId = PASSWORD), onResult, onError)

    override fun signUpWithEmail(
        email: String,
        password: String,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) = complete("signUpWithEmail", AuthUser(uid = "new", email = email, providerId = PASSWORD), onResult, onError)

    override fun signInWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        complete("signInWithGoogle", AuthUser(uid = "google", providerId = GOOGLE), onResult, onError)

    override fun signInAnonymously(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        complete("signInAnonymously", AuthUser(uid = "guest", isAnonymous = true), onResult, onError)

    override fun linkWithEmail(
        email: String,
        password: String,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) = complete("linkWithEmail", linked(PASSWORD).copy(email = email), onResult, onError)

    override fun linkWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        complete("linkWithGoogle", linked(GOOGLE), onResult, onError)

    override fun isAppleSignInAvailable(): Boolean = appleSignInAvailable

    override fun signInWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        complete("signInWithApple", AuthUser(uid = "apple", providerId = APPLE), onResult, onError)

    override fun linkWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        complete("linkWithApple", linked(APPLE), onResult, onError)

    override fun deleteAccount(password: String?, onResult: () -> Unit, onError: (Throwable) -> Unit) {
        calls += "deleteAccount"
        val failure = failWith
        if (failure != null) {
            onError(failure)
        } else {
            setUser(null)
            onResult()
        }
    }

    override fun signOut() {
        calls += "signOut"
        setUser(null)
    }

    /** Linking upgrades the guest in place: same uid, no longer anonymous. */
    private fun linked(providerId: String): AuthUser =
        (user ?: AuthUser(uid = "guest")).copy(isAnonymous = false, providerId = providerId)

    private fun complete(
        call: String,
        result: AuthUser,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        calls += call
        val failure = failWith
        if (failure != null) {
            onError(failure)
        } else {
            setUser(result)
            onResult(result)
        }
    }

    private fun setUser(value: AuthUser?) {
        user = value
        listeners.forEach { it(value) }
    }

    private companion object {
        const val PASSWORD = "password"
        const val GOOGLE = "google.com"
        const val APPLE = "apple.com"
    }
}
