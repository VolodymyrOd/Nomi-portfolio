package com.nomi.app.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Android has no PDF text-extraction API, so pages are rasterized with [PdfRenderer] and read
 * with the same on-device OCR the photo import uses.
 */
actual suspend fun extractPdfText(bytes: ByteArray): String = withContext(Dispatchers.IO) {
    // PdfRenderer needs a seekable file descriptor, so the bytes have to land on disk first.
    val file = File.createTempFile("nomi_import_", ".pdf")
    try {
        file.writeBytes(bytes)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val pageCount = min(renderer.pageCount, MAX_PDF_PAGES)
                buildString {
                    for (index in 0 until pageCount) {
                        val bitmap = renderer.renderPage(index)
                        val pageText = try {
                            recognizeText(bitmap)
                        } finally {
                            bitmap.recycle()
                        }
                        if (pageText.isNotBlank()) {
                            append(pageText.trim())
                            append("\n\n")
                        }
                    }
                }.trim()
            }
        }
    } finally {
        file.delete()
    }
}

/**
 * Renders one page to a bitmap sized for OCR.
 *
 * Page dimensions come back in PostScript points (1/72"), so they're scaled up to [RENDER_DPI] —
 * at native size the glyphs are far too small for the recognizer to resolve.
 */
private fun PdfRenderer.renderPage(index: Int): Bitmap = openPage(index).use { page ->
    val scale = (RENDER_DPI / POINTS_PER_INCH)
        .coerceAtMost(MAX_RENDER_DIMENSION.toFloat() / max(page.width, page.height))
    val width = max((page.width * scale).toInt(), 1)
    val height = max((page.height * scale).toInt(), 1)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    // Pages render with a transparent background; without this fill, anti-aliased dark text
    // lands on transparent pixels and OCR accuracy collapses.
    Canvas(bitmap).drawColor(Color.WHITE)
    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    bitmap
}

private const val POINTS_PER_INCH = 72f
private const val RENDER_DPI = 200f
private const val MAX_RENDER_DIMENSION = 3000
