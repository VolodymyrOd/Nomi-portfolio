package com.nomi.app.core.widget

import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.localization.changeAppLanguage
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_streak_label
import com.nomi.app.resources.widget_due_today
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatformTools

/**
 * Home-screen widget: cards due today and the current streak, tapping opens the app.
 * Runs in the app process, so it reads fresh numbers straight from the repositories
 * via Koin; [WidgetUpdater] asks Glance to re-render after every review and app open,
 * and the provider's updatePeriodMillis keeps it from going stale overnight.
 */
class NomiGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Koin is started in NomiApplication.onCreate, which precedes any render in
        // this process; the null-check guards exotic cases like restricted profiles.
        val koin = KoinPlatformTools.defaultContext().getOrNull()
        val snapshot = koin?.get<WidgetSnapshotProvider>()?.snapshot() ?: WidgetSnapshot()
        // A cold widget process still has the system locale; restore the in-app
        // language before resolving strings (same dance as ReminderWorker).
        koin?.get<SettingsRepository>()?.let { changeAppLanguage(it.appLanguage.value.code) }
        val dueLabel = getString(Res.string.widget_due_today)
        val streakLabel = getString(Res.string.home_streak_label)

        provideContent {
            WidgetContent(snapshot, dueLabel, streakLabel)
        }
    }
}

@androidx.compose.runtime.Composable
private fun WidgetContent(
    snapshot: WidgetSnapshot,
    dueLabel: String,
    streakLabel: String
) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .let { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) it.cornerRadius(20.dp) else it }
            // ComponentName's first argument is the *package* (applicationId,
            // com.nomi.app.learning), not the source package of the class
            // (com.nomi.app) - taking it from the context also keeps debug/CI
            // variants working if an applicationIdSuffix is ever added.
            .clickable(actionStartActivity(ComponentName(LocalContext.current.packageName, MAIN_ACTIVITY)))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetStat(
            value = snapshot.dueToday.toString(),
            label = dueLabel,
            valueColor = ColorProvider(Color(0xFF4D7CFE)),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(12.dp))
        WidgetStat(
            value = "${snapshot.streakDays} 🔥",
            label = streakLabel,
            valueColor = ColorProvider(Color(0xFFFF9F0A)),
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

@androidx.compose.runtime.Composable
private fun WidgetStat(
    value: String,
    label: String,
    valueColor: ColorProvider,
    modifier: GlanceModifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = valueColor)
        )
        Text(
            text = label,
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
        )
    }
}

/** Fully-qualified name of the launcher activity; androidApp isn't visible from here. */
private const val MAIN_ACTIVITY = "com.nomi.app.MainActivity"

/** Manifest entry point; declared in the androidApp manifest. */
class NomiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NomiGlanceWidget()
}
