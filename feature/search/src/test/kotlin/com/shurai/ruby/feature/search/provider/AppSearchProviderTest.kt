// Unit tests for TurkishNormalizer and AppSearchProvider scoring/ordering.
// TurkishNormalizer ve AppSearchProvider puanlama/sıralama birim testleri.
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchProviderTest {

    @Test
    fun turkishNormalizationFoldsCaseAndAccents() {
        assertEquals("istanbul", TurkishNormalizer.normalize("İstanbul"))
        assertEquals("isik", TurkishNormalizer.normalize("Işık"))
        assertEquals("isik", TurkishNormalizer.normalize("ISIK"))
        assertEquals("cgosu cgosu", TurkishNormalizer.normalize("ÇĞÖŞÜ çğöşü"))
        assertEquals("is bankasi", TurkishNormalizer.normalize("İş Bankası"))
        assertEquals("cafe", TurkishNormalizer.normalize("Café"))
    }

    @Test
    fun scoringOrdersExactOverPrefixOverWordStartOverContains() {
        val exact = AppSearchProvider.score("Mail", "mail")
        val prefix = AppSearchProvider.score("Mail Plus", "mail")
        val wordStart = AppSearchProvider.score("Fast Mail", "mail")
        val contains = AppSearchProvider.score("Gmail", "mail")
        val miss = AppSearchProvider.score("Calendar", "mail")

        assertTrue(exact > prefix)
        assertTrue(prefix > wordStart)
        assertTrue(wordStart > contains)
        assertTrue(contains > 0)
        assertEquals(0, miss)
    }

    @Test
    fun turkishAccentInsensitiveMatchingAndRanking() = runTest {
        val apps = listOf(
            app("com.example.contains", "Büyükşehirim"),
            app("com.example.word", "Yeni Şehir"),
            app("com.example.prefix", "Şehir Rehberi"),
            app("com.example.exact", "Şehir"),
            app("com.example.other", "Takvim"),
        )
        val provider = AppSearchProvider(flowOf(apps))

        val results = provider.search("sehir").first().filterIsInstance<SearchResult.App>()
        assertEquals(
            listOf("Şehir", "Şehir Rehberi", "Yeni Şehir", "Büyükşehirim"),
            results.map { it.entry.label },
        )
    }

    @Test
    fun dottedAndDotlessIMatchEachOther() = runTest {
        val apps = listOf(
            app("com.example.ist", "İstanbulkart"),
            app("com.example.isik", "Işıklar"),
            app("com.example.ig", "Instagram"),
        )
        val provider = AppSearchProvider(flowOf(apps))

        val withAsciiI = provider.search("is").first().filterIsInstance<SearchResult.App>()
        val withTurkishI = provider.search("İŞ").first().filterIsInstance<SearchResult.App>()
        val withDotless = provider.search("ISIK").first().filterIsInstance<SearchResult.App>()

        assertEquals(listOf("Işıklar", "İstanbulkart"), withAsciiI.map { it.entry.label })
        assertEquals(listOf("Işıklar", "İstanbulkart"), withTurkishI.map { it.entry.label })
        assertEquals(listOf("Işıklar"), withDotless.map { it.entry.label })
    }

    @Test
    fun blankQueryReturnsEmptyList() = runTest {
        val provider = AppSearchProvider(flowOf(listOf(app("com.example.a", "Ayarlar"))))
        assertTrue(provider.search("   ").first().isEmpty())
    }

    @Test
    fun initialsMatchCamelCaseMultiWordAndTurkishLetters() = runTest {
        val apps = listOf(
            app("com.zhiliaoapp.musically", "TikTok"),
            app("com.google.android.apps.maps", "Google Maps"),
            app("com.example.sehir", "Şehir Rehberi"),
            app("com.example.tt", "Türk Telekom"),
            app("com.example.notes", "Notlar"),
        )
        val provider = AppSearchProvider(flowOf(apps))

        val ttMatches = provider.search("tt").first().filterIsInstance<SearchResult.App>().map { it.entry.label }
        assertTrue("Expected TikTok for 'tt', got $ttMatches", "TikTok" in ttMatches)
        assertTrue("Expected Türk Telekom for 'tt', got $ttMatches", "Türk Telekom" in ttMatches)

        val gmMatches = provider.search("gm").first().filterIsInstance<SearchResult.App>().map { it.entry.label }
        assertEquals(listOf("Google Maps"), gmMatches)

        val srAscii = provider.search("sr").first().filterIsInstance<SearchResult.App>().map { it.entry.label }
        val srTurkish = provider.search("şr").first().filterIsInstance<SearchResult.App>().map { it.entry.label }
        assertEquals(listOf("Şehir Rehberi"), srAscii)
        assertEquals(listOf("Şehir Rehberi"), srTurkish)
    }

    private fun app(pkg: String, label: String) = AppEntry(
        key = AppKey(packageName = pkg, className = "$pkg.Main", userSerial = 0L),
        label = label,
        isWork = false,
    )
}
