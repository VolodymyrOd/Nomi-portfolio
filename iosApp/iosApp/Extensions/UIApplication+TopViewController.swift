import UIKit

extension UIApplication {
    /// The window the app is actually showing.
    ///
    /// `connectedScenes` can hold background and disconnected scenes too, and on iPad a second
    /// window is a normal thing to have open (Split View, Stage Manager), so the foreground-active
    /// one is preferred rather than taking whichever scene happens to come first. The fallbacks
    /// matter: `keyWindow` is nil whenever no window has been made key yet, and returning nil here
    /// means sign-in cannot present at all.
    var activeKeyWindow: UIWindow? {
        let scenes = connectedScenes.compactMap { $0 as? UIWindowScene }
        let foreground = scenes.filter { $0.activationState == .foregroundActive }
        return foreground.compactMap(\.keyWindow).first
            ?? foreground.flatMap(\.windows).first
            ?? scenes.compactMap(\.keyWindow).first
            ?? scenes.flatMap(\.windows).first
    }

    /// The top-most presented view controller, used to present the native Google sign-in UI.
    /// Compose Multiplatform's root is a single view controller wrapping the whole app, so this
    /// walks the `presentedViewController` chain from there.
    func topMostViewController() -> UIViewController? {
        var root = activeKeyWindow?.rootViewController
        while let presented = root?.presentedViewController {
            root = presented
        }
        return root
    }
}
