package com.nomi.app.feature.deck.ui.editDeck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.common.formatDate
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.ui.components.LanguagesComponent
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_change
import com.nomi.app.resources.button_save_changes
import com.nomi.app.resources.create_deck_section_languages
import com.nomi.app.resources.deck_source_manual
import com.nomi.app.resources.editdeck_created_recently
import com.nomi.app.resources.editdeck_delete_button
import com.nomi.app.resources.editdeck_meta_created
import com.nomi.app.resources.editdeck_meta_created_by
import com.nomi.app.resources.editdeck_reset_button
import com.nomi.app.resources.editdeck_title
import com.nomi.app.resources.field_deck_name_label
import com.nomi.app.resources.field_deck_name_placeholder_enter
import com.nomi.app.resources.learning_mode_hard
import com.nomi.app.resources.learning_mode_hard_hint
import com.nomi.app.resources.learning_mode_simple
import com.nomi.app.resources.learning_mode_simple_hint
import com.nomi.app.resources.settings_learning_mode_label
import org.jetbrains.compose.resources.stringResource

/**
 * Edit deck screen
 */
@Composable
fun EditDeckRoute(
    viewModel: EditDeckViewModel,
    onNavigateBack: () -> Unit,
    onDeckDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            EditDeckEffect.Finished -> onNavigateBack()
            EditDeckEffect.Deleted -> onDeckDeleted()
        }
    }
    EditDeckScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun EditDeckScreen(
    state: EditDeckUiState,
    onAction: (EditDeckAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = state.deck

    // Re-initializes once the deck finishes loading (keyed on `deck`).
    var deckName by remember(deck) { mutableStateOf(deck?.name ?: "") }
    var learningLanguage by remember(deck) {
        mutableStateOf(deck?.learningLanguage ?: Language.English)
    }
    var nativeLanguage by remember(deck) {
        mutableStateOf(deck?.nativeLanguage ?: Language.Ukrainian)
    }
    var learningMode by remember(deck) {
        mutableStateOf(deck?.learningMode ?: LearningMode.Simple)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val hasProgress = state.hasProgress

    // Archived decks are read-only: the edit screen becomes delete-only, hiding the
    // editable name/language fields and the save action while keeping deletion.
    val isArchived = deck?.isArchived == true

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed top bar
        NomiTopBar(
            title = stringResource(Res.string.editdeck_title),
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

        // Deck name — disabled (dimmed, read-only) for archived decks so the layout
        // is unchanged and only the delete action stays available.
        NomiTextField(
            value = deckName,
            onValueChange = { deckName = it },
            label = stringResource(Res.string.field_deck_name_label),
            placeholder = stringResource(Res.string.field_deck_name_placeholder_enter),
            maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH,
            enabled = !isArchived
        )

        Spacer(modifier = Modifier.height(16.dp))

        deck?.let {
            // Languages
            Text(
                text = stringResource(Res.string.create_deck_section_languages),
                style = NomiTextStyles.sectionHeader,
                color = NomiColors.TextSecondary,
                modifier = Modifier.padding(bottom = 7.dp)
            )
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(NomiColors.SurfaceVariant)
                    .border(1.5.dp, NomiColors.InputBorder, RoundedCornerShape(15.dp))
                    .alpha(if (isArchived) 0.4f else 1f)
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Passing null change handlers makes the pickers non-clickable when archived.
                LanguagesComponent(
                    fromLanguage = nativeLanguage,
                    toLanguage = learningLanguage,
                    onFromChange = if (isArchived) null else ({ nativeLanguage = it }),
                    onToChange = if (isArchived) null else ({ learningLanguage = it }))
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(Res.string.button_change),
                    style = MaterialTheme.typography.labelMedium,
                    color = NomiColors.TextTertiary,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Learning mode — this deck's own mode. Changing it recomputes only this
            // deck's Learned/progress figures (Hard adds a typing step per word).
            Text(
                text = stringResource(Res.string.settings_learning_mode_label),
                style = NomiTextStyles.sectionHeader,
                color = NomiColors.TextSecondary,
                modifier = Modifier.padding(bottom = 7.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isArchived) 0.4f else 1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeOption(
                    label = stringResource(Res.string.learning_mode_simple),
                    isSelected = learningMode == LearningMode.Simple,
                    onClick = { if (!isArchived) learningMode = LearningMode.Simple },
                    modifier = Modifier.weight(1f)
                )
                ModeOption(
                    label = stringResource(Res.string.learning_mode_hard),
                    isSelected = learningMode == LearningMode.Hard,
                    onClick = { if (!isArchived) learningMode = LearningMode.Hard },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    when (learningMode) {
                        LearningMode.Simple -> Res.string.learning_mode_simple_hint
                        LearningMode.Hard -> Res.string.learning_mode_hard_hint
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = NomiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
        }


        // Meta info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetaCard(
                label = stringResource(Res.string.editdeck_meta_created_by),
                value = "🎓 ${deck?.sourceType?.localizedDisplayName() ?: stringResource(Res.string.deck_source_manual)}",
                modifier = Modifier.weight(1f)
            )
            MetaCard(
                label = stringResource(Res.string.editdeck_meta_created),
                value = deck?.createdAt?.let { formatDate(it) }
                    ?: stringResource(Res.string.editdeck_created_recently),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Reset progress. Deliberately not red: it is destructive, but only to progress —
        // the words themselves survive, unlike the delete below. Stays available for an
        // archived deck, since resetting is exactly what brings such a deck back.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(NomiColors.SurfaceVariant)
                .clickable(enabled = hasProgress) { showResetConfirm = true }
                .padding(vertical = 14.dp)
                .alpha(if (hasProgress) 1f else 0.4f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(Res.string.editdeck_reset_button),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Delete deck button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(NomiColors.ErrorBg)
                .clickable { showDeleteConfirm = true }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(Res.string.editdeck_delete_button),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.Error
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        // Buttons — Save stays visible but disabled for archived decks (only Cancel
        // and the Delete button above remain actionable).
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
                        EditDeckAction.SaveClicked(
                            name = deckName,
                            learningLanguage = learningLanguage,
                            nativeLanguage = nativeLanguage,
                            learningMode = learningMode
                        )
                    )
                },
                enabled = !isArchived && deckName.isNotBlank(),
                modifier = Modifier.weight(2f)
            )
        }

        Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showResetConfirm) {
        ResetProgressDialog(
            onConfirm = {
                showResetConfirm = false
                onAction(EditDeckAction.ResetProgressConfirmed)
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showDeleteConfirm) {
        DeleteDeckDialog(
            onConfirm = {
                showDeleteConfirm = false
                onAction(EditDeckAction.DeleteConfirmed)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Preview
@Composable
private fun EditDeckScreenLightPreview() {
    NomiPreview {
        EditDeckScreen(
            state = EditDeckUiState(deck = PreviewData.deck, hasProgress = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun EditDeckScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        EditDeckScreen(
            state = EditDeckUiState(deck = PreviewData.deck, hasProgress = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
