package com.nomi.app.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nomi.app.core.common.buildHelpMailtoUri
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.resources.Res
import com.nomi.app.resources.privacy_footer
import com.nomi.app.resources.privacy_section1_desc
import com.nomi.app.resources.privacy_section1_title
import com.nomi.app.resources.privacy_section2_desc
import com.nomi.app.resources.privacy_section2_title
import com.nomi.app.resources.privacy_section3_desc
import com.nomi.app.resources.privacy_section3_title
import com.nomi.app.resources.privacy_section4_desc
import com.nomi.app.resources.privacy_section4_title
import com.nomi.app.resources.privacy_section5_desc
import com.nomi.app.resources.privacy_section5_title
import com.nomi.app.resources.privacy_subtitle
import com.nomi.app.resources.privacy_title
import org.jetbrains.compose.resources.stringResource

/**
 * Privacy screen - explains, in plain language, what data the app collects and how
 * it is used. Static informational content mirroring the [UserGuideScreen] layout.
 */
@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed top bar
        NomiTopBar(
            title = stringResource(Res.string.privacy_title),
            onBackClick = onNavigateBack,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = stringResource(Res.string.privacy_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Section cards
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrivacySection(
                    icon = "🗂️",
                    title = stringResource(Res.string.privacy_section1_title),
                    description = stringResource(Res.string.privacy_section1_desc)
                )
                PrivacySection(
                    icon = "🔄",
                    title = stringResource(Res.string.privacy_section2_title),
                    description = stringResource(Res.string.privacy_section2_desc)
                )
                PrivacySection(
                    icon = "🤖",
                    title = stringResource(Res.string.privacy_section3_title),
                    description = stringResource(Res.string.privacy_section3_desc)
                )
                PrivacySection(
                    icon = "🎛️",
                    title = stringResource(Res.string.privacy_section4_title),
                    description = stringResource(Res.string.privacy_section4_desc)
                )
                PrivacySection(
                    icon = "✉️",
                    title = stringResource(Res.string.privacy_section5_title),
                    description = stringResource(Res.string.privacy_section5_desc),
                    onClick = { uriHandler.openUri(buildHelpMailtoUri()) },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footer card
            NomiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(text = "🔒", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(Res.string.privacy_footer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NomiColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

/**
 * Informational section card with an icon badge, title and description.
 */
@Composable
private fun PrivacySection(
    icon: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    NomiCard(modifier = modifier, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Icon badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NomiColors.AccentBlueBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = NomiColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = NomiColors.TextSecondary
                )
            }
        }
    }
}

@Preview
@Composable
private fun PrivacyScreenLightPreview() {
    NomiPreview {
        PrivacyScreen(onNavigateBack = {})
    }
}

@Preview
@Composable
private fun PrivacyScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        PrivacyScreen(onNavigateBack = {})
    }
}
