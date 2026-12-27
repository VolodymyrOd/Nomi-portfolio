package com.nomi.app.core.auth

/**
 * Platform-agnostic Firebase Authentication surface. The androidMain implementation calls the
 * Firebase Android SDK directly; on iOS there is no Kotlin actual — a hand-written Swift class
 * conforms to this interface instead (exported as an Objective-C protocol) and is injected from
 * `MainViewController`. Every method uses plain callbacks (not `suspend fun`) so the generated
 * protocol stays trivially implementable from Swift; see [AuthProviderExt] for suspend wrappers
 * used by commonMain call sites.
 *
 * `signInWithGoogle` intentionally takes no token parameter: launching the native Google
 * sign-in UI needs an Activity/UIViewController to present from, which only platform code has,
 * so each implementation owns its full sign-in flow internally and only surfaces the result.
 */
interface AuthProvider {
    /** Registers a listener invoked with the current user immediately and on every auth change. */
    fun addAuthStateListener(onChanged: (AuthUser?) -> Unit)

    /** The currently signed-in user, read synchronously from the SDK's cached session, or null. */
    fun getCurrentUser(): AuthUser?

    fun signInWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)
    fun signUpWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)
    fun signInWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)
    fun signInAnonymously(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)

    /** Links an email/password credential to the current (typically anonymous) user, upgrading it in place. */
    fun linkWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)

    /** Runs the native Google sign-in flow and links the resulting credential to the current user. */
    fun linkWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)

    /**
     * Whether this platform can run Sign in with Apple. True only on iOS: App Store guideline 4.8
     * requires it wherever a third-party login is offered, and Apple's native flow needs no
     * server-side Services ID, so Android keeps Google + email and hides the button.
     */
    fun isAppleSignInAvailable(): Boolean

    fun signInWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)

    /** Runs the native Apple sign-in flow and links the resulting credential to the current user. */
    fun linkWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit)

    /**
     * Permanently deletes the signed-in account.
     *
     * A real (non-anonymous) session is always re-authenticated first: Firebase refuses `delete()`
     * on a stale login, and for an irreversible action the identity check is wanted even when the
     * login happens to be recent. [password] is used only by accounts carrying a `password`
     * provider; Google and Apple accounts re-run their native sheet, so the credential belongs to
     * the platform rather than to commonMain. An anonymous session has nothing to prove and is
     * deleted outright.
     *
     * Reports [NomiAuthErrors.REQUIRES_PASSWORD] when a password is the only way in and none was
     * supplied, [NomiAuthErrors.WRONG_PASSWORD] / [NomiAuthErrors.WRONG_ACCOUNT] for a rejected
     * re-authentication, and [NomiAuthErrors.CANCELLED] when the sheet is dismissed.
     *
     * On iOS an `apple.com` account additionally has its Apple token revoked before the record is
     * removed, which App Store guideline 5.1.1(v) requires of any app offering Sign in with Apple.
     *
     * `onResult` carries no [AuthUser]: once this succeeds there is no user, and the SDK has
     * already cleared the local session.
     */
    fun deleteAccount(password: String?, onResult: () -> Unit, onError: (Throwable) -> Unit)

    fun signOut()
}

/**
 * Sentinel messages platform auth code can report through `onError`.
 *
 * An object rather than a top-level constant so Swift can reach it as `NomiAuthErrors.shared`.
 * Named defensively: FirebaseAuth exports a Swift class called `AuthErrors`, and the iOS
 * implementation imports both modules.
 */
object NomiAuthErrors {
    /** The user dismissed the sign-in sheet. Not a failure: no message, no analytics event. */
    val CANCELLED: String = "auth_cancelled"

    /**
     * The account can only be re-authenticated with a password and none was supplied.
     *
     * A backstop rather than the usual path: the delete screen already reveals the field from
     * `AuthUser.providerId`. But that id is only the first non-synthetic provider, so an account
     * created with email and later linked to Google reports `google.com` while the platform still
     * needs the password — this lets it ask mid-flow.
     */
    val REQUIRES_PASSWORD: String = "auth_requires_password"

    /** The supplied password was rejected. */
    val WRONG_PASSWORD: String = "auth_wrong_password"

    /** Re-authentication succeeded, but against a different account than the one being deleted. */
    val WRONG_ACCOUNT: String = "auth_wrong_account"
}
