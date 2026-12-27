package com.nomi.app.feature.deck.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.components.NomiTextArea
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.media.PickedDocument
import com.nomi.app.media.rememberCameraCaptureLauncher
import com.nomi.app.media.rememberGalleryPickerLauncher
import com.nomi.app.media.rememberPdfPickerLauncher
import com.nomi.app.resources.Res
import com.nomi.app.resources.create_deck_button_gallery
import com.nomi.app.resources.create_deck_button_take_photo
import com.nomi.app.resources.create_deck_pdf_tap_browse
import com.nomi.app.resources.create_deck_pdf_types_hint
import com.nomi.app.resources.create_deck_processing_text
import com.nomi.app.resources.create_deck_reading_pdf
import com.nomi.app.resources.create_deck_reading_url
import com.nomi.app.resources.create_deck_reading_youtube
import com.nomi.app.resources.create_deck_scanning_photo
import com.nomi.app.resources.create_deck_section_pdf
import com.nomi.app.resources.create_deck_section_photo
import com.nomi.app.resources.create_deck_section_text
import com.nomi.app.resources.create_deck_text_placeholder
import com.nomi.app.resources.create_deck_youtube_captions_hint
import com.nomi.app.resources.field_url_label
import com.nomi.app.resources.field_url_placeholder
import com.nomi.app.resources.field_youtube_url_label
import com.nomi.app.resources.field_youtube_url_placeholder
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * Photo-import section: capture/pick a photo, the "skip learned & deleted" toggle and (while
 * scanning) a progress indicator.
 */
@Composable
internal fun PhotoImportSection(
    photoBytes: ByteArray?,
    onImagePicked: (ByteArray) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.create_deck_section_photo),
        style = NomiTextStyles.sectionHeader,
        color = NomiColors.TextSecondary,
        modifier = Modifier.padding(bottom = 7.dp)
    )
    PhotoCaptureArea(
        imageBytes = photoBytes,
        onImagePicked = onImagePicked
    )

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(
        checked = skipLearnedAndDeleted,
        onCheckedChange = onSkipChange
    )

    if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_scanning_photo))
    }
}

/**
 * Text-import section: a large multi-line field for pasting/typing the source text, the
 * "skip learned & deleted" toggle and (while processing) a progress indicator.
 */
@Composable
internal fun TextImportSection(
    sourceText: String,
    onTextChange: (String) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Spacer(modifier = Modifier.height(16.dp))
    NomiTextArea(
        value = sourceText,
        onValueChange = onTextChange,
        label = stringResource(Res.string.create_deck_section_text),
        placeholder = stringResource(Res.string.create_deck_text_placeholder),
        height = 180.dp,
        maxLength = InputLimits.SOURCE_TEXT_MAX_LENGTH
    )

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(
        checked = skipLearnedAndDeleted,
        onCheckedChange = onSkipChange
    )

    if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_processing_text))
    }
}

/**
 * URL-import section: the page address, the "skip learned & deleted" toggle and (while
 * downloading) a progress indicator.
 */
@Composable
internal fun UrlImportSection(
    url: String,
    onUrlChange: (String) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Spacer(modifier = Modifier.height(16.dp))
    NomiTextField(
        value = url,
        onValueChange = onUrlChange,
        label = stringResource(Res.string.field_url_label),
        placeholder = stringResource(Res.string.field_url_placeholder),
        maxLength = InputLimits.URL_MAX_LENGTH,
        keyboardType = KeyboardType.Uri
    )

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(checked = skipLearnedAndDeleted, onCheckedChange = onSkipChange)

    if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_reading_url))
    }
}

/**
 * YouTube-import section: the video URL, a note that captions are what gets imported, the
 * "skip learned & deleted" toggle and (while fetching) a progress indicator.
 */
@Composable
internal fun YouTubeImportSection(
    url: String,
    onUrlChange: (String) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Spacer(modifier = Modifier.height(16.dp))
    NomiTextField(
        value = url,
        onValueChange = onUrlChange,
        label = stringResource(Res.string.field_youtube_url_label),
        placeholder = stringResource(Res.string.field_youtube_url_placeholder),
        maxLength = InputLimits.URL_MAX_LENGTH,
        keyboardType = KeyboardType.Uri
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(Res.string.create_deck_youtube_captions_hint),
        style = MaterialTheme.typography.labelSmall,
        color = NomiColors.TextTertiary
    )

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(checked = skipLearnedAndDeleted, onCheckedChange = onSkipChange)

    if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_reading_youtube))
    }
}

/**
 * PDF-import section: the file picker drop zone, the "skip learned & deleted" toggle and
 * (while reading) a progress indicator.
 */
@Composable
internal fun PdfImportSection(
    document: PickedDocument?,
    onDocumentPicked: (PickedDocument) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.create_deck_section_pdf),
        style = NomiTextStyles.sectionHeader,
        color = NomiColors.TextSecondary,
        modifier = Modifier.padding(bottom = 7.dp)
    )

    val launcher = rememberPdfPickerLauncher(onDocumentPicked)

    DropZone(
        onClick = { launcher.launch() },
        icon = "📄",
        title = document?.name ?: stringResource(Res.string.create_deck_pdf_tap_browse),
        subtitle = document?.let { formatFileSize(it.bytes.size) }
            ?: stringResource(Res.string.create_deck_pdf_types_hint)
    )

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(checked = skipLearnedAndDeleted, onCheckedChange = onSkipChange)

    if (isProcessing) {
        Spacer(modifier = Modifier.height(12.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_reading_pdf))
    }
}

/** Human-readable size for the picked document, so an unexpectedly huge file is visible. */
internal fun formatFileSize(bytes: Int): String {
    val kilobytes = bytes / BYTES_PER_UNIT
    return if (kilobytes < BYTES_PER_UNIT) "$kilobytes KB" else "${kilobytes / BYTES_PER_UNIT} MB"
}

private const val BYTES_PER_UNIT = 1024

/**
 * Tappable drop zone used by the file and PDF pickers.
 */
@Composable
internal fun DropZone(
    onClick: () -> Unit,
    icon: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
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
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = icon, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.TextPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = NomiColors.TextTertiary
            )
        }
    }
}

/**
 * Photo capture area: shows a preview once an image is picked/captured,
 * plus buttons to take a new photo with the camera or pick one from the gallery.
 */
@Composable
internal fun PhotoCaptureArea(
    imageBytes: ByteArray?,
    onImagePicked: (ByteArray) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraLauncher = rememberCameraCaptureLauncher(onImagePicked)
    val galleryLauncher = rememberGalleryPickerLauncher(onImagePicked)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (imageBytes != null) {
            val bitmap = remember(imageBytes) { imageBytes.decodeToImageBitmap() }
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NomiSecondaryButton(
                text = stringResource(Res.string.create_deck_button_take_photo),
                onClick = { cameraLauncher.launch() },
                modifier = Modifier.weight(1f)
            )
            NomiSecondaryButton(
                text = stringResource(Res.string.create_deck_button_gallery),
                onClick = { galleryLauncher.launch() },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
