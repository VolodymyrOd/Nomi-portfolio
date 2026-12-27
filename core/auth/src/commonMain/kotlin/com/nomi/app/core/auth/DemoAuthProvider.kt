package com.nomi.app.core.auth

/**
 * An [AuthProvider] that never leaves the device, for builds made without a Firebase project.
 *
 * The learner starts as a local guest, so the app opens straight onto its content. Email sign-in
 * and sign-up accept any credentials and only relabel that guest; Google and Apple need a real
 * identity provider and report that they are unavailable. Nothing survives a restart except the
 * guest itself, which is recreated.
 */
@Suppress("TooManyFunctions") // one per contract method
class DemoAuthProvider : AuthProvider {
    private var user: AuthUser? = GUEST
    private val listeners = mutableListOf<(AuthUser?) -> Unit>()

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
    ) = onResult(update(emailUser(email)))

    override fun signUpWithEmail(
        email: String,
        password: String,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) = onResult(update(emailUser(email)))

    override fun linkWithEmail(
        email: String,
        password: String,
        onResult: (AuthUser) -> Unit,
        onError: (Throwable) -> Unit
    ) = onResult(update(emailUser(email)))

    override fun signInAnonymously(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onResult(update(GUEST))

    override fun signInWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(unavailable("Google"))

    override fun linkWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(unavailable("Google"))

    override fun isAppleSignInAvailable(): Boolean = false

    override fun signInWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(unavailable("Apple"))

    override fun linkWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(unavailable("Apple"))

    override fun deleteAccount(password: String?, onResult: () -> Unit, onError: (Throwable) -> Unit) {
        update(null)
        onResult()
    }

    override fun signOut() {
        update(null)
    }

    /** The guest, now carrying the address it signed in with: same uid, as a real link would keep. */
    private fun emailUser(email: String) = AuthUser(
        uid = GUEST.uid,
        email = email,
        displayName = email.substringBefore('@'),
        providerId = PASSWORD
    )

    private fun <T : AuthUser?> update(value: T): T {
        user = value
        listeners.forEach { it(value) }
        return value
    }

    private fun unavailable(provider: String) = UnsupportedOperationException(
        "$provider sign-in needs the Firebase build. Use email or continue as a guest."
    )

    private companion object {
        const val PASSWORD = "password"
        val GUEST = AuthUser(uid = "demo-guest", isAnonymous = true)
    }
}
