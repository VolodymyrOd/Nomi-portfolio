package com.nomi.app.core.network.extract

import com.nomi.app.core.network.extract.extractBalancedJson
import com.nomi.app.core.network.extract.extractYouTubeVideoId
import com.nomi.app.core.network.extract.normalizeUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ContentImportParsingTest {

    @Test
    fun acceptsUrlsWithAndWithoutScheme() {
        assertEquals("https://example.com/a", normalizeUrl("https://example.com/a"))
        assertEquals("http://example.com/a", normalizeUrl("http://example.com/a"))
        assertEquals("https://example.com/a", normalizeUrl("example.com/a"))
        assertEquals("https://example.com/a", normalizeUrl("  example.com/a  "))
    }

    @Test
    fun rejectsNonHttpSchemes() {
        // These must never reach the HTTP client, whatever the learner pastes.
        assertNull(normalizeUrl("file:///etc/passwd"))
        assertNull(normalizeUrl("javascript:alert(1)"))
        assertNull(normalizeUrl("ftp://example.com/a"))
    }

    @Test
    fun rejectsInputThatIsNotAnAddress() {
        assertNull(normalizeUrl(""))
        assertNull(normalizeUrl("   "))
        assertNull(normalizeUrl("just some words"))
        assertNull(normalizeUrl("https://"))
    }

    @Test
    fun readsVideoIdFromEveryYouTubeUrlShape() {
        val id = "dQw4w9WgXcQ"
        assertEquals(id, extractYouTubeVideoId("https://www.youtube.com/watch?v=$id"))
        assertEquals(id, extractYouTubeVideoId("https://www.youtube.com/watch?v=$id&t=42s"))
        assertEquals(id, extractYouTubeVideoId("https://youtu.be/$id"))
        assertEquals(id, extractYouTubeVideoId("https://www.youtube.com/shorts/$id"))
        assertEquals(id, extractYouTubeVideoId("https://www.youtube.com/embed/$id"))
        assertEquals(id, extractYouTubeVideoId("https://www.youtube.com/live/$id"))
        assertEquals(id, extractYouTubeVideoId("  $id  "))
    }

    @Test
    fun rejectsLinksThatCarryNoVideoId() {
        assertNull(extractYouTubeVideoId("https://www.youtube.com/"))
        assertNull(extractYouTubeVideoId("https://example.com/article"))
        assertNull(extractYouTubeVideoId(""))
    }

    @Test
    fun balancedScanKeepsNestedArrays() {
        // Caption tracks nest their own arrays under "name"; a non-greedy regex would cut the
        // array short at the first inner ']' and lose every track after the first.
        val source = """prefix {"captionTracks":[{"baseUrl":"u1","name":{"runs":[{"text":"English"}]}},{"baseUrl":"u2"}]} suffix"""
        val start = source.indexOf('[')

        val extracted = extractBalancedJson(source, start)

        assertEquals("""[{"baseUrl":"u1","name":{"runs":[{"text":"English"}]}},{"baseUrl":"u2"}]""", extracted)
    }

    @Test
    fun balancedScanIgnoresBracketsInsideStrings() {
        val source = """[{"baseUrl":"https://x/y?a=]&b=["}]"""

        assertEquals(source, extractBalancedJson(source, 0))
    }

    @Test
    fun balancedScanIgnoresEscapedQuotes() {
        val source = """[{"name":"a \" ] b"}]"""

        assertEquals(source, extractBalancedJson(source, 0))
    }

    @Test
    fun balancedScanReturnsNullWhenUnterminatedOrNotAnOpener() {
        assertNull(extractBalancedJson("""[{"a":1}""", 0))
        assertNull(extractBalancedJson("""not json""", 0))
    }
}
