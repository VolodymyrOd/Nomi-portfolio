import SwiftUI
import FirebaseAnalytics
import FirebaseAppCheck
import FirebaseCore
import GoogleSignIn
import UserNotifications
import WidgetKit

class AppDelegate: NSObject, UIApplicationDelegate {
    // Held for the app's lifetime: UNUserNotificationCenter keeps its delegate weakly, and a tap
    // can cold-start the app, so this has to be alive from didFinishLaunching onwards.
    private let notificationOpenReporter = NotificationOpenReporter()

    func application(_ application: UIApplication,
                      didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        // Must be set before the system delivers a launch-time notification response, which is
        // why it happens here rather than once the Compose controller exists.
        UNUserNotificationCenter.current().delegate = notificationOpenReporter

        // The demo build has no Firebase project to configure; see AppBackend.
        if !AppBackend.isDemo {
            configureFirebase()
        }
        return true
    }

    private func configureFirebase() {
        // App Check must have its provider installed before Firebase starts, so the first token
        // request from Auth/AI Logic/Functions already carries an attestation.
        #if DEBUG
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(AppAttestProviderFactory())
        #endif
        FirebaseApp.configure()

        // GoogleSignIn only auto-configures from the GIDClientID Info.plist key, and raises an
        // Obj-C exception (an abort, not a Swift error) if it is ever missing. Setting the
        // configuration explicitly from the Firebase options makes the client id come from the
        // same GoogleService-Info.plist that Firebase already validated, so the two can never
        // drift apart and a lost plist key cannot crash the sign-in flow.
        if let clientID = FirebaseApp.app()?.options.clientID {
            GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        }

        // Mirrors NomiApplication on Android: debug runs must not report into the GA4 property
        // that holds real usage. Flip to true (or pass -FIRDebugEnabled) to inspect events in
        // Firebase DebugView while developing.
        #if DEBUG
        Analytics.setAnalyticsCollectionEnabled(false)
        #endif
    }

    // Required for the Google sign-in redirect to return control to the app and complete the
    // pending `GIDSignIn.sharedInstance.signIn(withPresenting:)` flow.
    func application(_ app: UIApplication, open url: URL,
                      options: [UIApplication.OpenURLOptionsKey: Any] = [:]) -> Bool {
        !AppBackend.isDemo && GIDSignIn.sharedInstance.handle(url)
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        // The shared WidgetUpdater writes a fresh snapshot to the App Group defaults
        // while the app is used; leaving the foreground is the moment to make the
        // widget extension re-read it.
        .onChange(of: scenePhase) { phase in
            if phase == .background || phase == .inactive {
                WidgetCenter.shared.reloadAllTimelines()
            }
        }
    }
}