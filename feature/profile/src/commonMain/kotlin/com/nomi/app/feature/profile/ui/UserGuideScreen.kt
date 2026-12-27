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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.resources.Res
import com.nomi.app.resources.userguide_step1_desc
import com.nomi.app.resources.userguide_step1_title
import com.nomi.app.resources.userguide_step2_desc
import com.nomi.app.resources.userguide_step2_title
import com.nomi.app.resources.userguide_step3_desc
import com.nomi.app.resources.userguide_step3_title
import com.nomi.app.resources.userguide_step4_desc
import com.nomi.app.resources.userguide_step4_title
import com.nomi.app.resources.userguide_subtitle
import com.nomi.app.resources.userguide_tip
import com.nomi.app.resources.userguide_title
import org.jetbrains.compose.resources.stringResource

/**
 * User guide / help screen - "Using the app"
 */
@Composable
fun UserGuideScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed top bar
        NomiTopBar(
            title = stringResource(Res.string.userguide_title),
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
            text = stringResource(Res.string.userguide_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Step cards
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepCard(
                step = 1,
                title = stringResource(Res.string.userguide_step1_title),
                description = stringResource(Res.string.userguide_step1_desc)
            )
            StepCard(
                step = 2,
                title = stringResource(Res.string.userguide_step2_title),
                description = stringResource(Res.string.userguide_step2_desc)
            )
            StepCard(
                step = 3,
                title = stringResource(Res.string.userguide_step3_title),
                description = stringResource(Res.string.userguide_step3_desc)
            )
            StepCard(
                step = 4,
                title = stringResource(Res.string.userguide_step4_title),
                description = stringResource(Res.string.userguide_step4_desc)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Tip card
        NomiCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(text = "💡", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(Res.string.userguide_tip),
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
 * Step card with gradient number badge
 */
@Composable
private fun StepCard(
    step: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    NomiCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Step number with gradient
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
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
private fun UserGuideScreenLightPreview() {
    NomiPreview {
        UserGuideScreen(onNavigateBack = {})
    }
}

@Preview
@Composable
private fun UserGuideScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        UserGuideScreen(onNavigateBack = {})
    }
}
