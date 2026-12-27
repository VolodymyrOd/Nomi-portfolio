package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.DeckSource
import com.nomi.app.resources.Res
import com.nomi.app.resources.deck_source_ai_generated
import com.nomi.app.resources.deck_source_file_import
import com.nomi.app.resources.deck_source_level_preset
import com.nomi.app.resources.deck_source_manual
import com.nomi.app.resources.deck_source_pdf_import
import com.nomi.app.resources.deck_source_photo_import
import com.nomi.app.resources.deck_source_text_import
import com.nomi.app.resources.deck_source_url_import
import com.nomi.app.resources.deck_source_youtube
import org.jetbrains.compose.resources.stringResource

@Composable
fun DeckSource.localizedDisplayName(): String = stringResource(
    when (this) {
        DeckSource.LevelPreset -> Res.string.deck_source_level_preset
        DeckSource.PhotoImport -> Res.string.deck_source_photo_import
        DeckSource.TextImport -> Res.string.deck_source_text_import
        DeckSource.AIGenerated -> Res.string.deck_source_ai_generated
        DeckSource.Manual -> Res.string.deck_source_manual
        DeckSource.YouTube -> Res.string.deck_source_youtube
        DeckSource.FileImport -> Res.string.deck_source_file_import
        DeckSource.UrlImport -> Res.string.deck_source_url_import
        DeckSource.PdfImport -> Res.string.deck_source_pdf_import
    }
)
