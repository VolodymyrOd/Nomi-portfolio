package com.nomi.app.media

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedText
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = this.size.toULong())
}

@OptIn(ExperimentalForeignApi::class)
actual suspend fun recognizeText(imageBytes: ByteArray): String = withContext(Dispatchers.Default) {
    val imageData = imageBytes.toNSData()

    suspendCancellableCoroutine { continuation ->
        val request = VNRecognizeTextRequest { request, _ ->
            val text = request?.results
                ?.filterIsInstance<VNRecognizedTextObservation>()
                ?.mapNotNull { (it.topCandidates(1u).firstOrNull() as? VNRecognizedText)?.string }
                ?.joinToString("\n")
                .orEmpty()
            if (continuation.isActive) continuation.resume(text)
        }
        request.recognitionLevel = VNRequestTextRecognitionLevelAccurate
        request.usesLanguageCorrection = true

        // The data-based handler reads EXIF orientation from the image itself,
        // unlike the CGImage-based one which assumes upright pixels.
        val handler = VNImageRequestHandler(data = imageData, options = emptyMap<Any?, Any?>())
        handler.performRequests(listOf(request), null)
    }
}
