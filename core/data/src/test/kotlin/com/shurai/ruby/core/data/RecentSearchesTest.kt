// Unit tests for RecentSearchesRepository pure list rules: capped at 10, deduplicated (case-insensitive),
// newest first, removal, and encode/decode round-trip.
//
// RecentSearchesRepository saf liste kuralları birim testleri: en çok 10, tekrarsız (büyük/küçük harf
// duyarsız), en yeni başta, silme ve kodlama/çözme gidiş-dönüşü.
package com.shurai.ruby.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSearchesTest {

    @Test
    fun capsAtTenKeepingNewestEntriesFirst() {
        var list = emptyList<String>()
        for (i in 1..12) {
            list = RecentSearchesRepository.addQuery(list, "sorgu $i")
        }

        assertEquals(10, list.size)
        assertEquals("sorgu 12", list.first())
        assertEquals("sorgu 3", list.last())
        assertTrue("sorgu 1" !in list)
        assertTrue("sorgu 2" !in list)
    }

    @Test
    fun deduplicatesCaseInsensitivelyAndMovesExistingToFront() {
        var list = listOf("TikTok", "hava durumu", "fatura.pdf")
        list = RecentSearchesRepository.addQuery(list, "tiktok")
        assertEquals(listOf("tiktok", "hava durumu", "fatura.pdf"), list)

        list = RecentSearchesRepository.addQuery(list, "  HAVA DURUMU ")
        assertEquals(listOf("HAVA DURUMU", "tiktok", "fatura.pdf"), list)
    }

    @Test
    fun ignoresBlankQueriesAndSupportsRemovalAndRoundTrip() {
        val base = listOf("Şehir rehberi", "2 + 2,5", "Google Maps")
        assertEquals(base, RecentSearchesRepository.addQuery(base, "   "))

        val removed = RecentSearchesRepository.removeQuery(base, "2 + 2,5")
        assertEquals(listOf("Şehir rehberi", "Google Maps"), removed)

        val encoded = RecentSearchesRepository.encodeHistory(base)
        assertEquals(base, RecentSearchesRepository.decodeHistory(encoded))
    }
}
