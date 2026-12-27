package com.nomi.app.core.ui.resources

import com.nomi.app.core.model.ContentImportError
import com.nomi.app.resources.Res
import com.nomi.app.resources.import_error_bad_response
import com.nomi.app.resources.import_error_invalid_url
import com.nomi.app.resources.import_error_invalid_youtube_url
import com.nomi.app.resources.import_error_network
import com.nomi.app.resources.import_error_no_text
import com.nomi.app.resources.import_error_no_transcript
import com.nomi.app.resources.import_error_pdf_unreadable
import org.jetbrains.compose.resources.StringResource

/**
 * Localized message for a failed import. Shared by the create-deck and add-cards flows, which
 * surface the same failures from the same fetchers.
 */
fun ContentImportError.messageResource(): StringResource = when (this) {
    ContentImportError.InvalidUrl -> Res.string.import_error_invalid_url
    ContentImportError.InvalidYouTubeUrl -> Res.string.import_error_invalid_youtube_url
    ContentImportError.NetworkFailure -> Res.string.import_error_network
    ContentImportError.BadResponse -> Res.string.import_error_bad_response
    ContentImportError.NoText -> Res.string.import_error_no_text
    ContentImportError.NoTranscript -> Res.string.import_error_no_transcript
    ContentImportError.PdfUnreadable -> Res.string.import_error_pdf_unreadable
}
