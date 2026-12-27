package com.nomi.app.feature.deck.ui.addCard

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiTextArea
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.addcard_ai_fill_hint
import com.nomi.app.resources.addcard_hint_add_extra
import com.nomi.app.resources.addcard_hint_enter_word
import com.nomi.app.resources.addcard_label_end_english
import com.nomi.app.resources.addcard_label_end_ukrainian
import com.nomi.app.resources.addcard_title
import com.nomi.app.resources.addcard_validation_extra
import com.nomi.app.resources.addcard_validation_word
import com.nomi.app.resources.field_description_label
import com.nomi.app.resources.field_description_placeholder
import com.nomi.app.resources.field_example_label
import com.nomi.app.resources.field_example_placeholder
import com.nomi.app.resources.field_transcription_label
import com.nomi.app.resources.field_transcription_placeholder
import com.nomi.app.resources.field_translation_label
import com.nomi.app.resources.field_translation_placeholder
import com.nomi.app.resources.field_word_label
import com.nomi.app.resources.field_word_placeholder
import org.jetbrains.compose.resources.stringResource

/**
 * Add card screen with form validation
 */
@Composable
fun AddCardRoute(
    viewModel: AddCardViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            AddCardEffect.CardAdded -> onNavigateBack()
        }
    }
    AddCardScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun AddCardScreen(
    state: AddCardUiState,
    onAction: (AddCardAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // Ends the scroll viewport at the keyboard's top: without it the submit
            // button below the form is laid out behind the keyboard, out of reach.
            .imePadding()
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
                text = stringResource(Res.string.addcard_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NomiColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Card form
        NomiCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Word input, with the AI fill trigger sitting right next to it
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    NomiTextField(
                        value = state.word,
                        onValueChange = { onAction(AddCardAction.WordChanged(it)) },
                        label = stringResource(Res.string.field_word_label),
                        labelEnd = stringResource(Res.string.addcard_label_end_english),
                        labelEndColor = NomiColors.AccentBlue,
                        placeholder = stringResource(Res.string.field_word_placeholder),
                        maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH,
                        enabled = !state.isGenerating,
                        modifier = Modifier.weight(1f)
                    )
                    AiFillButton(
                        isGenerating = state.isGenerating,
                        enabled = state.canAutofill,
                        onClick = { onAction(AddCardAction.AutofillClicked) }
                    )
                }

                Text(
                    text = stringResource(Res.string.addcard_ai_fill_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = NomiColors.TextTertiary
                )

                // Transcription (phonetic) input
                NomiTextField(
                    value = state.transcription,
                    onValueChange = { onAction(AddCardAction.TranscriptionChanged(it)) },
                    label = stringResource(Res.string.field_transcription_label),
                    placeholder = stringResource(Res.string.field_transcription_placeholder),
                    maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
                )

                // Translation input
                NomiTextField(
                    value = state.translation,
                    onValueChange = { onAction(AddCardAction.TranslationChanged(it)) },
                    label = stringResource(Res.string.field_translation_label),
                    labelEnd = stringResource(Res.string.addcard_label_end_ukrainian),
                    labelEndColor = NomiColors.AccentOrange,
                    placeholder = stringResource(Res.string.field_translation_placeholder),
                    maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
                )

                // Description input
                NomiTextArea(
                    value = state.description,
                    onValueChange = { onAction(AddCardAction.DescriptionChanged(it)) },
                    label = stringResource(Res.string.field_description_label),
                    placeholder = stringResource(Res.string.field_description_placeholder),
                    maxLength = InputLimits.LONG_TEXT_MAX_LENGTH
                )

                // Example sentence (sentence mining) input
                NomiTextArea(
                    value = state.example,
                    onValueChange = { onAction(AddCardAction.ExampleChanged(it)) },
                    label = stringResource(Res.string.field_example_label),
                    placeholder = stringResource(Res.string.field_example_placeholder),
                    maxLength = InputLimits.LONG_TEXT_MAX_LENGTH
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Validation checklist
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            ValidationChip(
                label = stringResource(Res.string.addcard_validation_word),
                isValid = state.hasWord
            )
            ValidationChip(
                label = stringResource(Res.string.addcard_validation_extra),
                isValid = state.hasExtra
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (state.errorMessage != null) {
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.Error,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(9.dp))
        }

        // Hint text
        if (!state.isValid) {
            Text(
                text = if (!state.hasWord) stringResource(Res.string.addcard_hint_enter_word)
                else stringResource(Res.string.addcard_hint_add_extra),
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(9.dp))
        }

        // Add button
        NomiPrimaryButton(
            text = stringResource(Res.string.addcard_title),
            onClick = { onAction(AddCardAction.AddClicked) },
            enabled = state.isValid && !state.isGenerating
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

/**
 * Square "fill this card with AI" trigger that lines up with the word input next to it.
 * Shows an hourglass while the request is in flight, matching how the generation screens
 * swap their button label instead of showing a spinner.
 */
@Composable
private fun AiFillButton(
    isGenerating: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .size(50.dp)
            // Alpha comes first so the layer dims the fill and the outline too, not just the
            // emoji; the fill and outline themselves never change with [enabled], which keeps
            // the outline from disappearing into a state-dependent background.
            .alpha(if (enabled) 1f else 0.4f)
            .background(color = NomiColors.IconBgAI, shape = shape)
            .border(width = 1.5.dp, color = NomiColors.InputBorderFocused, shape = shape)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isGenerating) "⏳" else "✨",
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/**
 * Picture selection button
 */
@Composable
private fun PictureButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(NomiColors.SurfaceVariant)
            .border(
                width = 1.5.dp,
                color = NomiColors.InputBorder,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = icon, style = MaterialTheme.typography.labelLarge)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.TextSecondary
            )
        }
    }
}

/**
 * Validation status chip
 */
@Composable
private fun ValidationChip(
    label: String,
    isValid: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isValid) NomiColors.SuccessBg else NomiColors.SurfaceVariant)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = NomiTextStyles.chip,
            color = if (isValid) NomiColors.Success else NomiColors.TextTertiary
        )
    }
}

@Preview
@Composable
private fun AddCardScreenLightPreview() {
    NomiPreview {
        AddCardScreen(
            state = AddCardUiState(deck = PreviewData.deck, word = "layover", translation = "пересадка"),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun AddCardScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        AddCardScreen(
            state = AddCardUiState(deck = PreviewData.deck, word = "layover", translation = "пересадка"),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
