package com.nomi.app.media

import androidx.compose.runtime.Composable

/** A document the learner chose from the platform file picker. */
class PickedDocument(
    val name: String,
    val bytes: ByteArray
)

/**
 * Handle returned by the document picker launcher; call [launch] to start the platform flow.
 * Mirrors [PhotoLauncher] so the create-deck screen drives both the same way.
 */
fun interface DocumentLauncher {
    fun launch()
}

/**
 * Largest document accepted, matching the size hint shown in the picker UI. Anything bigger is
 * ignored rather than loaded, since the whole file is read into memory.
 */
const val MAX_DOCUMENT_SIZE_BYTES: Long = 20L * 1024 * 1024

/**
 * Launches the platform's file picker restricted to PDFs.
 * [onDocumentPicked] is invoked on the main thread; it is not called if the learner cancels or
 * the chosen file exceeds [MAX_DOCUMENT_SIZE_BYTES].
 */
@Composable
expect fun rememberPdfPickerLauncher(onDocumentPicked: (PickedDocument) -> Unit): DocumentLauncher
