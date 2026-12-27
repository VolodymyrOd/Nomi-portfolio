package com.nomi.app.core.domain.review

/**
 * Opens the platform's native in-app review sheet (Play In-App Review / StoreKit).
 *
 * The store decides for itself whether anything is shown at all — quotas, a missing Play
 * Store, a TestFlight build — and neither platform reports what the learner did with the
 * sheet. So this returns nothing, and callers must never wait on or branch off an outcome.
 *
 * An interface bound per platform rather than an expect/actual class because the Android
 * flow needs an Activity to present from, which only the entry point has — the same reason
 * [com.nomi.app.core.auth.AuthProvider] is shaped this way.
 */
interface AppReviewLauncher {
    suspend fun requestReview()
}
