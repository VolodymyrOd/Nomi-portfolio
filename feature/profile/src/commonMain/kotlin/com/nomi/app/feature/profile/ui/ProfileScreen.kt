package com.nomi.app.feature.profile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.appinfo.AppInfo
import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.common.buildHelpMailtoUri
import com.nomi.app.core.designsystem.components.ComingSoonDialog
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.components.AboutDialog
import com.nomi.app.core.ui.components.LanguagePickerDialog
import com.nomi.app.core.ui.components.LevelPickerDialog
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.dialog_title_learning_language
import com.nomi.app.resources.dialog_title_native_language
import com.nomi.app.resources.menu_about
import com.nomi.app.resources.menu_delete_account
import com.nomi.app.resources.menu_get_help
import com.nomi.app.resources.menu_privacy
import com.nomi.app.resources.menu_settings
import com.nomi.app.resources.menu_sign_out
import com.nomi.app.resources.menu_usage_guide
import com.nomi.app.resources.profile_level_value_format
import com.nomi.app.resources.profile_my_level_label
import com.nomi.app.resources.profile_title
import org.jetbrains.compose.resources.stringResource

/**
 * Profile screen with user settings and language preferences.
 *
 * Renders two variants of the account header depending on the Firebase session:
 * a signed-in user sees their real account data plus a "Sign out" row, while a
 * guest (anonymous or no session) sees placeholder skeletons with a sign-in button
 * and no sign-out row.
 */
@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToUserGuide: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    onNavigateToDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ProfileEffect.SignedOut -> onSignedOut()
        }
    }
    ProfileScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToUserGuide = onNavigateToUserGuide,
        onNavigateToPrivacy = onNavigateToPrivacy,
        onNavigateToSignIn = onNavigateToSignIn,
        onNavigateToDeleteAccount = onNavigateToDeleteAccount,
        modifier = modifier
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onAction: (ProfileAction) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToUserGuide: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val signedInUser = state.signedInUser
    val uriHandler = LocalUriHandler.current

    var editingLanguage by remember { mutableStateOf<ProfileLanguageTarget?>(null) }
    var editingLevel by remember { mutableStateOf(false) }
    var showComingSoon by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed header: stays pinned while the content below scrolls.
        Text(
            text = stringResource(Res.string.profile_title),
            style = MaterialTheme.typography.headlineLarge,
            color = NomiColors.TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp, bottom = 20.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Centered avatar and info
            if (signedInUser != null) {
                SignedInHeader(user = signedInUser)
            } else {
                GuestHeader(onSignInClick = onNavigateToSignIn)
            }

            Spacer(modifier = Modifier.height(24.dp))

            NomiCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    LanguageRow(
                        icon = state.nativeLanguage.flag,
                        iconBg = NomiColors.AccentBlueBg,
                        label = stringResource(Res.string.dialog_title_native_language),
                        value = state.nativeLanguage.endonym,
                        onClick = { editingLanguage = ProfileLanguageTarget.Native }
                    )
                    LanguageRow(
                        icon = state.learningLanguage.flag,
                        iconBg = NomiColors.AccentBlueBg,
                        label = stringResource(Res.string.dialog_title_learning_language),
                        value = state.learningLanguage.endonym,
                        onClick = { editingLanguage = ProfileLanguageTarget.Learning }
                    )
                    LanguageRow(
                        icon = "🎓",
                        iconBg = NomiColors.AccentBlueBg,
                        label = stringResource(Res.string.profile_my_level_label),
                        value = stringResource(
                            Res.string.profile_level_value_format,
                            state.level.code,
                            state.level.localizedDisplayName()
                        ),
                        onClick = { editingLevel = true },
                        showDivider = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            NomiCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    MenuRow(
                        icon = "⚙️",
                        iconBg = NomiColors.AccentYellow.copy(alpha = 0.3f),
                        title = stringResource(Res.string.menu_settings),
                        onClick = onNavigateToSettings
                    )
                    MenuRow(
                        icon = "📖",
                        iconBg = NomiColors.AccentYellow.copy(alpha = 0.3f),
                        title = stringResource(Res.string.menu_usage_guide),
                        onClick = onNavigateToUserGuide
                    )
                    MenuRow(
                        icon = "💬",
                        iconBg = NomiColors.AccentYellow.copy(alpha = 0.3f),
                        title = stringResource(Res.string.menu_get_help),
                        onClick = {
                            onAction(ProfileAction.HelpRequested)
                            uriHandler.openUri(buildHelpMailtoUri())
                        }
                    )
                    MenuRow(
                        icon = "🔒",
                        iconBg = NomiColors.AccentYellow.copy(alpha = 0.3f),
                        title = stringResource(Res.string.menu_privacy),
                        onClick = onNavigateToPrivacy
                    )
                    MenuRow(
                        icon = "ℹ️",
                        iconBg = NomiColors.AccentYellow.copy(alpha = 0.3f),
                        title = stringResource(Res.string.menu_about),
                        onClick = {
                            onAction(ProfileAction.AboutOpened)
                            showAboutDialog = true
                        },
                        showDivider = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Destructive actions. The card shows for any session, guest ones included: "Skip"
            // during onboarding still mints a Firebase account, and someone who never signed up
            // must still be able to delete it (App Store guideline 5.1.1(v)). Sign out stays
            // limited to real accounts — signing a guest out only strands them.
            if (state.user != null) {
                NomiCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        if (signedInUser != null) {
                            MenuRow(
                                icon = "🚪",
                                iconBg = NomiColors.ErrorBg,
                                title = stringResource(Res.string.menu_sign_out),
                                onClick = { showSignOutDialog = true },
                            )
                        }
                        MenuRow(
                            icon = "🗑️",
                            iconBg = NomiColors.ErrorBg,
                            title = stringResource(Res.string.menu_delete_account),
                            onClick = onNavigateToDeleteAccount,
                            showDivider = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    editingLanguage?.let { target ->
        val current =
            if (target == ProfileLanguageTarget.Native) state.nativeLanguage else state.learningLanguage
        LanguagePickerDialog(
            title = if (target == ProfileLanguageTarget.Native) stringResource(Res.string.dialog_title_native_language) else stringResource(
                Res.string.dialog_title_learning_language
            ),
            selectedLanguage = current,
            onLanguageSelected = { language ->
                when (target) {
                    ProfileLanguageTarget.Native ->
                        onAction(ProfileAction.NativeLanguageSelected(language))

                    ProfileLanguageTarget.Learning ->
                        onAction(ProfileAction.LearningLanguageSelected(language))
                }
                editingLanguage = null
            },
            onDismiss = { editingLanguage = null }
        )
    }

    if (editingLevel) {
        LevelPickerDialog(
            title = stringResource(Res.string.profile_my_level_label),
            selectedLevel = state.level,
            onLevelSelected = { selected ->
                onAction(ProfileAction.LevelSelected(selected))
                editingLevel = false
            },
            onDismiss = { editingLevel = false }
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            appInfo = state.appInfo,
            onDismiss = { showAboutDialog = false }
        )
    }

    if (showComingSoon) {
        ComingSoonDialog(onDismiss = { showComingSoon = false })
    }

    if (showSignOutDialog) {
        SignOutDialog(
            onConfirm = {
                showSignOutDialog = false
                onAction(ProfileAction.SignOutConfirmed)
            },
            onDismiss = { showSignOutDialog = false }
        )
    }
}

/**
 * Which profile language slot the picker dialog is currently editing.
 */
private enum class ProfileLanguageTarget { Native, Learning }

private val previewUser = AuthUser(
    uid = "preview",
    email = "learner@example.com",
    displayName = "Alex Learner",
    providerId = "google.com"
)

@Preview
@Composable
private fun ProfileScreenLightPreview() {
    NomiPreview {
        ProfileScreen(
            state = ProfileUiState(
                user = previewUser,
                nativeLanguage = Language.Ukrainian,
                learningLanguage = Language.English,
                level = LanguageLevel.B1,
                appInfo = AppInfo(versionName = "1.0.5", buildNumber = "42")
            ),
            onAction = {},
            onNavigateToSettings = {},
            onNavigateToUserGuide = {},
            onNavigateToPrivacy = {},
            onNavigateToSignIn = {},
            onNavigateToDeleteAccount = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        ProfileScreen(
            state = ProfileUiState(
                user = previewUser,
                nativeLanguage = Language.Ukrainian,
                learningLanguage = Language.English,
                level = LanguageLevel.B1,
                appInfo = AppInfo(versionName = "1.0.5", buildNumber = "42")
            ),
            onAction = {},
            onNavigateToSettings = {},
            onNavigateToUserGuide = {},
            onNavigateToPrivacy = {},
            onNavigateToSignIn = {},
            onNavigateToDeleteAccount = {}
        )
    }
}
