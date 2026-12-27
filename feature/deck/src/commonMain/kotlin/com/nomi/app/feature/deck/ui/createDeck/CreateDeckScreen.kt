package com.nomi.app.feature.deck.ui.createDeck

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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.ImportResult
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.effects.ObserveEffects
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
import com.nomi.app.resources.create_deck_button_generate
import com.nomi.app.resources.create_deck_button_scan
import com.nomi.app.resources.create_deck_button_text_create
import com.nomi.app.resources.create_deck_button_upload
import com.nomi.app.resources.create_deck_name_hint
import com.nomi.app.resources.create_deck_name_optional_hint
import com.nomi.app.resources.create_deck_section_languages
import com.nomi.app.resources.create_deck_title
import com.nomi.app.resources.field_deck_name_label
import com.nomi.app.resources.field_deck_name_placeholder
import org.jetbrains.compose.resources.stringResource

/**
 * Screen for creating a deck with AI or other methods
 */
@Composable
fun CreateDeckRoute(
    method: DeckCreationMethod,
    viewModel: CreateDeckViewModel,
    onNavigateBack: () -> Unit,
    onDeckCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // The created deck plus its import summary, held until the learner dismisses the popup -
    // navigating to the deck right away would hide how many of the words were actually new.
    var createdDeck by remember { mutableStateOf<Pair<String, ImportResult>?>(null) }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is CreateDeckEffect.DeckCreated ->
                if (effect.result == null) {
                    onDeckCreated(effect.deckId)
                } else {
                    createdDeck = effect.deckId to effect.result
                }
        }
    }

    CreateDeckScreen(
        method = method,
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )

    createdDeck?.let { (deckId, result) ->
        ImportResultDialog(
            result = result,
            onDismiss = {
                createdDeck = null
                onDeckCreated(deckId)
            }
        )
    }
}

@Composable
fun CreateDeckScreen(
    method: DeckCreationMethod,
    state: CreateDeckUiState,
    onAction: (CreateDeckAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var deckName by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(LanguageLevel.B1) }
    var wordCount by remember { mutableStateOf(AiGenerationOptionsDefaults.DEFAULT_WORD_COUNT) }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var sourceText by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var pickedDocument by remember { mutableStateOf<PickedDocument?>(null) }
    var skipLearnedAndDeleted by remember { mutableStateOf(true) }
    val isProcessing = state.isProcessing
    val errorMessage = state.errorMessage

    var learningLanguage by remember { mutableStateOf(state.defaultLearningLanguage) }
    var nativeLanguage by remember { mutableStateOf(state.defaultNativeLanguage) }

    val focusManager = LocalFocusManager.current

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
                text = stringResource(Res.string.create_deck_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NomiColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Deck name input
        NomiTextField(
            value = deckName,
            onValueChange = { deckName = it },
            label = stringResource(Res.string.field_deck_name_label),
            placeholder = stringResource(Res.string.field_deck_name_placeholder),
            maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH,
            capitalization = KeyboardCapitalization.Sentences
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Languages row
        Text(
            text = stringResource(Res.string.create_deck_section_languages),
            style = NomiTextStyles.sectionHeader,
            color = NomiColors.TextSecondary,
            modifier = Modifier.padding(bottom = 7.dp)
        )

        LanguageSelector(
            fromLanguage = nativeLanguage,
            toLanguage = learningLanguage,
            onFromChange = { nativeLanguage = it },
            onToChange = { learningLanguage = it },
            modifier = Modifier.clearFocusOnPress(focusManager)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Method-specific options. The controls that are not text entry drop the deck-name focus
        // so the keyboard stops covering what the learner just reached for; the text-entry
        // methods hand focus over on their own.
        when (method) {
            DeckCreationMethod.AI -> Column(modifier = Modifier.clearFocusOnPress(focusManager)) {
                AiGenerationOptions(
                    selectedLevel = selectedLevel,
                    onLevelSelected = { selectedLevel = it },
                    wordCount = wordCount,
                    onWordCountChange = { wordCount = it },
                    skipLearnedAndDeleted = skipLearnedAndDeleted,
                    onSkipChange = { skipLearnedAndDeleted = it },
                    isProcessing = isProcessing
                )
            }

            DeckCreationMethod.File -> Column(modifier = Modifier.clearFocusOnPress(focusManager)) {
                FileImportSection()
            }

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

            DeckCreationMethod.Pdf -> Column(modifier = Modifier.clearFocusOnPress(focusManager)) {
                PdfImportSection(
                    document = pickedDocument,
                    onDocumentPicked = { document ->
                        pickedDocument = document
                        // The file name is the best deck name we have, and offering it up front
                        // beats making the learner retype it. Only fills an untouched field.
                        if (deckName.isBlank()) {
                            deckName = document.name.removeSuffix(".pdf").removeSuffix(".PDF")
                                .take(InputLimits.SHORT_TEXT_MAX_LENGTH)
                        }
                    },
                    skipLearnedAndDeleted = skipLearnedAndDeleted,
                    onSkipChange = { skipLearnedAndDeleted = it },
                    isProcessing = isProcessing
                )
            }

            DeckCreationMethod.Photo -> Column(modifier = Modifier.clearFocusOnPress(focusManager)) {
                PhotoImportSection(
                    photoBytes = photoBytes,
                    onImagePicked = { photoBytes = it },
                    skipLearnedAndDeleted = skipLearnedAndDeleted,
                    onSkipChange = { skipLearnedAndDeleted = it },
                    isProcessing = isProcessing
                )
            }

            DeckCreationMethod.Text -> TextImportSection(
                sourceText = sourceText,
                onTextChange = { sourceText = it },
                skipLearnedAndDeleted = skipLearnedAndDeleted,
                onSkipChange = { skipLearnedAndDeleted = it },
                isProcessing = isProcessing
            )

            DeckCreationMethod.Manual -> Unit
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Hint text about the deck name. Imported sources carry their own title, so there the
        // name is optional and the hint says so instead of blocking.
        if (deckName.isBlank()) {
            Text(
                text = stringResource(
                    if (method.takesNameFromSource()) {
                        Res.string.create_deck_name_optional_hint
                    } else {
                        Res.string.create_deck_name_hint
                    }
                ),
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(9.dp))
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.Error,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(9.dp))
        }

        // Create button
        NomiPrimaryButton(
            text = when {
                isProcessing && (method == DeckCreationMethod.AI || method == DeckCreationMethod.Text) ->
                    stringResource(Res.string.button_generating)

                isProcessing && method.takesNameFromSource() -> stringResource(Res.string.button_importing)
                isProcessing -> stringResource(Res.string.button_scanning)
                method == DeckCreationMethod.AI -> stringResource(Res.string.create_deck_button_generate)
                method == DeckCreationMethod.Text -> stringResource(Res.string.create_deck_button_text_create)
                method == DeckCreationMethod.File -> stringResource(Res.string.create_deck_button_upload)
                method == DeckCreationMethod.Pdf -> stringResource(Res.string.create_deck_button_upload)
                method == DeckCreationMethod.Photo -> stringResource(Res.string.create_deck_button_scan)
                method == DeckCreationMethod.Url -> stringResource(Res.string.button_import)
                method == DeckCreationMethod.YouTube -> stringResource(Res.string.button_import)
                else -> stringResource(Res.string.create_deck_title)
            },
            onClick = {
                onAction(
                    CreateDeckAction.Submit(
                        method = method,
                        name = deckName,
                        learningLanguage = learningLanguage,
                        nativeLanguage = nativeLanguage,
                        level = selectedLevel,
                        source = CardSource.from(
                            method = method,
                            wordCount = wordCount.toInt(),
                            photo = photoBytes,
                            text = sourceText,
                            url = sourceUrl,
                            pdf = pickedDocument?.bytes,
                            pdfName = pickedDocument?.name
                        ),
                        skipKnownWords = skipLearnedAndDeleted
                    )
                )
            },
            enabled = !isProcessing && canCreate(
                method = method,
                deckName = deckName,
                photoBytes = photoBytes,
                sourceText = sourceText,
                sourceUrl = sourceUrl,
                document = pickedDocument
            )
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Preview
@Composable
private fun CreateDeckScreenLightPreview() {
    NomiPreview {
        CreateDeckScreen(
            method = DeckCreationMethod.AI,
            state = CreateDeckUiState(
                defaultLearningLanguage = Language.English,
                defaultNativeLanguage = Language.Ukrainian
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun CreateDeckScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        CreateDeckScreen(
            method = DeckCreationMethod.AI,
            state = CreateDeckUiState(
                defaultLearningLanguage = Language.English,
                defaultNativeLanguage = Language.Ukrainian
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
