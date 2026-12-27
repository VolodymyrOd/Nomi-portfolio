package com.nomi.app.core.network.extract

import com.nomi.app.core.model.ContentImportError
import com.nomi.app.media.extractPdfText
import kotlinx.coroutines.CancellationException

/**
 * Reads [bytes] as a PDF and prepares it for card generation, using [fileName] (minus its
 * extension) as the suggested deck name.
 */
suspend fun extractPdfContent(bytes: ByteArray, fileName: String? = null): ExtractedContent {
    val text = try {
        extractPdfText(bytes)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ContentImportException(ContentImportError.PdfUnreadable, e)
    }

    if (text.length < MIN_USABLE_TEXT_LENGTH) {
        throw ContentImportException(ContentImportError.PdfUnreadable)
    }

    return ExtractedContent(
        text = text.truncateForGeneration(),
        suggestedTitle = fileName
            ?.removeSuffix(".pdf")
            ?.removeSuffix(".PDF")
            ?.trim()
            ?.ifBlank { null }
    )
}
