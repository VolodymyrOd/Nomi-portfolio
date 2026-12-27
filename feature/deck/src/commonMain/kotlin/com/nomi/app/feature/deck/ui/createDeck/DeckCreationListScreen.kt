package com.nomi.app.feature.deck.ui.createDeck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.icons.ChevronRight
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.resources.Res
import com.nomi.app.resources.create_method_ai
import com.nomi.app.resources.create_method_pdf
import com.nomi.app.resources.create_method_photo
import com.nomi.app.resources.create_method_text
import com.nomi.app.resources.create_method_url
import com.nomi.app.resources.create_method_youtube
import com.nomi.app.resources.deck_creation_list_title
import com.nomi.app.resources.deck_source_manual
import org.jetbrains.compose.resources.stringResource

/**
 * Create deck method picker screen
 */
@Composable
fun DeckCreationListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToMethod: (DeckCreationMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    // Seven sources no longer fit a short phone at large font scales, so the list scrolls.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onClick = onNavigateBack)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(Res.string.deck_creation_list_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NomiColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Method options
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CreateMethodOption(
                icon = "✏️",
                title = stringResource(Res.string.deck_source_manual),
                backgroundColor = NomiColors.IconBgManual,
                onClick = { onNavigateToMethod(DeckCreationMethod.Manual) }
            )
            CreateMethodOption(
                icon = "📷",
                title = stringResource(Res.string.create_method_photo),
                backgroundColor = NomiColors.IconBgPhoto,
                onClick = { onNavigateToMethod(DeckCreationMethod.Photo) }
            )
            CreateMethodOption(
                icon = "📝",
                title = stringResource(Res.string.create_method_text),
                backgroundColor = NomiColors.IconBgText,
                onClick = { onNavigateToMethod(DeckCreationMethod.Text) }
            )
            CreateMethodOption(
                icon = "✨",
                title = stringResource(Res.string.create_method_ai),
                backgroundColor = NomiColors.IconBgAI,
                onClick = { onNavigateToMethod(DeckCreationMethod.AI) }
            )
            CreateMethodOption(
                icon = "🌐",
                title = stringResource(Res.string.create_method_url),
                backgroundColor = NomiColors.IconBgUrl,
                onClick = { onNavigateToMethod(DeckCreationMethod.Url) }
            )
            CreateMethodOption(
                icon = "▶️",
                title = stringResource(Res.string.create_method_youtube),
                backgroundColor = NomiColors.IconBgYouTube,
                onClick = { onNavigateToMethod(DeckCreationMethod.YouTube) }
            )
            CreateMethodOption(
                icon = "📄",
                title = stringResource(Res.string.create_method_pdf),
                backgroundColor = NomiColors.IconBgFile,
                onClick = { onNavigateToMethod(DeckCreationMethod.Pdf) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Create method option row
 */
@Composable
private fun CreateMethodOption(
    icon: String,
    title: String,
    backgroundColor: Color,
    isActive: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NomiColors.Surface)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(backgroundColor)
                .alpha(if (isActive) 1f else 0.3f),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp))
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Text
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextPrimary,
            modifier = Modifier
                .weight(1f)
                .alpha(if (isActive) 1f else 0.3f)
        )

        ChevronRight(color = NomiColors.TextTertiary)
    }
}

@Preview
@Composable
private fun DeckCreationListScreenLightPreview() {
    NomiPreview {
        DeckCreationListScreen(onNavigateBack = {}, onNavigateToMethod = {})
    }
}

@Preview
@Composable
private fun DeckCreationListScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        DeckCreationListScreen(onNavigateBack = {}, onNavigateToMethod = {})
    }
}
