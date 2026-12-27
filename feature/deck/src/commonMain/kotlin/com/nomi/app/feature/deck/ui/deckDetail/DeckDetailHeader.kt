package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.common.formatDate
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.ui.components.LanguagesComponent
import com.nomi.app.resources.Res
import com.nomi.app.resources.addcard_option_new_card
import com.nomi.app.resources.button_sort
import com.nomi.app.resources.create_method_ai
import com.nomi.app.resources.create_method_pdf
import com.nomi.app.resources.create_method_photo
import com.nomi.app.resources.create_method_text
import com.nomi.app.resources.create_method_url_short
import com.nomi.app.resources.create_method_youtube
import com.nomi.app.resources.deck_detail_section_add_cards
import com.nomi.app.resources.deck_detail_study_count_format
import com.nomi.app.resources.deck_detail_updated_format
import com.nomi.app.resources.deck_detail_words_count_format
import com.nomi.app.resources.home_cards_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Everything above the word list: top bar, deck info, mastery card,
 * add-card options and the word list header.
 */
@Composable
internal fun DeckDetailHeader(
    deckId: String,
    deck: Deck,
    cardsCount: Int,
    learnedCount: Int,
    learningCount: Int,
    newCount: Int,
    isArchived: Boolean,
    onNavigateToAddCard: (String) -> Unit,
    onNavigateToGenerateCards: (String, DeckCreationMethod) -> Unit,
    onSortClick: () -> Unit
) {
    Box {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(
                    Res.string.deck_detail_updated_format,
                    pluralStringResource(Res.plurals.home_cards_count, cardsCount, cardsCount),
                    formatDate(deck.createdAt)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))
            LanguagesComponent(
                fromLanguage = deck.nativeLanguage,
                toLanguage = deck.learningLanguage,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Mastery card
            MasteryCard(
                progressPercent = deck.progressPercent,
                learnedCount = learnedCount,
                learningCount = learningCount,
                newCount = newCount
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Add cards section — kept visible but disabled for archived (read-only)
            // decks so the screen layout stays the same and users aren't confused.
            Text(
                text = stringResource(Res.string.deck_detail_section_add_cards),
                style = NomiTextStyles.sectionHeader,
                color = NomiColors.TextTertiary,
                modifier = Modifier.padding(start = 2.dp, bottom = 9.dp)
            )

            // Seven sources no longer fit the width, so the row scrolls sideways instead of
            // sharing it with weight(1f). Options keep a fixed width so partially-visible
            // trailing ones signal that there is more to scroll to.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                AddCardOption(
                    icon = "✏️",
                    label = stringResource(Res.string.addcard_option_new_card),
                    backgroundColor = NomiColors.IconBgManual,
                    isActive = !isArchived,
                    onClick = { onNavigateToAddCard(deckId) }
                )
                AddCardOption(
                    icon = "📷",
                    label = stringResource(Res.string.create_method_photo),
                    backgroundColor = NomiColors.IconBgPhoto,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.Photo) }
                )
                AddCardOption(
                    icon = "📝",
                    label = stringResource(Res.string.create_method_text),
                    backgroundColor = NomiColors.IconBgText,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.Text) }
                )
                AddCardOption(
                    icon = "✨",
                    label = stringResource(Res.string.create_method_ai),
                    backgroundColor = NomiColors.IconBgAI,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.AI) }
                )
                AddCardOption(
                    icon = "🌐",
                    label = stringResource(Res.string.create_method_url_short),
                    backgroundColor = NomiColors.IconBgUrl,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.Url) }
                )
                AddCardOption(
                    icon = "▶️",
                    label = stringResource(Res.string.create_method_youtube),
                    backgroundColor = NomiColors.IconBgYouTube,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.YouTube) }
                )
                AddCardOption(
                    icon = "📄",
                    label = stringResource(Res.string.create_method_pdf),
                    backgroundColor = NomiColors.IconBgFile,
                    isActive = !isArchived,
                    onClick = { onNavigateToGenerateCards(deckId, DeckCreationMethod.Pdf) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Word list header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.deck_detail_words_count_format, cardsCount),
                    style = NomiTextStyles.sectionHeader,
                    color = NomiColors.TextTertiary
                )
                Text(
                    text = stringResource(Res.string.button_sort),
                    style = NomiTextStyles.chip,
                    color = NomiColors.AccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSortClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(9.dp))
        }
    }
}

/**
 * Add card option button.
 *
 * Fixed-width rather than weighted: the row scrolls horizontally, so the options need an
 * intrinsic size, and a uniform one keeps every chip the same height regardless of label.
 */
@Composable
internal fun AddCardOption(
    icon: String,
    label: String,
    backgroundColor: Color,
    isActive: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(ADD_CARD_OPTION_WIDTH)
            .clip(RoundedCornerShape(18.dp))
            .background(NomiColors.Surface)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(18.dp))
            .then(
                if (isActive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 14.dp, horizontal = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(backgroundColor)
                .alpha(if (isActive) 1f else 0.3f),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp))
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alpha(if (isActive) 1f else 0.3f),
        )
    }
}

/** Chip width chosen so four options still fill a 360dp-wide screen edge to edge. */
internal val ADD_CARD_OPTION_WIDTH = 78.dp

/**
 * Sticky study button
 */
@Composable
internal fun StudyButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    // The brush is a pure value — no need to allocate a new one on every recomposition.
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(brush = gradient)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "⚡", style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.deck_detail_study_count_format, count),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}
