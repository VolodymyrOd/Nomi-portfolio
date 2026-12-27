import Shared
import UserNotifications

/// Reports reminder taps to analytics.
///
/// `ReminderScheduler.ios.kt` stamps each scheduled reminder's `userInfo` with the
/// `ReminderMessageKind` that produced its text; this delegate reads it back when the learner taps
/// one, which is what tells a reminder-driven open apart from any other launch.
///
/// It takes the analytics service from `AppBackend` rather than going through Koin: a tap can
/// cold-start the app, and the delegate must be installed before `MainViewController` has built
/// the graph. Firebase itself is ready as soon as `FirebaseApp.configure()` has run in the
/// AppDelegate.
final class NotificationOpenReporter: NSObject, UNUserNotificationCenterDelegate {

    private let analytics = AppBackend.analytics

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        defer { completionHandler() }

        let userInfo = response.notification.request.content.userInfo
        guard let kindName = userInfo[ReminderNotificationKeys.shared.KIND] as? String else { return }
        analytics.logEvent(
            name: AnalyticsEvents.shared.NOTIFICATION_OPENED,
            params: [AnalyticsParams.shared.MESSAGE_KIND: analyticsValue(of: kindName)]
        )
    }

    /// Mirrors `ReminderMessageKind.analyticsValue()` in `AnalyticsValues.kt`. The enum crosses the
    /// bridge as a name string, and these four spellings are what the GA4 dimension is keyed on.
    private func analyticsValue(of kindName: String) -> String {
        switch kindName {
        case "StreakAtRisk": return "streak_at_risk"
        case "DueCards": return "due_cards"
        case "Generic": return "generic"
        default: return "unknown"
        }
    }
}
