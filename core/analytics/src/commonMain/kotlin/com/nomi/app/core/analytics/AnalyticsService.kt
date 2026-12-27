package com.nomi.app.core.analytics

/**
 * Platform-agnostic product-analytics surface, backed by Firebase Analytics. The androidMain
 * implementation calls the Firebase Android SDK directly; on iOS there is no Kotlin actual — a
 * hand-written Swift class conforms to this interface (exported as an Objective-C protocol) and
 * is injected from `MainViewController`, the same arrangement as [com.nomi.app.core.auth.AuthProvider].
 * The Firebase iOS SDK is linked into the Xcode target, not into the shared framework, which is
 * why there is no `expect`/`actual` here and no multiplatform Firebase wrapper.
 *
 * Every method is fire-and-forget and non-suspending: both SDKs already batch and upload on their
 * own background queues, and a plain signature keeps the generated protocol trivially
 * implementable from Swift.
 *
 * Call sites should not use these methods directly — [AnalyticsEvents] holds the event and
 * parameter names, and the typed helpers in `AnalyticsExt.kt` build the parameter maps.
 */
interface AnalyticsService {

    /**
     * Logs a custom event. [params] values must be `String`, `Long`, `Int`, `Double` or `Boolean`;
     * anything else is coerced to its string form by the platform implementation.
     */
    fun logEvent(name: String, params: Map<String, Any>)

    /**
     * Logs the built-in `screen_view` event. Kept separate from [logEvent] so each platform can use
     * its own SDK's reserved screen-name constants rather than hardcoding them in common code.
     */
    fun logScreenView(screenName: String, params: Map<String, Any>)

    /** Sets a user-scoped property; `null` clears it. GA4 caps values at 36 characters. */
    fun setUserProperty(name: String, value: String?)
}
