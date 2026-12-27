package com.nomi.app.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.appinfo.AppInfo
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.about_copied
import com.nomi.app.resources.about_copy_hint
import com.nomi.app.resources.about_copyright
import com.nomi.app.resources.about_version_label
import com.nomi.app.resources.app_name
import com.nomi.app.resources.button_done
import com.nomi.app.resources.nomi_logo
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** How long the "Copied" confirmation stays on a row after a copy. */
private const val COPIED_FEEDBACK_MS = 1600L

/**
 * "About" modal: app identity plus the version with its build number, which is what
 * support asks for. The value copies to the clipboard on tap or long-press, so the user
 * can paste it into a support message instead of transcribing it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AboutDialog(
    appInfo: AppInfo,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    // Label of the row copied last, so the confirmation appears on that row only.
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedLabel) {
        if (copiedLabel != null) {
            delay(COPIED_FEEDBACK_MS)
            copiedLabel = null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(NomiColors.Surface)
                .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(22.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                imageVector = vectorResource(Res.drawable.nomi_logo),
                contentDescription = null,
                modifier = Modifier.size(72.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            val versionLabel = stringResource(Res.string.about_version_label)

            AboutInfoRow(
                label = versionLabel,
                value = appInfo.versionLabel,
                copied = copiedLabel == versionLabel,
                onCopy = { label, value ->
                    clipboard.setText(AnnotatedString(value))
                    copiedLabel = label
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(Res.string.about_copy_hint),
                style = MaterialTheme.typography.labelSmall,
                color = NomiColors.TextTertiary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(Res.string.about_copyright),
                style = MaterialTheme.typography.bodySmall,
                color = NomiColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.button_done),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.AccentBlue
                )
            }
        }
    }
}

/**
 * One `label — value` line. The whole line is the copy target so the tap area stays
 * comfortable; while [copied] is true the value is replaced by the confirmation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: (label: String, value: String) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCopy(label, value) },
                onLongClick = { onCopy(label, value) }
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NomiColors.TextTertiary
        )

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = if (copied) stringResource(Res.string.about_copied) else value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (copied) NomiColors.AccentBlue else NomiColors.TextPrimary,
                textAlign = TextAlign.End
            )
        }
    }
}
