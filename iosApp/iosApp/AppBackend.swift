import Foundation
import Shared

/// Which backend this build talks to, decided once from what is in the bundle.
///
/// The Firebase project's `GoogleService-Info.plist` is private and not in the repository. When it
/// is absent the app runs as the demo build - the same choice the Android `demo` flavor makes:
/// sign-in stays on the device, decks come from a built-in word list, and nothing is reported.
/// Firebase is never configured, so its SDKs stay dormant even though they are linked.
enum AppBackend {
    static let isDemo: Bool =
        Bundle.main.url(forResource: "GoogleService-Info", withExtension: "plist") == nil

    static func makeAuthProvider() -> AuthProvider {
        isDemo ? DemoAuthProvider() : FirebaseAuthServiceImpl()
    }

    static func makeDeckGenerator() -> DeckGenerator {
        isDemo ? DemoDeckGenerator() : GeminiDeckGeneratorImpl()
    }

    /// Shared, because the notification delegate needs it before the Compose graph exists.
    static let analytics: AnalyticsService =
        isDemo ? NoOpAnalyticsService.shared : AnalyticsServiceImpl()
}
