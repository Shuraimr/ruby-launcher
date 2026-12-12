// Unit tests for Turkish-aware search normalisation.
// Türkçe duyarlı arama normalleştirmesi için birim testleri.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTextTest {

    @Test
    fun dottedAndDotlessIAllBecomeI() {
        assertEquals("iiii", SearchText.normalize("Iıiİ"))
        assertEquals("istanbul", SearchText.normalize("İstanbul"))
        assertEquals("isik", SearchText.normalize("IŞIK"))
    }

    @Test
    fun turkishLettersLoseTheirMarks() {
        assertEquals("sguocsguoc", SearchText.normalize("ŞĞÜÖÇşğüöç"))
        assertEquals("cicek sepeti", SearchText.normalize("Çiçek Sepeti"))
    }

    @Test
    fun plainAsciiIsOnlyLowercased() {
        assertEquals("whatsapp", SearchText.normalize("WhatsApp"))
    }
}
