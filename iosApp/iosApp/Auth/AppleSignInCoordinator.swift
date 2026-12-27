import AuthenticationServices
import CryptoKit
import FirebaseAuth
import UIKit

/// One completed Sign in with Apple authorization.
struct AppleAuthorization {
    let credential: AuthCredential
    /// Apple sends this only on the very first authorization for the app.
    let fullName: PersonNameComponents?
    /// Single-use and short-lived; the only thing that can revoke the Apple token when the account
    /// is deleted. It cannot be cached from sign-in, so deletion runs a fresh authorization to get one.
    let authorizationCode: String?
}

/// Runs one native Sign in with Apple request and hands back a Firebase `AuthCredential`.
///
/// `ASAuthorizationController` holds its delegate and presentation provider weakly, so an
/// instance has to keep itself alive for the duration of the flow — hence `retained`, cleared
/// once the request finishes either way.
final class AppleSignInCoordinator: NSObject {

    /// The one live request. Sign-in is modal, so at most one can ever be in flight.
    private static var retained: AppleSignInCoordinator?

    /// The un-hashed nonce. Firebase re-hashes it and compares against the `nonce` claim in
    /// Apple's identity token, which is what stops a stolen token being replayed.
    private let rawNonce: String
    private let onCredential: (AppleAuthorization) -> Void
    private let onError: (Error) -> Void

    private init(
        rawNonce: String,
        onCredential: @escaping (AppleAuthorization) -> Void,
        onError: @escaping (Error) -> Void
    ) {
        self.rawNonce = rawNonce
        self.onCredential = onCredential
        self.onError = onError
    }

    static func start(
        onCredential: @escaping (AppleAuthorization) -> Void,
        onError: @escaping (Error) -> Void
    ) {
        let rawNonce = randomNonceString()
        let coordinator = AppleSignInCoordinator(
            rawNonce: rawNonce,
            onCredential: onCredential,
            onError: onError
        )
        retained = coordinator

        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.fullName, .email]
        request.nonce = sha256(rawNonce)

        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = coordinator
        controller.presentationContextProvider = coordinator
        controller.performRequests()
    }

    private func finish() {
        Self.retained = nil
    }

    // MARK: - Nonce

    private static func randomNonceString(length: Int = 32) -> String {
        var bytes = [UInt8](repeating: 0, count: length)
        let status = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        guard status == errSecSuccess else {
            // Only reachable if the system CSPRNG fails, which does not happen in practice.
            return UUID().uuidString + UUID().uuidString
        }
        // Apple's identity token carries the nonce as a string claim, so keep it to characters
        // that survive a round trip unchanged.
        let charset = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVXYZabcdefghijklmnopqrstuvwxyz-._")
        return String(bytes.map { charset[Int($0) % charset.count] })
    }

    private static func sha256(_ input: String) -> String {
        SHA256.hash(data: Data(input.utf8))
            .map { String(format: "%02x", $0) }
            .joined()
    }
}

extension AppleSignInCoordinator: ASAuthorizationControllerDelegate {

    func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        defer { finish() }

        guard
            let appleCredential = authorization.credential as? ASAuthorizationAppleIDCredential,
            let tokenData = appleCredential.identityToken,
            let idToken = String(data: tokenData, encoding: .utf8)
        else {
            onError(AppleSignInError.missingIdentityToken)
            return
        }

        let credential = OAuthProvider.appleCredential(
            withIDToken: idToken,
            rawNonce: rawNonce,
            fullName: appleCredential.fullName
        )
        // Apple sends the name only on the very first authorization for this app, so it has to be
        // carried out of here and persisted on the Firebase profile before it is gone for good.
        // The authorization code arrives as raw bytes and is what account deletion revokes with.
        let authorizationCode = appleCredential.authorizationCode
            .flatMap { String(data: $0, encoding: .utf8) }
        onCredential(
            AppleAuthorization(
                credential: credential,
                fullName: appleCredential.fullName,
                authorizationCode: authorizationCode
            )
        )
    }

    func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithError error: Error
    ) {
        defer { finish() }
        onError(error)
    }
}

extension AppleSignInCoordinator: ASAuthorizationControllerPresentationContextProviding {

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        UIApplication.shared.activeKeyWindow ?? ASPresentationAnchor()
    }
}

enum AppleSignInError: LocalizedError {
    case missingIdentityToken

    var errorDescription: String? {
        switch self {
        case .missingIdentityToken:
            return "Apple did not return an identity token"
        }
    }
}
