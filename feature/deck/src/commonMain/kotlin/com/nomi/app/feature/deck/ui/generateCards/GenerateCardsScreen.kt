package com.nomi.app.feature.deck.ui.generateCards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.components.LanguagesComponent
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.feature.deck.domain.CardSource
import com.nomi.app.feature.deck.ui.components.AiGenerationOptions
import com.nomi.app.feature.deck.ui.components.AiGenerationOptionsDefaults
import com.nomi.app.feature.deck.ui.components.ImportResultDialog
import com.nomi.app.feature.deck.ui.components.PdfImportSection
import com.nomi.app.feature.deck.ui.components.PhotoImportSection
import com.nomi.app.feature.deck.ui.components.TextImportSection
import com.nomi.app.feature.deck.ui.components.UrlImportSection
import com.nomi.app.feature.deck.ui.components.YouTubeImportSection
import com.nomi.app.media.PickedDocument
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_generating
import com.nomi.app.resources.button_import
import com.nomi.app.resources.button_importing
import com.nomi.app.resources.button_scanning
import com.nomi.app.resources.create_deck_button_upload
import com.nomi.app.resources.create_deck_section_languages
import com.nomi.app.resources.generate_cards_button_generate
import com.nomi.app.resources.generate_cards_button_scan
import com.nomi.app.resources.generate_cards_button_text
import com.nomi.app.resources.generate_cards_title
import org.jetbrains.compose.resources.stringResource

/**
 * Generates cards for an existing deck from any of the supported sources. Unlike the create-deck
 * flow, the deck (and its languages) already exists, so the learner only tunes the generation
 * options; the source's own title is discarded since the deck is already named.
 *
 * [method] is expected to be [DeckCreationMethod.AI], [DeckCreationMethod.Photo],
 * [DeckCreationMethod.Text], [DeckCreationMethod.Url], [DeckCreationMethod.YouTube] or
 * [DeckCreationMethod.Pdf]; anything else falls back to the AI options.
 */
@Composable
fun GenerateCardsRoute(
    method: DeckCreationMethod,
    viewModel: GenerateCardsViewModel,
    onNavigateBack: () -> Unit,
    onCardsAdded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GenerateCardsScreen(
        method = method,
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onCardsAdded = onCardsAdded,
        modifier = modifier
    )
}

@Composable
fun GenerateCardsScreen(
    method: DeckCreationMethod,
    state: GenerateCardsUiState,
    onAction: (GenerateCardsAction) -> Unit,
    onNavigateBack: () -> Unit,
    onCardsAdded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = state.deck
    val isProcessing = state.isProcessing
    val errorMessage = state.errorMessage

    var selectedLevel by remember { mutableStateOf(LanguageLevel.B1) }
    var wordCount by remember { mutableStateOf(AiGenerationOptionsDefaults.DEFAULT_WORD_COUNT) }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var sourceText by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var pickedDocument by remember { mutableStateOf<PickedDocument?>(null) }
    var skipLearnedAndDeleted by remember { mutableStateOf(true) }
    // Only sources that generate are offered here; anything else falls back to the AI options.
    val source = CardSource.from(
        method = if (method == DeckCreationMethod.Manual || method == DeckCreationMethod.File) {
            DeckCreationMethod.AI
        } else {
            method
        },
        wordCount = wordCount.toInt(),
        photo = photoBytes,
        text = sourceText,
        url = sourceUrl,
        pdf = pickedDocument?.bytes,
        pdfName = pickedDocument?.name
    )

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
                text = stringResource(Res.string.generate_cards_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NomiColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Deck name
        deck?.let { d ->
            Text(
                text = d.name,
                style = MaterialTheme.typography.titleLarge,
                color = NomiColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Languages (read-only, taken from the deck)
            Text(
                text = stringResource(Res.string.create_deck_section_languages),
                style = NomiTextStyles.sectionHeader,
                color = NomiColors.TextSecondary,
                modifier = Modifier.padding(bottom = 7.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(NomiColors.AccentBlueBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                LanguagesComponent(d.nativeLanguage, d.learningLanguage)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Method-specific options
        when (method) {
            DeckCreationMethod.Photo -> PhotoImportSection(
                photoBytes = photoBytes,
                onImagePicked = { photoBytes = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            DeckCreationMethod.Text -> TextImportSection(
                sourceText = sourceText,
                onTextChange = { sourceText = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            DeckCreationMethod.Url -> UrlImportSection(
                url = sourceUrl,
                onUrlChange = { sourceUrl = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            DeckCreationMethod.YouTube -> YouTubeImportSection(
                url = sourceUrl,
                onUrlChange = { sourceUrl = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            DeckCreationMethod.Pdf -> PdfImportSection(
                document = pickedDocument,
                onDocumentPicked = { pickedDocument = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            else -> AiGenerationOptions(
                selectedLevel = selectedLevel,
                onLevelSelected = { selectedLevel = it },
                wordCount = wordCount,
                onWordCountChange = { wordCount = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.Error,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(9.dp))
        }

        // Generate/scan button
        val isPhoto = method == DeckCreationMethod.Photo
        val isText = method == DeckCreationMethod.Text
        val isUrl = method == DeckCreationMethod.Url
        val isYouTube = method == DeckCreationMethod.YouTube
        val isPdf = method == DeckCreationMethod.Pdf
        NomiPrimaryButton(
            text = when {
                isProcessing && isPhoto -> stringResource(Res.string.button_scanning)
                isProcessing && (isUrl || isYouTube || isPdf) ->
                    stringResource(Res.string.button_importing)

                isProcessing -> stringResource(Res.string.button_generating)
                isPhoto -> stringResource(Res.string.generate_cards_button_scan)
                isText -> stringResource(Res.string.generate_cards_button_text)
                isUrl || isYouTube -> stringResource(Res.string.button_import)
                isPdf -> stringResource(Res.string.create_deck_button_upload)
                else -> stringResource(Res.string.generate_cards_button_generate)
            },
            onClick = {
                source?.let {
                    onAction(GenerateCardsAction.Submit(it, selectedLevel, skipLearnedAndDeleted))
                }
            },
            enabled = deck != null && !isProcessing && source != null
        )

        Spacer(modifier = Modifier.height(20.dp))
    }

    // The screen is left as soon as the summary is dismissed, so it never needs clearing.
    state.importResult?.let { result ->
        ImportResultDialog(result = result, onDismiss = onCardsAdded)
    }
}

@Preview
@Composable
private fun GenerateCardsScreenLightPreview() {
    NomiPreview {
        GenerateCardsScreen(
            method = DeckCreationMethod.Text,
            state = GenerateCardsUiState(deck = PreviewData.deck),
            onAction = {},
            onNavigateBack = {},
            onCardsAdded = {}
        )
    }
}

@Preview
@Composable
private fun GenerateCardsScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        GenerateCardsScreen(
            method = DeckCreationMethod.Text,
            state = GenerateCardsUiState(deck = PreviewData.deck),
            onAction = {},
            onNavigateBack = {},
            onCardsAdded = {}
        )
    }
}
