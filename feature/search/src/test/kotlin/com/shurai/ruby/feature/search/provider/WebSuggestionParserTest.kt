// Unit tests for WebSuggestionParser (Google Firefox client & DuckDuckGo autocomplete JSON).
// WebSuggestionParser birim testleri (Google Firefox istemcisi ve DuckDuckGo öneri JSON ayrıştırma).
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.WebSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebSuggestionParserTest {

    @Test
    fun parsesGoogleFirefoxResponseAndCapsAtFour() {
        val googleJson = """
            [
              "hava",
              [
                "hava",
                "hava durumu",
                "hava durumu istanbul",
                "Hava Durumu",
                "hava durumu ankara",
                "hava durumu izmir",
                "havaalanı"
              ]
            ]
        """.trimIndent()

        val parsed = WebSuggestionParser.parse(
            engine = WebSearchEngine.GOOGLE,
            body = googleJson,
            originalQuery = "hava",
        )
        assertEquals(
            listOf(
                "hava durumu",
                "hava durumu istanbul",
                "hava durumu ankara",
                "hava durumu izmir",
            ),
            parsed,
        )
    }

    @Test
    fun parsesDuckDuckGoResponseWithTurkishCharsAndDeduplicates() {
        val ddgJson = """
            [
              {"phrase": "kotlin"},
              {"phrase": "kotlin coroutines"},
              {"phrase": "kotlin flow"},
              {"phrase": "Kotlin Flow"},
              {"phrase": "kotlin türkçe kaynak"},
              {"phrase": "kotlin compose"},
              {"phrase": "kotlin multiplatform"}
            ]
        """.trimIndent()

        val parsed = WebSuggestionParser.parse(
            engine = WebSearchEngine.DUCKDUCKGO,
            body = ddgJson,
            originalQuery = "kotlin",
        )
        assertEquals(
            listOf(
                "kotlin coroutines",
                "kotlin flow",
                "kotlin türkçe kaynak",
                "kotlin compose",
            ),
            parsed,
        )
    }

    @Test
    fun malformedJsonAndUnsupportedEnginesReturnEmptyList() {
        assertTrue(WebSuggestionParser.parseGoogle("{not an array").isEmpty())
        assertTrue(WebSuggestionParser.parseDuckDuckGo("garbage").isEmpty())
        assertTrue(WebSuggestionParser.parse(WebSearchEngine.STARTPAGE, """["q",["a"]]""").isEmpty())
        assertTrue(WebSuggestionParser.parse(WebSearchEngine.BING, """[{"phrase":"a"}]""").isEmpty())
    }
}
