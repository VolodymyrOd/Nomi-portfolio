package com.nomi.app.core.network.extract

/**
 * HTML → plain text conversion, in common code so URL import works identically on both
 * platforms without a native parser.
 *
 * This is deliberately a lightweight "readability" pass rather than a real DOM parser: it
 * drops non-content elements, prefers the page's main article container when one exists, and
 * keeps block-level boundaries as newlines. Card generation only needs prose, so a
 * tag-stripping heuristic is enough — and it avoids pulling a parser into every target.
 */

private fun tagBlockRegex(tag: String) = Regex(
    "<$tag\\b[^>]*>.*?</$tag\\s*>",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
)

/** Elements whose text is never page content (code, chrome, navigation). */
private val NON_CONTENT_TAGS = listOf(
    "script", "style", "noscript", "template", "svg", "canvas",
    "iframe", "head", "nav", "footer", "form", "aside"
)

private val NON_CONTENT_BLOCKS = NON_CONTENT_TAGS.map(::tagBlockRegex)

/** Comments, doctypes and CDATA, which the generic tag strip below would leave fragments of. */
private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)

/** Block-level boundaries: collapsing these to spaces would run sentences together. */
private val BLOCK_BOUNDARY = Regex(
    "</?(p|div|section|article|main|br|hr|li|ul|ol|tr|td|th|h[1-6]|blockquote|pre)\\b[^>]*>",
    RegexOption.IGNORE_CASE
)

private val ANY_TAG = Regex("<[^>]+>")
private val WHITESPACE_RUN = Regex("\\s+")
private val HORIZONTAL_SPACE = Regex("[^\\S\\n]+")

private val ARTICLE = tagBlockRegex("article")
private val MAIN = tagBlockRegex("main")
private val BODY = tagBlockRegex("body")

private val TITLE_TAG = Regex(
    "<title\\b[^>]*>(.*?)</title\\s*>",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
)
private val OG_TITLE = Regex(
    "<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']",
    RegexOption.IGNORE_CASE
)

private val NAMED_ENTITIES = mapOf(
    "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
    "nbsp" to " ", "ensp" to " ", "emsp" to " ", "thinsp" to " ", "shy" to "",
    "mdash" to "—", "ndash" to "–", "hellip" to "…", "middot" to "·", "bull" to "•",
    "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”",
    "laquo" to "«", "raquo" to "»", "deg" to "°", "eacute" to "é", "egrave" to "è",
    "agrave" to "à", "ccedil" to "ç", "uuml" to "ü", "ouml" to "ö", "auml" to "ä",
    "szlig" to "ß", "ntilde" to "ñ", "copy" to "©", "reg" to "®", "trade" to "™",
    "euro" to "€", "pound" to "£", "times" to "×", "rarr" to "→", "larr" to "←"
)

private val ENTITY = Regex("&(#[xX]?[0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]{1,31});")

/**
 * Resolves HTML/XML character references. Unknown entities are left verbatim rather than
 * dropped, so text like "AT&T" survives even when it was never escaped properly.
 */
fun decodeHtmlEntities(text: String): String {
    if ('&' !in text) return text
    return ENTITY.replace(text) { match ->
        val body = match.groupValues[1]
        val decoded = when {
            body.startsWith("#x") || body.startsWith("#X") ->
                body.drop(2).toIntOrNull(16)?.let { codePointToString(it) }

            body.startsWith("#") -> body.drop(1).toIntOrNull()?.let { codePointToString(it) }
            else -> NAMED_ENTITIES[body.lowercase()]
        }
        decoded ?: match.value
    }
}

/** Kotlin has no common `Character.toChars`, so surrogate pairs are built by hand. */
private fun codePointToString(codePoint: Int): String? = when {
    codePoint < 0 || codePoint > 0x10FFFF -> null
    codePoint <= 0xFFFF -> codePoint.toChar().toString()
    else -> {
        val offset = codePoint - 0x10000
        val high = (0xD800 + (offset shr 10)).toChar()
        val low = (0xDC00 + (offset and 0x3FF)).toChar()
        "$high$low"
    }
}

/**
 * Extracts the readable prose from an HTML document, one block element per line.
 *
 * Picks the largest `<article>` when the page has one, then falls back to `<main>` and
 * `<body>` — enough to skip most site chrome without a full readability implementation.
 */
fun extractReadableText(html: String): String {
    // HTML is whitespace-insensitive and real pages are hard-wrapped mid-sentence, so every
    // run is collapsed up front. That leaves block tags as the only source of line breaks —
    // otherwise a wrapped paragraph would reach the generator split across several lines.
    val normalized = COMMENT.replace(html.replace(WHITESPACE_RUN, " "), " ")
    val content = pickContentContainer(normalized)

    var text = content
    for (block in NON_CONTENT_BLOCKS) {
        text = block.replace(text, " ")
    }

    return text
        .replace(BLOCK_BOUNDARY, "\n")
        .replace(ANY_TAG, " ")
        .let(::decodeHtmlEntities)
        .replace(HORIZONTAL_SPACE, " ")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}

/**
 * Site chrome lives outside the article container, so narrowing to it first is what makes the
 * result usable. Multiple `<article>` blocks (comment threads, card grids) are common, so the
 * longest one wins; below a floor of real prose the container is treated as a false positive
 * and the whole document is used instead.
 */
private fun pickContentContainer(html: String): String {
    val article = ARTICLE.findAll(html).maxByOrNull { it.value.length }?.value
    if (article != null && article.length >= MIN_CONTAINER_LENGTH) return article

    val main = MAIN.find(html)?.value
    if (main != null && main.length >= MIN_CONTAINER_LENGTH) return main

    return BODY.find(html)?.value ?: html
}

private const val MIN_CONTAINER_LENGTH = 500

/** The page title, preferring Open Graph (usually free of the trailing " | Site name"). */
fun extractHtmlTitle(html: String): String? {
    val raw = OG_TITLE.find(html)?.groupValues?.get(1)
        ?: TITLE_TAG.find(html)?.groupValues?.get(1)
        ?: return null
    return decodeHtmlEntities(raw.replace(ANY_TAG, " "))
        .replace(HORIZONTAL_SPACE, " ")
        .trim()
        .ifBlank { null }
}
