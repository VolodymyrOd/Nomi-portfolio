import AuthenticationServices
import FirebaseAuth
import GoogleSignIn
import Shared
import UIKit

/// Errors are reported as `KotlinRuntimeException`, never as a bare `KotlinThrowable`:
/// `Throwable` is not an `Exception`, so a plain one slips past `catch (e: Exception)` in the
/// shared ViewModels, escapes the coroutine and aborts the process.
///
/// `AuthProvider` (from `Shared`) backed directly by the Firebase iOS SDK. Conforms to the
/// Objective-C protocol the Kotlin `AuthProvider` interface is exported as, so it can be
/// injected into `MainViewController` from Swift. Google sign-in uses the GoogleSignIn-iOS SDK
/// to obtain an ID token, then exchanges it with Firebase Auth.
final class FirebaseAuthServiceImpl: AuthProvider {

    func getCurrentUser() -> AuthUser? {
        Auth.auth().currentUser?.toAuthUser()
    }

    func addAuthStateListener(onChanged: @escaping (AuthUser?) -> Void) {
        // Emit what the SDK already has before subscribing, matching the Android provider: the
        // Keychain restore and the listener's first callback race each other, and that first
        // callback can carry a nil for a session that is about to load.
        onChanged(Auth.auth().currentUser?.toAuthUser())
        // Deliberately the ID-token listener, not addStateDidChangeListener: the latter filters
        // out any change that keeps the same uid, which is exactly what linking a provider onto
        // an anonymous account does. Without this, upgrading a guest never reaches the UI and
        // the Profile tab keeps offering "Sign in" to someone who just signed in.
        Auth.auth().addIDTokenDidChangeListener { _, user in
            onChanged(user?.toAuthUser())
        }
    }

    func signInWithEmail(
        email: String,
        password: String,
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        Auth.auth().signIn(withEmail: email, password: password) { result, error in
            if let error = error {
                onError(KotlinRuntimeException(message: error.localizedDescription))
                return
            }
            guard let user = result?.user else {
                onError(KotlinRuntimeException(message: "No user"))
                return
            }
            onResult(user.toAuthUser())
        }
    }

    func signUpWithEmail(
        email: String,
        password: String,
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        Auth.auth().createUser(withEmail: email, password: password) { result, error in
            if let error = error {
                onError(KotlinRuntimeException(message: error.localizedDescription))
                return
            }
            guard let user = result?.user else {
                onError(KotlinRuntimeException(message: "No user"))
                return
            }
            onResult(user.toAuthUser())
        }
    }

    func signInWithGoogle(
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        fetchGoogleCredential(onError: onError) { credential in
            Auth.auth().signIn(with: credential) { result, error in
                if let error = error {
                    onError(KotlinRuntimeException(message: error.localizedDescription))
                    return
                }
                guard let user = result?.user else {
                    onError(KotlinRuntimeException(message: "No user"))
                    return
                }
                onResult(user.toAuthUser())
            }
        }
    }

    func signInAnonymously(
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        Auth.auth().signInAnonymously { result, error in
            if let error = error {
                onError(KotlinRuntimeException(message: error.localizedDescription))
                return
            }
            guard let user = result?.user else {
                onError(KotlinRuntimeException(message: "No user"))
                return
            }
            onResult(user.toAuthUser())
        }
    }

    func linkWithEmail(
        email: String,
        password: String,
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        guard let user = Auth.auth().currentUser else {
            onError(KotlinRuntimeException(message: "No current user to link"))
            return
        }
        let credential = EmailAuthProvider.credential(withEmail: email, password: password)
        user.link(with: credential) { result, error in
            if let error = error {
                onError(KotlinRuntimeException(message: error.localizedDescription))
                return
            }
            guard let linked = result?.user else {
                onError(KotlinRuntimeException(message: "No user"))
                return
            }
            onResult(linked.toAuthUser())
        }
    }

    func linkWithGoogle(
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        guard let user = Auth.auth().currentUser else {
            onError(KotlinRuntimeException(message: "No current user to link"))
            return
        }
        fetchGoogleCredential(onError: onError) { credential in
            Self.linkOrSignIn(credential, to: user, onError: onError) { onResult($0.toAuthUser()) }
        }
    }

    func isAppleSignInAvailable() -> Bool { true }

    func signInWithApple(
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        fetchAppleCredential(onError: onError) { authorization in
            Auth.auth().signIn(with: authorization.credential) { result, error in
                if let error = error {
                    onError(KotlinRuntimeException(message: error.localizedDescription))
                    return
                }
                guard let user = result?.user else {
                    onError(KotlinRuntimeException(message: "No user"))
                    return
                }
                Self.applyAppleFullName(authorization.fullName, to: user) { onResult($0.toAuthUser()) }
            }
        }
    }

    func linkWithApple(
        onResult: @escaping (AuthUser) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        guard let user = Auth.auth().currentUser else {
            onError(KotlinRuntimeException(message: "No current user to link"))
            return
        }
        fetchAppleCredential(onError: onError) { authorization in
            Self.linkOrSignIn(authorization.credential, to: user, onError: onError) { linked in
                Self.applyAppleFullName(authorization.fullName, to: linked) { onResult($0.toAuthUser()) }
            }
        }
    }

    func deleteAccount(
        password: String?,
        onResult: @escaping () -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        guard let user = Auth.auth().currentUser else {
            onError(KotlinRuntimeException(message: "No current user to delete"))
            return
        }
        // The account's full provider list, not the single id AuthUser reports: an account created
        // with email and later linked to Google carries both, and only one of them can re-authenticate.
        let providers = user.providerData.map(\.providerID).filter { $0 != "firebase" }

        // An anonymous session has no credential to prove itself with, and nothing to revoke.
        if user.isAnonymous {
            Self.finishDelete(user, onResult: onResult, onError: onError)
            return
        }

        if providers.contains("apple.com") {
            // The Apple sheet runs unconditionally, not only when Firebase demands a recent login:
            // the authorization code needed for revocation is single-use and lives minutes, so it
            // can only come from a fresh authorization.
            fetchAppleCredential(onError: onError) { authorization in
                Self.reauthenticate(user, with: authorization.credential, onError: onError) { refreshed in
                    Self.revokeAppleToken(authorization.authorizationCode) {
                        Self.finishDelete(refreshed, onResult: onResult, onError: onError)
                    }
                }
            }
            return
        }

        if providers.contains(GoogleAuthProvider.id) {
            fetchGoogleCredential(onError: onError) { credential in
                Self.reauthenticate(user, with: credential, onError: onError) { refreshed in
                    Self.finishDelete(refreshed, onResult: onResult, onError: onError)
                }
            }
            return
        }

        if providers.contains(EmailAuthProvider.id) {
            guard let email = user.email, let password = password, !password.isEmpty else {
                onError(KotlinRuntimeException(message: NomiAuthErrors.shared.REQUIRES_PASSWORD))
                return
            }
            let credential = EmailAuthProvider.credential(withEmail: email, password: password)
            Self.reauthenticate(user, with: credential, onError: onError) { refreshed in
                Self.finishDelete(refreshed, onResult: onResult, onError: onError)
            }
            return
        }

        onError(KotlinRuntimeException(message: "Can't re-authenticate provider: \(providers)"))
    }

    func signOut() {
        try? Auth.auth().signOut()
    }

    /// Proves the learner still holds the account before it is deleted. Firebase refuses `delete()`
    /// on a stale login, and for an irreversible action the check is wanted regardless.
    private static func reauthenticate(
        _ user: FirebaseAuth.User,
        with credential: AuthCredential,
        onError: @escaping (KotlinThrowable) -> Void,
        onResult: @escaping (FirebaseAuth.User) -> Void
    ) {
        user.reauthenticate(with: credential) { result, error in
            if let error = error {
                onError(KotlinRuntimeException(message: Self.deleteErrorMessage(error)))
                return
            }
            onResult(result?.user ?? user)
        }
    }

    /// Revokes the Apple token, which App Store guideline 5.1.1(v) requires of an app offering
    /// Sign in with Apple when an account is deleted. It is an authenticated Identity Toolkit call,
    /// so it has to run while the session is still valid — strictly before `delete()`.
    ///
    /// A failure never blocks the deletion: the learner asked for the account to be gone, and
    /// leaving them signed into an account they just tried to delete is the worse outcome. It does
    /// fail outright unless the Firebase console's Apple provider carries the Services ID, Team ID,
    /// Key ID and private key, so that configuration is a release prerequisite.
    private static func revokeAppleToken(_ code: String?, completion: @escaping () -> Void) {
        guard let code = code, !code.isEmpty else {
            NSLog("Apple token revocation skipped: no authorization code")
            completion()
            return
        }
        Auth.auth().revokeToken(withAuthorizationCode: code) { error in
            if let error = error {
                NSLog("Apple token revocation failed: \(error.localizedDescription)")
            }
            completion()
        }
    }

    private static func finishDelete(
        _ user: FirebaseAuth.User,
        onResult: @escaping () -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        user.delete { error in
            if let error = error {
                onError(KotlinRuntimeException(message: Self.deleteErrorMessage(error)))
                return
            }
            onResult()
        }
    }

    /// Like `authErrorMessage`, plus the failures only re-authentication can produce. Sentinels
    /// rather than SDK text: those messages are English-only and quote the account's email address.
    private static func deleteErrorMessage(_ error: Error) -> String {
        let nsError = error as NSError
        if nsError.domain == AuthErrors.domain {
            switch nsError.code {
            case AuthErrorCode.wrongPassword.rawValue, AuthErrorCode.invalidCredential.rawValue:
                return NomiAuthErrors.shared.WRONG_PASSWORD
            case AuthErrorCode.userMismatch.rawValue, AuthErrorCode.requiresRecentLogin.rawValue:
                return NomiAuthErrors.shared.WRONG_ACCOUNT
            default:
                break
            }
        }
        return Self.authErrorMessage(error)
    }

    /// Presents the GoogleSignIn-iOS UI and converts the returned ID token into a Firebase
    /// `AuthCredential`. Shared by `signInWithGoogle` and `linkWithGoogle`, which differ only in
    /// whether the credential is signed in with or linked to the current user.
    private func fetchGoogleCredential(
        onError: @escaping (KotlinThrowable) -> Void,
        onCredential: @escaping (AuthCredential) -> Void
    ) {
        guard let presenting = UIApplication.shared.topMostViewController() else {
            onError(KotlinRuntimeException(message: "No presenting view controller"))
            return
        }
        // GoogleSignIn raises an Obj-C exception - an abort, not a catchable error - if it has no
        // client id. AppDelegate sets one from the Firebase options, so this only trips if that
        // ever regresses; failing here turns a crash into a message.
        guard GIDSignIn.sharedInstance.configuration != nil else {
            onError(KotlinRuntimeException(message: "Google sign-in is not configured"))
            return
        }
        GIDSignIn.sharedInstance.signIn(withPresenting: presenting) { signInResult, error in
            if let error = error {
                onError(KotlinRuntimeException(message: Self.authErrorMessage(error)))
                return
            }
            guard let googleUser = signInResult?.user, let idToken = googleUser.idToken?.tokenString else {
                onError(KotlinRuntimeException(message: "No ID token"))
                return
            }
            let credential = GoogleAuthProvider.credential(
                withIDToken: idToken,
                accessToken: googleUser.accessToken.tokenString
            )
            onCredential(credential)
        }
    }

    /// Presents the native Sign in with Apple sheet and converts the result into a Firebase
    /// `AuthCredential`. Shared by `signInWithApple`, `linkWithApple` and `deleteAccount`,
    /// mirroring the Google pair above. The full name comes along because Apple only ever sends it
    /// once, and the authorization code because only deletion has any use for it.
    private func fetchAppleCredential(
        onError: @escaping (KotlinThrowable) -> Void,
        onCredential: @escaping (AppleAuthorization) -> Void
    ) {
        AppleSignInCoordinator.start(
            onCredential: onCredential,
            onError: { onError(KotlinRuntimeException(message: Self.authErrorMessage($0))) }
        )
    }

    /// Apple sends `fullName` only on the first authorization, and Firebase does not copy it onto
    /// the user profile, so it has to be written through explicitly or the Profile tab shows a
    /// nameless account forever. A failure here is cosmetic and must not fail the sign-in.
    private static func applyAppleFullName(
        _ fullName: PersonNameComponents?,
        to user: FirebaseAuth.User,
        completion: @escaping (FirebaseAuth.User) -> Void
    ) {
        let formatted = fullName.map { PersonNameComponentsFormatter.localizedString(from: $0, style: .default) }
        guard
            user.displayName?.isEmpty ?? true,
            let displayName = formatted,
            !displayName.isEmpty
        else {
            completion(user)
            return
        }
        let request = user.createProfileChangeRequest()
        request.displayName = displayName
        request.commitChanges { _ in completion(user) }
    }

    /// Links `credential` to `user`, falling back to signing in with it when it already belongs
    /// to an account.
    ///
    /// Reinstalling the app mints a fresh anonymous account, so a returning learner's Google or
    /// Apple credential is already attached to their real one and the link can never succeed.
    /// Signing in with it is what they meant; the throwaway guest account is simply left behind.
    /// Apple's own retest advice is to delete the app and install again, which walks straight
    /// into this.
    private static func linkOrSignIn(
        _ credential: AuthCredential,
        to user: FirebaseAuth.User,
        onError: @escaping (KotlinThrowable) -> Void,
        onResult: @escaping (FirebaseAuth.User) -> Void
    ) {
        user.link(with: credential) { result, error in
            if let error = error {
                guard let recovery = Self.credentialForAccountInUse(error) else {
                    onError(KotlinRuntimeException(message: Self.authErrorMessage(error)))
                    return
                }
                Auth.auth().signIn(with: recovery) { signInResult, signInError in
                    if let signInError = signInError {
                        onError(KotlinRuntimeException(message: Self.authErrorMessage(signInError)))
                        return
                    }
                    guard let signedIn = signInResult?.user else {
                        onError(KotlinRuntimeException(message: "No user"))
                        return
                    }
                    onResult(signedIn)
                }
                return
            }
            guard let linked = result?.user else {
                onError(KotlinRuntimeException(message: "No user"))
                return
            }
            onResult(linked)
        }
    }

    /// The credential to sign in with when a link failed because it is already in use, or nil if
    /// the failure was something else. Firebase hands back a refreshed credential in `userInfo`;
    /// the original is only a fallback, since Apple's identity tokens are single-use.
    private static func credentialForAccountInUse(_ error: Error) -> AuthCredential? {
        let nsError = error as NSError
        guard
            nsError.domain == AuthErrors.domain,
            nsError.code == AuthErrorCode.credentialAlreadyInUse.rawValue
        else {
            return nil
        }
        return nsError.userInfo[AuthErrors.userInfoUpdatedCredentialKey] as? AuthCredential
    }

    /// Dismissing the system sheet is a normal thing to do, not a failure worth a red banner, so
    /// it is reported with a sentinel the shared ViewModel swallows.
    private static func authErrorMessage(_ error: Error) -> String {
        if let appleError = error as? ASAuthorizationError, appleError.code == .canceled {
            return NomiAuthErrors.shared.CANCELLED
        }
        let nsError = error as NSError
        if nsError.domain == kGIDSignInErrorDomain, nsError.code == GIDSignInError.canceled.rawValue {
            return NomiAuthErrors.shared.CANCELLED
        }
        return error.localizedDescription
    }
}

// Disambiguates from `Shared.User` (the Kotlin domain model), which `Shared` also exports.
private extension FirebaseAuth.User {
    func toAuthUser() -> AuthUser {
        // providerData always contains a synthetic "firebase" entry; skip it to get the real provider.
        let provider = providerData.first(where: { $0.providerID != "firebase" })
        // Linking a provider (e.g. Google) to an anonymous user does NOT copy that provider's name/
        // photo into the top-level FirebaseUser fields, so fall back to the provider entry for them.
        return AuthUser(
            uid: uid,
            email: email ?? provider?.email,
            displayName: displayName ?? provider?.displayName,
            isAnonymous: isAnonymous,
            providerId: provider?.providerID,
            photoUrl: (photoURL ?? provider?.photoURL)?.absoluteString
        )
    }
}
