package com.nomi.app.feature.deck.ui.editCard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiIconButton
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.components.NomiTextArea
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.addcard_label_end_english
import com.nomi.app.resources.addcard_label_end_ukrainian
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_save_changes
import com.nomi.app.resources.editcard_description_example_placeholder
import com.nomi.app.resources.editcard_field_description_label
import com.nomi.app.resources.editcard_field_example_label
import com.nomi.app.resources.editcard_field_translation_label
import com.nomi.app.resources.editcard_field_word_label
import com.nomi.app.resources.editcard_title
import com.nomi.app.resources.field_example_placeholder
import com.nomi.app.resources.field_transcription_label
import com.nomi.app.resources.field_transcription_placeholder
import com.nomi.app.resources.field_translation_placeholder_enter
import com.nomi.app.resources.field_word_placeholder_enter
import org.jetbrains.compose.resources.stringResource

/**
 * Edit card screen
 */
@Composable
fun EditCardRoute(
    viewModel: EditCardViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            EditCardEffect.Finished -> onNavigateBack()
        }
    }
    EditCardScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun EditCardScreen(
    state: EditCardUiState,
    onAction: (EditCardAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = state.card

    // Form fields re-initialize once the card finishes loading (keyed on `card`).
    var word by remember(card) { mutableStateOf(card?.word ?: "") }
    var transcription by remember(card) { mutableStateOf(card?.transcription ?: "") }
    var translation by remember(card) { mutableStateOf(card?.translation ?: "") }
    var description by remember(card) { mutableStateOf(card?.description ?: "") }
    var example by remember(card) { mutableStateOf(card?.example ?: "") }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed top bar with delete button
        NomiTopBar(
            title = stringResource(Res.string.editcard_title),
            onBackClick = onNavigateBack,
            modifier = Modifier.padding(horizontal = 20.dp),
            actions = {
                NomiIconButton(
                    icon = "🗑️",
                    onClick = { onAction(EditCardAction.DeleteClicked) },
                    backgroundColor = NomiColors.ErrorBg
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Ends the scroll viewport at the keyboard's top: without it the submit
                // button below the form is laid out behind the keyboard, out of reach.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Card form
        NomiCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NomiTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = stringResource(Res.string.editcard_field_word_label),
                    labelEnd = stringResource(Res.string.addcard_label_end_english),
                    labelEndColor = NomiColors.AccentBlue,
                    placeholder = stringResource(Res.string.field_word_placeholder_enter),
                    maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
                )

                // Transcription (phonetic) input
                NomiTextField(
                    value = transcription,
                    onValueChange = { transcription = it },
                    label = stringResource(Res.string.field_transcription_label),
                    placeholder = stringResource(Res.string.field_transcription_placeholder),
                    maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
                )

                NomiTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = stringResource(Res.string.editcard_field_translation_label),
                    labelEnd = stringResource(Res.string.addcard_label_end_ukrainian),
                    labelEndColor = NomiColors.AccentOrange,
                    placeholder = stringResource(Res.string.field_translation_placeholder_enter),
                    maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
                )

                NomiTextArea(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(Res.string.editcard_field_description_label),
                    placeholder = stringResource(Res.string.editcard_description_example_placeholder),
                    maxLength = InputLimits.LONG_TEXT_MAX_LENGTH
                )

                // Example sentence (sentence mining) input
                NomiTextArea(
                    value = example,
                    onValueChange = { example = it },
                    label = stringResource(Res.string.editcard_field_example_label),
                    placeholder = stringResource(Res.string.field_example_placeholder),
                    maxLength = InputLimits.LONG_TEXT_MAX_LENGTH
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NomiSecondaryButton(
                text = stringResource(Res.string.button_cancel),
                onClick = onNavigateBack,
                modifier = Modifier.weight(1f)
            )
            NomiPrimaryButton(
                text = stringResource(Res.string.button_save_changes),
                onClick = {
                    onAction(
                        EditCardAction.SaveClicked(
                            word = word,
                            translation = translation,
                            transcription = transcription,
                            description = description,
                            example = example
                        )
                    )
                },
                enabled = word.isNotBlank(),
                modifier = Modifier.weight(2f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Preview
@Composable
private fun EditCardScreenLightPreview() {
    NomiPreview {
        EditCardScreen(
            state = EditCardUiState(card = PreviewData.cards.first()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun EditCardScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        EditCardScreen(
            state = EditCardUiState(card = PreviewData.cards.first()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
