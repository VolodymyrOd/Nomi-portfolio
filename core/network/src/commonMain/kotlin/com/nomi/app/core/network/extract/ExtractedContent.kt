package com.nomi.app.core.network.extract

import com.nomi.app.core.model.ContentImportError

/**
 * Source text pulled from an external source (web page, YouTube transcript, PDF), ready to be
 * handed to the deck generator.
 *
 * [suggestedTitle] is the source's own title when it has one — the create-deck screen offers it
 * as the deck name so the learner doesn't have to retype it.
 */
data class ExtractedContent(
    val text: String,
    val suggestedTitle: String? = null
)

/** Import failure carrying a [ContentImportError] the UI maps to a localized string. */
class ContentImportException(
    val error: ContentImportError,
    cause: Throwable? = null
) : Exception(error.name, cause)

/**
 * Below this many characters there isn't enough prose for the generator to find vocabulary in,
 * and the request would just burn a model call. Roughly a short paragraph.
 */
internal const val MIN_USABLE_TEXT_LENGTH = 200

/**
 * Model calls are billed per token and long sources (a book-length PDF, a two-hour transcript)
 * would blow past the context window, so text is truncated at a sentence boundary near the cap.
 */
internal const val MAX_SOURCE_TEXT_LENGTH = 20_000

internal fun String.truncateForGeneration(limit: Int = MAX_SOURCE_TEXT_LENGTH): String {
    if (length <= limit) return this
    val window = substring(0, limit)
    // Prefer cutting at the last sentence end so the model never sees a severed clause.
    val lastBreak = window.lastIndexOfAny(charArrayOf('.', '!', '?', '\n'))
    return if (lastBreak > limit / 2) window.substring(0, lastBreak + 1) else window
}
