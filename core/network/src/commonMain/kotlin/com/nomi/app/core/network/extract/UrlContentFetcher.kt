package com.nomi.app.core.network.extract

import com.nomi.app.core.model.ContentImportError
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/**
 * Downloads a web page and reduces it to readable prose. Runs entirely on the client — there is
 * no backend in the loop — so the fetch is subject to whatever the target site allows.
 */
class UrlContentFetcher(private val client: HttpClient) {

    suspend fun fetch(url: String): ExtractedContent {
        val normalized = normalizeUrl(url) ?: throw ContentImportException(ContentImportError.InvalidUrl)

        val html = try {
            val response = client.get(normalized) {
                header("User-Agent", DESKTOP_USER_AGENT)
                header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            }
            if (!response.status.isSuccess()) {
                throw ContentImportException(response.status.toImportError())
            }
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ContentImportException) {
            throw e
        } catch (e: Exception) {
            throw ContentImportException(ContentImportError.NetworkFailure, e)
        }

        val text = extractReadableText(html)
        if (text.length < MIN_USABLE_TEXT_LENGTH) {
            throw ContentImportException(ContentImportError.NoText)
        }

        return ExtractedContent(
            text = text.truncateForGeneration(),
            suggestedTitle = extractHtmlTitle(html)
        )
    }
}

internal const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

/**
 * A 4xx usually means the address itself is wrong (typo, dead link) while a 5xx is the site
 * failing, so they map to different messages.
 */
private fun HttpStatusCode.toImportError(): ContentImportError =
    if (value in 400..499) ContentImportError.InvalidUrl else ContentImportError.BadResponse

private val HAS_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")
private val LOOKS_LIKE_HOST = Regex("^[^\\s/?#]+\\.[^\\s/?#]+")

/**
 * Accepts what learners actually paste. A bare "example.com/article" gets https:// prepended;
 * anything that isn't http(s) is rejected rather than handed to Ktor, so a `file://` or
 * `javascript:` string can't reach the client.
 */
internal fun normalizeUrl(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null

    val withScheme = when {
        HAS_SCHEME.containsMatchIn(trimmed) -> trimmed
        LOOKS_LIKE_HOST.containsMatchIn(trimmed) -> "https://$trimmed"
        else -> return null
    }

    val scheme = withScheme.substringBefore("://").lowercase()
    if (scheme != "http" && scheme != "https") return null
    if (withScheme.substringAfter("://").isBlank()) return null

    return withScheme
}
