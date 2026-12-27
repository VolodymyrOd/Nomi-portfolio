package com.nomi.app.core.network.extract

import com.nomi.app.core.model.ContentImportError
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Pulls a YouTube video's caption track and flattens it into plain text.
 *
 * A video isn't text, so the transcript is the only thing worth generating cards from. There is
 * no official captions API for third-party clients, so this walks the same path the web player
 * does: load the watch page, read `captionTracks` out of the embedded player response, then
 * fetch the track's own URL.
 *
 * That path is unofficial and YouTube changes it periodically. Every step is therefore written
 * to fail soft — a shape we don't recognize surfaces as [ContentImportError.NoTranscript]
 * rather than an exception — and the track body is parsed from two formats (json3 first, the
 * older XML second) so one of them breaking doesn't take the feature down.
 */
class YouTubeTranscriptFetcher(private val client: HttpClient) {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * [preferredLanguageCode] is the deck's learning language; a track in that language is worth
     * far more than the default one, since the whole point is vocabulary in that language.
     */
    suspend fun fetch(url: String, preferredLanguageCode: String): ExtractedContent {
        val videoId = extractYouTubeVideoId(url)
            ?: throw ContentImportException(ContentImportError.InvalidYouTubeUrl)

        val watchPage = getText("https://www.youtube.com/watch?v=$videoId&hl=en")
        val tracks = parseCaptionTracks(watchPage)
        if (tracks.isEmpty()) throw ContentImportException(ContentImportError.NoTranscript)

        val track = pickTrack(tracks, preferredLanguageCode)
        val text = fetchTrackText(track.baseUrl)

        if (text.length < MIN_USABLE_TEXT_LENGTH) {
            throw ContentImportException(ContentImportError.NoTranscript)
        }

        return ExtractedContent(
            text = text.truncateForGeneration(),
            suggestedTitle = parseVideoTitle(watchPage)
        )
    }

    private suspend fun getText(url: String): String = try {
        val response = client.get(url) {
            header("User-Agent", DESKTOP_USER_AGENT)
            header("Accept-Language", "en-US,en;q=0.9")
            // Skips the EU consent interstitial, which otherwise replaces the watch page
            // with a cookie wall containing no player response at all.
            header("Cookie", "CONSENT=YES+cb")
        }
        if (!response.status.isSuccess()) {
            throw ContentImportException(ContentImportError.BadResponse)
        }
        response.bodyAsText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: ContentImportException) {
        throw e
    } catch (e: Exception) {
        throw ContentImportException(ContentImportError.NetworkFailure, e)
    }

    /**
     * Reads the caption track list out of the watch page's inlined player response.
     *
     * The array is located by key and then bracket-matched rather than regex-captured: track
     * entries nest their own arrays (`"name":{"runs":[…]}`), which a non-greedy `\[.*?]`
     * would truncate. Handing the exact substring to the JSON parser also means YouTube's
     * `&`-escaped URLs get unescaped for free.
     */
    private fun parseCaptionTracks(watchPage: String): List<CaptionTrack> {
        val key = "\"captionTracks\":"
        val keyIndex = watchPage.indexOf(key)
        if (keyIndex < 0) return emptyList()

        val arrayStart = watchPage.indexOf('[', keyIndex + key.length)
        if (arrayStart < 0) return emptyList()

        val arrayJson = extractBalancedJson(watchPage, arrayStart) ?: return emptyList()
        return try {
            json.decodeFromString<List<CaptionTrack>>(arrayJson)
                .filter { it.baseUrl.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Manually written captions are cleaner than ASR output (punctuation, no transcription
     * errors), so within the preferred language a human track wins; only then do we widen to
     * other languages.
     */
    private fun pickTrack(tracks: List<CaptionTrack>, preferredLanguageCode: String): CaptionTrack {
        val preferred = preferredLanguageCode.substringBefore('-').lowercase()
        fun CaptionTrack.matchesPreferred() =
            languageCode.substringBefore('-').lowercase() == preferred

        fun CaptionTrack.isManual() = kind != "asr"

        return tracks.firstOrNull { it.matchesPreferred() && it.isManual() }
            ?: tracks.firstOrNull { it.matchesPreferred() }
            ?: tracks.firstOrNull { it.isManual() }
            ?: tracks.first()
    }

    /** Tries the modern json3 format, then the legacy XML one the same URL serves by default. */
    private suspend fun fetchTrackText(baseUrl: String): String {
        val separator = if ('?' in baseUrl) "&" else "?"

        val json3 = runCatching { getText("$baseUrl${separator}fmt=json3") }.getOrNull()
        parseJson3Transcript(json3).takeIf { it.isNotBlank() }?.let { return it }

        val xml = runCatching { getText(baseUrl) }.getOrNull()
        parseXmlTranscript(xml).takeIf { it.isNotBlank() }?.let { return it }

        throw ContentImportException(ContentImportError.NoTranscript)
    }

    private fun parseJson3Transcript(body: String?): String {
        if (body.isNullOrBlank()) return ""
        val response = try {
            json.decodeFromString<Json3Transcript>(body)
        } catch (_: Exception) {
            return ""
        }
        return response.events
            .orEmpty()
            .mapNotNull { event ->
                event.segs.orEmpty()
                    .mapNotNull { it.utf8 }
                    .joinToString("")
                    .trim()
                    .ifBlank { null }
            }
            .joinToString(" ")
            .normalizeTranscriptWhitespace()
    }

    /**
     * Legacy format: `<text start="0" dur="1.5">line</text>`. Its bodies are entity-escaped
     * twice (`&amp;#39;` for an apostrophe), hence the second decode pass.
     */
    private fun parseXmlTranscript(body: String?): String {
        if (body.isNullOrBlank()) return ""
        return TEXT_ELEMENT.findAll(body)
            .map { decodeHtmlEntities(decodeHtmlEntities(it.groupValues[1])).trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .normalizeTranscriptWhitespace()
    }

    /**
     * Captions arrive as timed fragments, so they carry hard line breaks mid-sentence plus
     * bracketed sound cues ("[Music]") that would otherwise become vocabulary candidates.
     */
    private fun String.normalizeTranscriptWhitespace(): String = this
        .replace(SOUND_CUE, " ")
        .replace(WHITESPACE_RUN, " ")
        .trim()

    private fun parseVideoTitle(watchPage: String): String? =
        extractHtmlTitle(watchPage)?.removeSuffix(" - YouTube")?.trim()?.ifBlank { null }

    @Serializable
    private data class CaptionTrack(
        val baseUrl: String = "",
        val languageCode: String = "",
        /** "asr" marks an auto-generated track; absent on manually written captions. */
        val kind: String? = null
    )

    @Serializable
    private data class Json3Transcript(val events: List<Json3Event>? = null)

    @Serializable
    private data class Json3Event(val segs: List<Json3Segment>? = null)

    @Serializable
    private data class Json3Segment(val utf8: String? = null)
}

private val TEXT_ELEMENT = Regex(
    "<text\\b[^>]*>(.*?)</text\\s*>",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
)
private val SOUND_CUE = Regex("\\[[^\\]]{1,40}]")
private val WHITESPACE_RUN = Regex("\\s+")

private val VIDEO_ID = Regex(
    "(?:v=|/shorts/|/embed/|/live/|/v/|youtu\\.be/)([A-Za-z0-9_-]{11})"
)

/**
 * Pulls the 11-character video id out of any of the URL shapes YouTube hands out: watch links,
 * share links, Shorts, embeds and live URLs.
 */
fun extractYouTubeVideoId(url: String): String? {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return null
    VIDEO_ID.find(trimmed)?.let { return it.groupValues[1] }
    // A bare id pasted on its own.
    return trimmed.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
}

/**
 * Returns the JSON array or object starting at [startIndex], tracking nesting depth while
 * skipping over string literals so brackets inside values don't affect the count.
 */
internal fun extractBalancedJson(source: String, startIndex: Int): String? {
    val opening = source.getOrNull(startIndex)
    if (opening != '[' && opening != '{') return null

    var depth = 0
    var inString = false
    var escaped = false

    for (i in startIndex until source.length) {
        val c = source[i]
        if (inString) {
            when {
                escaped -> escaped = false
                c == '\\' -> escaped = true
                c == '"' -> inString = false
            }
            continue
        }
        when (c) {
            '"' -> inString = true
            '[', '{' -> depth++
            ']', '}' -> {
                depth--
                if (depth == 0) return source.substring(startIndex, i + 1)
            }
        }
    }
    return null
}
