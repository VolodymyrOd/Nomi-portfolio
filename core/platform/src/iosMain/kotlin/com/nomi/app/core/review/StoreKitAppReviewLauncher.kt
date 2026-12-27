package com.nomi.app.core.review

import com.nomi.app.core.domain.review.AppReviewLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

/**
 * StoreKit's review sheet. iOS caps it at three prompts per year per user and shows nothing
 * at all in TestFlight builds, so a request that visibly does nothing is expected here
 * rather than a bug.
 *
 * The request must name the foreground scene and must run on the main thread; with no
 * active scene — the app is already on its way to the background — it is simply dropped.
 */
class StoreKitAppReviewLauncher : AppReviewLauncher {

    override suspend fun requestReview() {
        withContext(Dispatchers.Main) {
            val scene = UIApplication.sharedApplication.connectedScenes
                .filterIsInstance<UIWindowScene>()
                .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
                ?: return@withContext
            SKStoreReviewController.requestReviewInScene(scene)
        }
    }
}
