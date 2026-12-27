package com.nomi.app.core.auth

import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.nomi.app.core.common.KmpLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/**
 * [AuthProvider] backed directly by the Firebase Android SDK. Google sign-in uses Credential
 * Manager (the current, non-deprecated API) rather than the legacy `GoogleSignInClient`/One Tap.
 *
 * [webClientId] is the "Web client" OAuth client ID from `google-services.json` (auto-generated
 * as the `default_web_client_id` string resource once Google sign-in is enabled in the Firebase
 * console). It is looked up defensively at the [signInWithGoogle] call site so the app keeps
 * building/running before that console configuration exists.
 */
class FirebaseAuthProvider(
    private val context: Context,
    private val scope: CoroutineScope
) : AuthProvider {

    private val auth = Firebase.auth

    override fun getCurrentUser(): AuthUser? = auth.currentUser?.toAuthUser()

    override fun addAuthStateListener(onChanged: (AuthUser?) -> Unit) {
        onChanged(auth.currentUser?.toAuthUser())
        auth.addAuthStateListener { firebaseAuth -> onChanged(firebaseAuth.currentUser?.toAuthUser()) }
    }

    override fun signInWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { it.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user")) }
            .addOnFailureListener(onError)
    }

    override fun signUpWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { it.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user")) }
            .addOnFailureListener(onError)
    }

    override fun signInWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        scope.launch {
            try {
                val firebaseCredential = fetchGoogleCredential()
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                authResult.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user"))
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    override fun signInAnonymously(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        auth.signInAnonymously()
            .addOnSuccessListener { it.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user")) }
            .addOnFailureListener(onError)
    }

    override fun linkWithEmail(email: String, password: String, onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            onError(IllegalStateException("No current user to link"))
            return
        }
        user.linkWithCredential(EmailAuthProvider.getCredential(email, password))
            .addOnSuccessListener { it.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user")) }
            .addOnFailureListener(onError)
    }

    override fun linkWithGoogle(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            onError(IllegalStateException("No current user to link"))
            return
        }
        scope.launch {
            try {
                val firebaseCredential = fetchGoogleCredential()
                val authResult = user.linkWithCredential(firebaseCredential).await()
                authResult.user?.toAuthUser()?.let(onResult) ?: onError(IllegalStateException("No user"))
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    // Sign in with Apple exists to satisfy App Store guideline 4.8, which does not apply here.
    // Offering it on Android would mean a Services ID plus a web redirect flow for no gain, so
    // the button is hidden instead and these are never reached.
    override fun isAppleSignInAvailable(): Boolean = false

    override fun signInWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(UnsupportedOperationException("Sign in with Apple is iOS-only"))

    override fun linkWithApple(onResult: (AuthUser) -> Unit, onError: (Throwable) -> Unit) =
        onError(UnsupportedOperationException("Sign in with Apple is iOS-only"))

    override fun deleteAccount(password: String?, onResult: () -> Unit, onError: (Throwable) -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            onError(IllegalStateException("No current user to delete"))
            return
        }
        scope.launch {
            try {
                // An anonymous session has no credential to prove itself with, so it goes straight
                // to delete; everything else re-authenticates first.
                if (!user.isAnonymous) {
                    user.reauthenticate(reauthCredential(user, password)).await()
                }
                user.delete().await()
                onResult()
            } catch (e: Exception) {
                onError(mapDeleteError(e))
            }
        }
    }

    override fun signOut() = auth.signOut()

    /**
     * The credential to re-authenticate [user] with before deleting it.
     *
     * Chosen from the account's full provider list rather than the single id [AuthUser] reports:
     * an account can carry several, and the one surfacing in the profile header is only the first
     * non-synthetic entry.
     */
    private suspend fun reauthCredential(user: FirebaseUser, password: String?): AuthCredential {
        val providers = user.providerData.map { it.providerId }.filter { it != "firebase" }
        val email = user.email
        return when {
            EmailAuthProvider.PROVIDER_ID in providers && !password.isNullOrBlank() && email != null ->
                EmailAuthProvider.getCredential(email, password)
            GoogleAuthProvider.PROVIDER_ID in providers -> fetchGoogleCredential()
            EmailAuthProvider.PROVIDER_ID in providers ->
                throw IllegalStateException(NomiAuthErrors.REQUIRES_PASSWORD)
            else -> throw UnsupportedOperationException("Can't re-authenticate provider: $providers")
        }
    }

    /**
     * Turns the SDK's failures into sentinels the delete screen can localize. The raw messages are
     * English-only and quote the account's email address, so they are never shown for these cases.
     *
     * `requires-recent-login` is mapped defensively only: re-authentication already ran, so
     * reaching it means the credential was accepted for a different session than the one deleted.
     */
    private fun mapDeleteError(e: Exception): Throwable = when {
        e is NoGoogleAccountException -> e
        e is FirebaseAuthInvalidCredentialsException -> IllegalStateException(NomiAuthErrors.WRONG_PASSWORD)
        e is FirebaseAuthInvalidUserException && e.errorCode == "ERROR_USER_MISMATCH" ->
            IllegalStateException(NomiAuthErrors.WRONG_ACCOUNT)
        e is FirebaseAuthRecentLoginRequiredException -> IllegalStateException(NomiAuthErrors.WRONG_ACCOUNT)
        else -> e
    }

    /**
     * Launches Credential Manager's Google sign-in UI and converts the returned Google ID token
     * into a Firebase [AuthCredential]. Shared by [signInWithGoogle] and [linkWithGoogle], which
     * differ only in whether the credential is signed in with or linked to the current user.
     */
    private suspend fun fetchGoogleCredential(): AuthCredential {
        val webClientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (webClientIdRes == 0) {
            throw IllegalStateException("Google sign-in isn't configured yet (missing default_web_client_id).")
        }
        val webClientId = context.getString(webClientIdRes)
        KmpLogger.d("fetchGoogleCredential", "Using Web Client ID: $webClientId")

        val credentialManager = CredentialManager.create(context)

        // Button-triggered flow (used by both sign-in and linking): GetSignInWithGoogleOption always
        // presents the full account picker. Unlike GetGoogleIdOption, it doesn't throw
        // NoCredentialException when accounts exist, which is what linking an anonymous user needs.
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(generateNonce())
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        try {
            val result = credentialManager.getCredential(context, request)
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            return GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        } catch (e: GetCredentialCancellationException) {
            // Backing out of the account picker is a normal choice. Sign-in never surfaced this
            // (the screen simply stayed put), but the delete flow reports it, so it gets the same
            // sentinel the iOS provider already uses.
            KmpLogger.d("fetchGoogleCredential", "Account picker dismissed")
            throw IllegalStateException(NomiAuthErrors.CANCELLED)
        } catch (e: NoCredentialException) {
            // No Google account is available to Credential Manager. Common causes: no Google account
            // added to the device, outdated Play services, or the app's SHA-1 not registered in
            // Firebase. Surface a clear message instead of the raw platform exception.
            KmpLogger.d("fetchGoogleCredential", "No Google credential available: ${e.message}")
            throw NoGoogleAccountException(e)
        } catch (e: Exception) {
            KmpLogger.d("fetchGoogleCredential", "Credential Manager failed [${e::class.simpleName}]: ${e.message}")
            throw e
        }
    }

    private fun generateNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }
}

/**
 * Thrown when Credential Manager reports no Google credential available (TYPE_NO_CREDENTIAL).
 * Lets the UI show a friendly "no Google account" prompt rather than a raw platform exception.
 */
class NoGoogleAccountException(cause: Throwable) : Exception(
    "No Google account is available. Add a Google account to the device and try again.",
    cause
)

private fun FirebaseUser.toAuthUser(): AuthUser {
    // providerData always contains a synthetic "firebase" entry; skip it to get the real provider.
    val provider = providerData.firstOrNull { it.providerId != "firebase" }
    // Linking a provider (e.g. Google) to an anonymous user does NOT copy that provider's name/
    // photo into the top-level FirebaseUser fields, so fall back to the provider entry for them.
    return AuthUser(
        uid = uid,
        email = email ?: provider?.email,
        displayName = displayName ?: provider?.displayName,
        isAnonymous = isAnonymous,
        providerId = provider?.providerId,
        photoUrl = (photoUrl ?: provider?.photoUrl)?.toString()
    )
}
