package com.nomi.app.media

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGSize
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.PDFKit.PDFDocument
import platform.PDFKit.PDFPage
import platform.PDFKit.kPDFDisplayBoxMediaBox
import platform.UIKit.UIImageJPEGRepresentation
import kotlin.math.min

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = this.size.toULong())
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val length = this.length.toInt()
    val bytes = ByteArray(length)
    if (length > 0) {
        bytes.usePinned { pinned ->
            platform.posix.memcpy(pinned.addressOf(0), this.bytes, length.toULong())
        }
    }
    return bytes
}

/**
 * PDFKit reads the document's embedded text directly, which is both exact and fast. Scanned
 * PDFs carry no text layer, so those fall through to rendering each page and running Vision
 * OCR over it — the same recognizer the photo import uses.
 */
@OptIn(ExperimentalForeignApi::class)
actual suspend fun extractPdfText(bytes: ByteArray): String = withContext(Dispatchers.Default) {
    // `initWithData:` returns nil for anything that isn't a PDF, but cinterop maps the
    // initializer as non-null, so the header is checked here instead — a nil-backed document
    // would only surface as a crash on first use.
    if (!bytes.hasPdfHeader()) return@withContext ""

    val document = PDFDocument(data = bytes.toNSData())
    if (document.pageCount.toInt() == 0) return@withContext ""

    val embedded = document.string?.trim().orEmpty()
    if (embedded.length >= MIN_EMBEDDED_PDF_TEXT_LENGTH) return@withContext embedded

    val pageCount = min(document.pageCount.toInt(), MAX_PDF_PAGES)
    buildString {
        for (index in 0 until pageCount) {
            val page = document.pageAtIndex(index.toULong()) ?: continue
            val jpeg = page.renderToJpegBytes() ?: continue
            val pageText = recognizeText(jpeg)
            if (pageText.isNotBlank()) {
                append(pageText.trim())
                append("\n\n")
            }
        }
    }.trim().ifBlank { embedded }
}

/**
 * Rasterizes a page for OCR. `thumbnailOfSize` is the documented way to get a `UIImage` from a
 * page; it's asked for a multiple of the page's own size because at 1× the glyphs are too small
 * for Vision to resolve reliably.
 */
@OptIn(ExperimentalForeignApi::class)
private fun PDFPage.renderToJpegBytes(): ByteArray? {
    val box = kPDFDisplayBoxMediaBox
    val size: CValue<CGSize> = boundsForBox(box).useContents {
        val scale = min(
            RENDER_SCALE,
            MAX_RENDER_DIMENSION / maxOf(size.width, size.height).coerceAtLeast(1.0)
        )
        CGSizeMake(size.width * scale, size.height * scale)
    }
    val image = thumbnailOfSize(size, forBox = box)
    return UIImageJPEGRepresentation(image, 0.9)?.toByteArray()
}

/** Every PDF begins with the "%PDF-" magic bytes. */
private fun ByteArray.hasPdfHeader(): Boolean =
    size >= 5 && this[0] == 0x25.toByte() && this[1] == 0x50.toByte() &&
        this[2] == 0x44.toByte() && this[3] == 0x46.toByte() && this[4] == 0x2D.toByte()

private const val RENDER_SCALE = 2.5
private const val MAX_RENDER_DIMENSION = 3000.0
