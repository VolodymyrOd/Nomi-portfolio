package com.nomi.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logNotificationOpened
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.domain.review.AppReviewLauncher
import com.nomi.app.core.model.ReminderMessageKind
import com.nomi.app.core.notifications.ReminderNotificationKeys
import com.nomi.app.core.review.PlayAppReviewLauncher
import org.koin.android.ext.android.inject
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

class MainActivity : ComponentActivity() {

    // Bindings that need this Activity: the flavor's auth and generation (Credential Manager shows
    // its account selector from an Activity context), and Play's in-app review sheet. Loaded/unloaded with
    // the Activity so Koin never holds a destroyed one.
    private val activityModule = module {
        includes(Backend.activityModule(this@MainActivity))
        single<AppReviewLauncher> { PlayAppReviewLauncher(this@MainActivity) }
        single { AuthState(get()) }
    }

    // App-scoped, so it resolves without activityModule.
    private val analytics: AnalyticsService by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        loadKoinModules(activityModule)
        reportReminderOpen(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // A reminder tapped while the app is already in the background arrives here, not in
        // onCreate, so both entry points have to report it.
        reportReminderOpen(intent)
    }

    /**
     * Reports the reminder that brought the learner in, if this launch came from one. The extra is
     * removed after reading: the Intent outlives the launch, and a configuration change would
     * otherwise re-deliver it and count the same open again.
     */
    private fun reportReminderOpen(intent: Intent?) {
        val kindName = intent?.getStringExtra(ReminderNotificationKeys.KIND) ?: return
        intent.removeExtra(ReminderNotificationKeys.KIND)
        val kind = ReminderMessageKind.entries.find { it.name == kindName } ?: return
        analytics.logNotificationOpened(kind)
    }

    override fun onDestroy() {
        unloadKoinModules(activityModule)
        super.onDestroy()
    }
}
