package com.nomi.app.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberPdfPickerLauncher(onDocumentPicked: (PickedDocument) -> Unit): DocumentLauncher {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.readDocument(uri)?.let(onDocumentPicked)
        }
    }
    // Some providers report PDFs under the generic octet-stream type, so both are offered
    // rather than letting a valid file appear greyed out in the picker.
    return DocumentLauncher { launcher.launch(arrayOf("application/pdf", "application/octet-stream")) }
}

private fun Context.readDocument(uri: Uri): PickedDocument? {
    val metadata = queryMetadata(uri)
    if (metadata.size != null && metadata.size > MAX_DOCUMENT_SIZE_BYTES) return null

    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    // Providers are allowed to omit SIZE, so the loaded length is checked too.
    if (bytes.size > MAX_DOCUMENT_SIZE_BYTES) return null

    return PickedDocument(name = metadata.name ?: DEFAULT_DOCUMENT_NAME, bytes = bytes)
}

private class DocumentMetadata(val name: String?, val size: Long?)

private fun Context.queryMetadata(uri: Uri): DocumentMetadata =
    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (!cursor.moveToFirst()) return@use DocumentMetadata(null, null)

        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        DocumentMetadata(
            name = nameIndex.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getString),
            size = sizeIndex.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong)
        )
    } ?: DocumentMetadata(null, null)

private const val DEFAULT_DOCUMENT_NAME = "document.pdf"
