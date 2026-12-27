import FirebaseAppCheck
import FirebaseCore

/// Release-build App Check provider factory. Must be installed before `FirebaseApp.configure()`.
///
/// App Attest asks Apple to vouch for this being a genuine, unmodified build of the app on a real
/// device; Firebase exchanges that assertion for an App Check token. Debug builds install
/// `AppCheckDebugProviderFactory` instead — App Attest is unavailable on the simulator, and the
/// debug token printed to the console has to be registered in the Firebase console.
///
/// The deployment target is iOS 18.2, so `AppAttestProvider` is always available and no
/// `DeviceCheckProvider` fallback is needed. The provider is nil only where App Attest is
/// unsupported (simulator, unsupported hardware); returning nil leaves the app without an App
/// Check token rather than crashing.
final class AppAttestProviderFactory: NSObject, AppCheckProviderFactory {

    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        AppAttestProvider(app: app)
    }
}
