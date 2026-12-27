package com.nomi.app.core.review

import com.nomi.app.core.domain.review.AppReviewLauncher
import android.app.Activity
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import com.nomi.app.core.common.KmpLogger

/**
 * Play In-App Review. The sheet is drawn by the Play Store over [activity], and Play alone
 * decides whether it appears: a sideloaded build, an exhausted per-user quota or a device
 * without the Play Store all end as a silent no-op, and the API reports no difference
 * between "shown" and "skipped".
 *
 * Failures are swallowed on purpose — a missing review sheet is never worth interrupting a
 * learner who has just finished a session.
 */
class PlayAppReviewLauncher(private val activity: Activity) : AppReviewLauncher {

    override suspend fun requestReview() {
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            manager.launchReview(activity, manager.requestReview())
        }.onFailure {
            KmpLogger.d(TAG, "In-app review unavailable: ${it.message}")
        }
    }

    private companion object {
        const val TAG = "AppReview"
    }
}
