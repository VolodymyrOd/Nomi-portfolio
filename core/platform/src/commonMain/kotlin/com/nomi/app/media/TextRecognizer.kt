package com.nomi.app.media

/**
 * Runs on-device OCR over an encoded image and returns the recognized text.
 */
expect suspend fun recognizeText(imageBytes: ByteArray): String
