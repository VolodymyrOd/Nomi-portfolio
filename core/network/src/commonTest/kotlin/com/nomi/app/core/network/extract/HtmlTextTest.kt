package com.nomi.app.core.network.extract

import com.nomi.app.core.network.extract.decodeHtmlEntities
import com.nomi.app.core.network.extract.extractHtmlTitle
import com.nomi.app.core.network.extract.extractReadableText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HtmlTextTest {

    @Test
    fun stripsScriptAndStyleBodies() {
        val html = """
            <html><body>
              <style>.a { color: red; }</style>
              <p>Visible prose.</p>
              <script>var x = 1; if (x < 2) alert("hi");</script>
            </body></html>
        """.trimIndent()

        val text = extractReadableText(html)

        assertEquals("Visible prose.", text)
    }

    @Test
    fun keepsBlockBoundariesAsLineBreaks() {
        // Collapsing every tag to a space would produce "First sentenceSecond sentence",
        // which the generator would read as one nonsense word.
        val text = extractReadableText("<body><p>First sentence.</p><p>Second sentence.</p></body>")

        assertEquals("First sentence.\nSecond sentence.", text)
    }

    @Test
    fun prefersArticleOverSurroundingChrome() {
        val filler = "Real body prose that carries the article. ".repeat(20)
        val html = """
            <body>
              <nav>Home Products Pricing Contact</nav>
              <article><p>$filler</p></article>
              <footer>Copyright 2026 Example Inc</footer>
            </body>
        """.trimIndent()

        val text = extractReadableText(html)

        assertTrue(text.startsWith("Real body prose"), text.take(60))
        assertFalse("Pricing" in text, "nav leaked into the extracted text")
        assertFalse("Copyright" in text, "footer leaked into the extracted text")
    }

    @Test
    fun fallsBackToBodyWhenArticleIsTooSmallToBeContent() {
        // Card grids and comment widgets are marked up as <article> too; a tiny one is not
        // the page's content and must not win over the real body.
        val filler = "The genuine page content lives directly in the body here. ".repeat(20)
        val html = "<body><article>Related</article><p>$filler</p></body>"

        val text = extractReadableText(html)

        assertTrue(text.contains("genuine page content"), text.take(80))
    }

    @Test
    fun decodesNamedNumericAndHexEntities() {
        assertEquals("Tom & Jerry", decodeHtmlEntities("Tom &amp; Jerry"))
        assertEquals("it's", decodeHtmlEntities("it&#39;s"))
        assertEquals("café", decodeHtmlEntities("caf&#xe9;"))
        assertEquals("a—b", decodeHtmlEntities("a&mdash;b"))
    }

    @Test
    fun decodesAstralEntitiesAsSurrogatePairs() {
        assertEquals("😀", decodeHtmlEntities("&#x1F600;"))
    }

    @Test
    fun leavesUnknownEntitiesAlone() {
        // Unescaped ampersands are common in real pages; dropping them would corrupt words.
        assertEquals("AT&T &notreal; x", decodeHtmlEntities("AT&T &notreal; x"))
    }

    @Test
    fun readsTitlePreferringOpenGraph() {
        val html = """
            <head>
              <title>Article name | Example Site</title>
              <meta property="og:title" content="Article name">
            </head><body>x</body>
        """.trimIndent()

        assertEquals("Article name", extractHtmlTitle(html))
    }

    @Test
    fun fallsBackToTitleTagAndDecodesIt() {
        assertEquals("Tom & Jerry", extractHtmlTitle("<html><head><title>Tom &amp; Jerry</title></head></html>"))
    }

    @Test
    fun returnsNullTitleWhenAbsent() {
        assertNull(extractHtmlTitle("<html><body><p>no title here</p></body></html>"))
    }

    @Test
    fun collapsesWhitespaceWithoutMergingParagraphs() {
        val text = extractReadableText("<body><p>a\n\n   b</p>\n\n\n<p>c</p></body>")

        assertEquals("a b\nc", text)
    }
}
