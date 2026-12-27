package com.nomi.app.feature.profile.ui.deleteAccount

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_delete
import com.nomi.app.resources.delete_account_bullet_account
import com.nomi.app.resources.delete_account_bullet_content
import com.nomi.app.resources.delete_account_bullet_stats
import com.nomi.app.resources.delete_account_button
import com.nomi.app.resources.delete_account_button_loading
import com.nomi.app.resources.delete_account_dialog_message
import com.nomi.app.resources.delete_account_dialog_title
import com.nomi.app.resources.delete_account_guest_note
import com.nomi.app.resources.delete_account_reauth_password
import com.nomi.app.resources.delete_account_reauth_provider
import com.nomi.app.resources.delete_account_title
import com.nomi.app.resources.delete_account_warning_body
import com.nomi.app.resources.delete_account_warning_title
import com.nomi.app.resources.field_password_label
import org.jetbrains.compose.resources.stringResource

/**
 * Irreversible account deletion, required in-app by App Store guideline 5.1.1(v).
 *
 * A screen rather than a dialog on Profile: the flow needs loading and error state, a password
 * field for email accounts, and a re-entry guard, all of which belong in a ViewModel — and a
 * labelled destination is what makes the option unambiguous to a reviewer. The final confirmation
 * is still a dialog, so nothing irreversible happens on a single tap.
 */
@Composable
fun DeleteAccountRoute(
    viewModel: DeleteAccountViewModel,
    onNavigateBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            DeleteAccountEffect.Deleted -> onDeleted()
        }
    }
    DeleteAccountScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun DeleteAccountScreen(
    state: DeleteAccountUiState,
    onAction: (DeleteAccountAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoading = state.isLoading
    val requiresPassword = state.requiresPassword
    val errorMessage = state.errorMessage

    var password by remember { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }

    val canSubmit = !isLoading && (!requiresPassword || password.isNotBlank())

    Column(modifier = modifier.fillMaxSize()) {
        NomiTopBar(
            title = stringResource(Res.string.delete_account_title),
            onBackClick = onNavigateBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                // The password field sits low on the screen and the iPad keyboard is tall.
                .imePadding()
                .padding(horizontal = 20.dp)
                // Keeps the copy readable on an iPad instead of running the full width.
                .widthIn(max = 560.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            WarningCard()

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = when {
                    state.isGuest -> stringResource(Res.string.delete_account_guest_note)
                    requiresPassword -> stringResource(Res.string.delete_account_reauth_password)
                    else -> stringResource(Res.string.delete_account_reauth_provider)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )

            if (requiresPassword) {
                Spacer(modifier = Modifier.height(12.dp))
                NomiTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "••••••••",
                    label = stringResource(Res.string.field_password_label),
                    maxLength = InputLimits.PASSWORD_MAX_LENGTH,
                    enabled = !isLoading,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation()
                )
            }

            errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = NomiColors.Error
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NomiColors.ErrorBg)
                    .clickable(enabled = canSubmit) { showConfirm = true }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLoading) {
                        stringResource(Res.string.delete_account_button_loading)
                    } else {
                        stringResource(Res.string.delete_account_button)
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (canSubmit) NomiColors.Error else NomiColors.TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            NomiSecondaryButton(
                text = stringResource(Res.string.button_cancel),
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConfirm) {
        DeleteAccountDialog(
            onConfirm = {
                showConfirm = false
                onAction(DeleteAccountAction.DeleteConfirmed(password))
            },
            onDismiss = { showConfirm = false }
        )
    }
}

/** Spells out what deletion takes with it, before the learner can trigger it. */
@Composable
private fun WarningCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NomiColors.ErrorBg)
            .padding(20.dp)
    ) {
        Column {
            Text(
                text = stringResource(Res.string.delete_account_warning_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.Error
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(Res.string.delete_account_warning_body),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Bullet(stringResource(Res.string.delete_account_bullet_account))
            Bullet(stringResource(Res.string.delete_account_bullet_content))
            Bullet(stringResource(Res.string.delete_account_bullet_stats))
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary
        )
    }
}

/** Final confirmation, styled like the sign-out dialog it sits next to on Profile. */
@Composable
private fun DeleteAccountDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NomiColors.Surface,
        title = {
            Text(
                text = stringResource(Res.string.delete_account_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = NomiColors.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.delete_account_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.button_delete),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.Error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.button_cancel),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.AccentBlue
                )
            }
        }
    )
}

@Preview
@Composable
private fun DeleteAccountScreenLightPreview() {
    NomiPreview {
        DeleteAccountScreen(
            state = DeleteAccountUiState(requiresPassword = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun DeleteAccountScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        DeleteAccountScreen(
            state = DeleteAccountUiState(requiresPassword = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
