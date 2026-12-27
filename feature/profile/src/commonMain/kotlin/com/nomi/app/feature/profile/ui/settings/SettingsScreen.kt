package com.nomi.app.feature.profile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiToast
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.components.ReminderTimePickerDialog
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.notifications.rememberNotificationPermissionRequester
import com.nomi.app.core.ui.components.AppLanguageSwitcher
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.resources.Res
import com.nomi.app.resources.learning_mode_hard
import com.nomi.app.resources.learning_mode_hard_hint
import com.nomi.app.resources.learning_mode_simple
import com.nomi.app.resources.learning_mode_simple_hint
import com.nomi.app.resources.menu_settings
import com.nomi.app.resources.onboarding_step_appearance
import com.nomi.app.resources.onboarding_theme_dark
import com.nomi.app.resources.onboarding_theme_light
import com.nomi.app.resources.onboarding_theme_system
import com.nomi.app.resources.settings_app_language_label
import com.nomi.app.resources.settings_auto_reminders_label
import com.nomi.app.resources.settings_cards_per_day_label
import com.nomi.app.resources.settings_daily_target_label
import com.nomi.app.resources.settings_learning_mode_label
import com.nomi.app.resources.settings_notifications_disabled_hint
import com.nomi.app.resources.settings_reminder_time_label
import com.nomi.app.resources.settings_reset_progress_done
import com.nomi.app.resources.settings_reset_progress_hint
import com.nomi.app.resources.settings_reset_progress_label
import com.nomi.app.resources.settings_section_data
import com.nomi.app.resources.settings_section_general
import com.nomi.app.resources.settings_section_notifications
import com.nomi.app.resources.settings_theme_label
import org.jetbrains.compose.resources.stringResource

/** Stateful entry point: binds [SettingsViewModel] to the stateless [SettingsScreen]. */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val resetDoneMessage = stringResource(Res.string.settings_reset_progress_done)

    val permissionRequester = rememberNotificationPermissionRequester { granted ->
        viewModel.onAction(SettingsAction.NotificationPermissionResult(granted))
    }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.RequestNotificationPermission -> permissionRequester.request()
            SettingsEffect.ProgressReset -> toastMessage = resetDoneMessage
        }
    }

    SettingsScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        toastMessage = toastMessage,
        onToastDismiss = { toastMessage = null }
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    toastMessage: String? = null,
    onToastDismiss: () -> Unit = {}
) {
    var showTimeDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed top bar
            NomiTopBar(
                title = stringResource(Res.string.menu_settings),
                onBackClick = onNavigateBack,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                AppearanceSection(theme = state.theme, onAction = onAction)
                Spacer(modifier = Modifier.height(20.dp))
                GeneralSection(state = state, onAction = onAction)
                Spacer(modifier = Modifier.height(20.dp))
                NotificationsSection(
                    state = state,
                    onAction = onAction,
                    onTimeClick = { showTimeDialog = true }
                )
                Spacer(modifier = Modifier.height(24.dp))
                DataSection(onResetClick = { showResetConfirm = true })
                Spacer(modifier = Modifier.height(30.dp))

                // Attribution footer
                Text(
                    text = "Created by Volodymyr Zakharov",
                    style = MaterialTheme.typography.bodySmall,
                    color = NomiColors.TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        NomiToast(message = toastMessage, onDismiss = onToastDismiss)
    }

    if (showResetConfirm) {
        ResetAllProgressDialog(
            onConfirm = {
                showResetConfirm = false
                onAction(SettingsAction.ResetProgressConfirmed)
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showTimeDialog) {
        ReminderTimePickerDialog(
            title = stringResource(Res.string.settings_reminder_time_label),
            initialMinutesOfDay = state.reminderTimeMinutes,
            onConfirm = { minutes ->
                showTimeDialog = false
                onAction(SettingsAction.ReminderTimePicked(minutes))
            },
            onDismiss = { showTimeDialog = false }
        )
    }
}

@Composable
private fun AppearanceSection(theme: AppTheme, onAction: (SettingsAction) -> Unit) {
    SettingsSectionHeader(stringResource(Res.string.onboarding_step_appearance))

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(Res.string.settings_theme_label),
                style = MaterialTheme.typography.titleSmall,
                color = NomiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val options = listOf(
                    AppTheme.Light to Res.string.onboarding_theme_light,
                    AppTheme.Dark to Res.string.onboarding_theme_dark,
                    AppTheme.System to Res.string.onboarding_theme_system
                )
                options.forEach { (option, label) ->
                    ThemeOption(
                        label = stringResource(label),
                        isSelected = theme == option,
                        onClick = { onAction(SettingsAction.ThemeSelected(option)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneralSection(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    SettingsSectionHeader(stringResource(Res.string.settings_section_general))

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Text(
                    text = stringResource(Res.string.settings_app_language_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = NomiColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppLanguageSwitcher(
                    selected = state.appLanguage,
                    onSelect = { onAction(SettingsAction.AppLanguageSelected(it)) }
                )
            }

            SettingsDivider()
            LearningModeSetting(mode = state.learningMode, onAction = onAction)
            SettingsDivider()
            DailyTargetSetting(dailyTarget = state.dailyTarget, onAction = onAction)
        }
    }
}

@Composable
private fun LearningModeSetting(mode: LearningMode, onAction: (SettingsAction) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Text(
            text = stringResource(Res.string.settings_learning_mode_label),
            style = MaterialTheme.typography.titleSmall,
            color = NomiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeOption(
                label = stringResource(Res.string.learning_mode_simple),
                isSelected = mode == LearningMode.Simple,
                onClick = { onAction(SettingsAction.LearningModeSelected(LearningMode.Simple)) },
                modifier = Modifier.weight(1f)
            )
            ModeOption(
                label = stringResource(Res.string.learning_mode_hard),
                isSelected = mode == LearningMode.Hard,
                onClick = { onAction(SettingsAction.LearningModeSelected(LearningMode.Hard)) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                when (mode) {
                    LearningMode.Simple -> Res.string.learning_mode_simple_hint
                    LearningMode.Hard -> Res.string.learning_mode_hard_hint
                }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = NomiColors.TextSecondary
        )
    }
}

@Composable
private fun DailyTargetSetting(dailyTarget: Int, onAction: (SettingsAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(Res.string.settings_daily_target_label),
                style = MaterialTheme.typography.titleSmall,
                color = NomiColors.TextPrimary
            )
            Text(
                text = stringResource(Res.string.settings_cards_per_day_label),
                style = MaterialTheme.typography.bodySmall,
                color = NomiColors.TextSecondary
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperButton(text = "−", onClick = { onAction(SettingsAction.DailyTargetDecreased) })
            Text(
                text = dailyTarget.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.TextPrimary
            )
            StepperButton(text = "+", onClick = { onAction(SettingsAction.DailyTargetIncreased) })
        }
    }
}

@Composable
private fun NotificationsSection(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onTimeClick: () -> Unit
) {
    SettingsSectionHeader(stringResource(Res.string.settings_section_notifications))

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            // Automatic reminders: fixed 10:00 / 19:00 / 21:00 schedule
            SwitchRow(
                title = stringResource(Res.string.settings_auto_reminders_label),
                checked = state.automaticRemindersOn,
                modifier = Modifier.padding(bottom = 2.dp),
                onCheckedChange = { onAction(SettingsAction.AutomaticRemindersToggled(it)) }
            )

            SettingsDivider()

            // Custom reminder time. Turning it on picks a manual time (auto off),
            // and the time below the title becomes tappable only in that state.
            ReminderTimeRow(
                title = stringResource(Res.string.settings_reminder_time_label),
                time = formatMinutesOfDay(state.reminderTimeMinutes),
                checked = state.customReminderOn,
                onCheckedChange = { onAction(SettingsAction.CustomReminderToggled(it)) },
                onTimeClick = onTimeClick
            )
        }
    }

    if (state.notificationsBlocked) {
        Text(
            text = stringResource(Res.string.settings_notifications_disabled_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NomiColors.TextSecondary,
            modifier = Modifier.padding(start = 2.dp, top = 6.dp)
        )
    }
}

@Composable
private fun DataSection(onResetClick: () -> Unit) {
    SettingsSectionHeader(stringResource(Res.string.settings_section_data))

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        ResetProgressRow(
            title = stringResource(Res.string.settings_reset_progress_label),
            hint = stringResource(Res.string.settings_reset_progress_hint),
            onClick = onResetClick
        )
    }
}

@Preview
@Composable
private fun SettingsScreenLightPreview() {
    NomiPreview {
        SettingsScreen(state = SettingsUiState(reminderTimeMinutes = 1020), onAction = {}, onNavigateBack = {})
    }
}

@Preview
@Composable
private fun SettingsScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        SettingsScreen(
            state = SettingsUiState(
                theme = AppTheme.Dark,
                learningMode = LearningMode.Hard,
                autoReminders = false,
                reminderTimeMinutes = 1020,
                notificationsBlocked = true
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
