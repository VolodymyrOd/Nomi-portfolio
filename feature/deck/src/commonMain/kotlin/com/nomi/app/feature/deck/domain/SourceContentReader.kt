package com.nomi.app.feature.deck.domain

import com.nomi.app.core.network.extract.ExtractedContent
import com.nomi.app.core.network.extract.UrlContentFetcher
import com.nomi.app.core.network.extract.YouTubeTranscriptFetcher
import com.nomi.app.core.network.extract.extractPdfContent
import com.nomi.app.media.recognizeText as recognizeTextOnDevice

/**
 * Pulls the raw text out of a card source. The four readers sit behind one seam so the
 * generation pipeline can be exercised without a camera frame, a network or a PDF parser.
 *
 * The fetching methods throw `ContentImportException` when the source itself is unusable.
 */
interface SourceContentReader {
    /** On-device OCR over a photographed page. */
    suspend fun recognizeText(image: ByteArray): String

    suspend fun fetchPage(url: String): ExtractedContent

    /** The caption track in [languageCode] where the video has one. */
    suspend fun fetchTranscript(url: String, languageCode: String): ExtractedContent

    suspend fun extractPdf(bytes: ByteArray, fileName: String?): ExtractedContent
}

class DefaultSourceContentReader(
    private val urlContentFetcher: UrlContentFetcher,
    private val youTubeTranscriptFetcher: YouTubeTranscriptFetcher
) : SourceContentReader {

    override suspend fun recognizeText(image: ByteArray): String = recognizeTextOnDevice(image)

    override suspend fun fetchPage(url: String): ExtractedContent = urlContentFetcher.fetch(url)

    override suspend fun fetchTranscript(url: String, languageCode: String): ExtractedContent =
        youTubeTranscriptFetcher.fetch(url, languageCode)

    override suspend fun extractPdf(bytes: ByteArray, fileName: String?): ExtractedContent =
        extractPdfContent(bytes, fileName)
}
