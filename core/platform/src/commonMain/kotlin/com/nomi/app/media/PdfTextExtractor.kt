package com.nomi.app.media

/**
 * Extracts the text of a PDF from its raw bytes, or returns an empty string when the document
 * can't be read.
 *
 * iOS gets this from PDFKit directly. Android has no text-extraction API at all — only
 * `PdfRenderer`, which rasterizes — so the Android implementation renders each page and runs the
 * same on-device OCR the photo import already uses. That keeps the feature dependency-free at
 * the cost of being slower than a native parser; it also means scanned, image-only PDFs work on
 * both platforms, which a pure text extractor wouldn't handle.
 */
expect suspend fun extractPdfText(bytes: ByteArray): String

/**
 * Long documents are capped: past this the import stops being interactive (OCR runs per page on
 * Android) and the text is truncated for the model anyway.
 */
internal const val MAX_PDF_PAGES = 30

/**
 * A PDF whose embedded text layer is shorter than this is treated as scanned and read with OCR
 * instead. Matches the importer's minimum usable text length.
 */
internal const val MIN_EMBEDDED_PDF_TEXT_LENGTH = 200
