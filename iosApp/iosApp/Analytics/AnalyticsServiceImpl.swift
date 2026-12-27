import FirebaseAnalytics
import Shared

/// `AnalyticsService` (from `Shared`) backed directly by the Firebase iOS SDK. Conforms to the
/// Objective-C protocol the Kotlin `AnalyticsService` interface is exported as, so it can be
/// injected into `MainViewController` from Swift — the same arrangement as
/// `FirebaseAuthServiceImpl`. The Kotlin interface is deliberately *not* called `Analytics`, so it
/// cannot be confused here with `FirebaseAnalytics.Analytics`.
///
/// Kotlin's numeric types cross the bridge as `KotlinLong` / `KotlinDouble`, which are `NSNumber`
/// subclasses, so the parameter dictionary can be handed to Firebase untouched.
final class AnalyticsServiceImpl: AnalyticsService {

    func logEvent(name: String, params: [String: Any]) {
        Analytics.logEvent(name, parameters: params)
    }

    func logScreenView(screenName: String, params: [String: Any]) {
        var parameters = params
        parameters[AnalyticsParameterScreenName] = screenName
        Analytics.logEvent(AnalyticsEventScreenView, parameters: parameters)
    }

    func setUserProperty(name: String, value: String?) {
        Analytics.setUserProperty(value, forName: name)
    }
}
