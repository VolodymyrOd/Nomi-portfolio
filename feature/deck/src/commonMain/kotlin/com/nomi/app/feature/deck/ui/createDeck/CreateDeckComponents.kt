package com.nomi.app.feature.deck.ui.createDeck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.Language
import com.nomi.app.core.ui.components.LanguagesComponent
import com.nomi.app.feature.deck.ui.components.DropZone
import com.nomi.app.media.PickedDocument
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_change
import com.nomi.app.resources.create_deck_file_tap_browse
import com.nomi.app.resources.create_deck_file_types_hint
import com.nomi.app.resources.create_deck_section_file
import org.jetbrains.compose.resources.stringResource

/**
 * Drops the current focus as soon as a press lands anywhere inside this area, so tapping a
 * language, level, slider or toggle dismisses the deck-name keyboard. The down event is watched
 * on the initial pass and left unconsumed, so the child control still handles the tap itself.
 */
internal fun Modifier.clearFocusOnPress(focusManager: FocusManager): Modifier =
    pointerInput(focusManager) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            focusManager.clearFocus()
        }
    }

/**
 * Whether the source supplies its own title, making the deck-name field optional. The page,
 * video or file name is used when the learner leaves it blank.
 */
internal fun DeckCreationMethod.takesNameFromSource(): Boolean = when (this) {
    DeckCreationMethod.Url, DeckCreationMethod.YouTube, DeckCreationMethod.Pdf -> true
    else -> false
}

/** Whether the method has everything it needs to run. */
internal fun canCreate(
    method: DeckCreationMethod,
    deckName: String,
    photoBytes: ByteArray?,
    sourceText: String,
    sourceUrl: String,
    document: PickedDocument?
): Boolean = when (method) {
    DeckCreationMethod.Photo -> deckName.isNotBlank() && photoBytes != null
    DeckCreationMethod.Text -> deckName.isNotBlank() && sourceText.isNotBlank()
    DeckCreationMethod.Url, DeckCreationMethod.YouTube -> sourceUrl.isNotBlank()
    DeckCreationMethod.Pdf -> document != null
    DeckCreationMethod.AI, DeckCreationMethod.File, DeckCreationMethod.Manual -> deckName.isNotBlank()
}

/**
 * File-import section: a section header and the file drop zone.
 */
@Composable
internal fun FileImportSection() {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.create_deck_section_file),
        style = NomiTextStyles.sectionHeader,
        color = NomiColors.TextSecondary,
        modifier = Modifier.padding(bottom = 7.dp)
    )
    FileUploadArea()
}

/**
 * Language selector showing from -> to languages
 */
@Composable
internal fun LanguageSelector(
    fromLanguage: Language,
    toLanguage: Language,
    onFromChange: (Language) -> Unit,
    onToChange: (Language) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(NomiColors.SurfaceVariant)
            .border(1.5.dp, NomiColors.InputBorder, RoundedCornerShape(15.dp))
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LanguagesComponent(fromLanguage, toLanguage, onFromChange, onToChange)
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(Res.string.button_change),
            style = MaterialTheme.typography.labelMedium,
            color = NomiColors.TextTertiary,
        )
    }
}

/**
 * File upload drop zone
 */
@Composable
internal fun FileUploadArea(
    modifier: Modifier = Modifier
) {
    DropZone(
        onClick = { /* Open file picker */ },
        icon = "📁",
        title = stringResource(Res.string.create_deck_file_tap_browse),
        subtitle = stringResource(Res.string.create_deck_file_types_hint),
        modifier = modifier
    )
}
