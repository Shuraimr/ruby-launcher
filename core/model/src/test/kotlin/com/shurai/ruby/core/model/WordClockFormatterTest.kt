// Unit tests for WordClockFormatter: verifies Turkish 5-minute spoken time rules (vowel harmony,
// consonant softening, Turkish dotted-I capitalization, hour rollover) and English fallback.
//
// WordClockFormatter birim testleri: Türkçe 5 dakikalık sözle saat kurallarını (ünlü uyumu,
// ünsüz yumuşaması, İ büyük harfi, saat devri) ve İngilizce yedeğini doğrular.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WordClockFormatterTest {

    @Test
    fun turkishSpecExamplesMatchExactly() {
        assertEquals("Saat yedi", WordClockFormatter.formatTurkish(7, 0))
        assertEquals("Yediyi on geçiyor", WordClockFormatter.formatTurkish(7, 10))
        assertEquals("Yedi buçuk", WordClockFormatter.formatTurkish(7, 30))
        assertEquals("Sekize çeyrek var", WordClockFormatter.formatTurkish(7, 45))
    }

    @Test
    fun turkishAllFiveMinuteStepsAndGrammarEdgeCases() {
        assertEquals("Saat on iki", WordClockFormatter.formatTurkish(0, 0))
        assertEquals("Saat on iki", WordClockFormatter.formatTurkish(12, 0))
        assertEquals("Yediyi beş geçiyor", WordClockFormatter.formatTurkish(7, 5))
        assertEquals("Yediyi çeyrek geçiyor", WordClockFormatter.formatTurkish(7, 15))
        assertEquals("Yediyi yirmi geçiyor", WordClockFormatter.formatTurkish(7, 20))
        assertEquals("Yediyi yirmi beş geçiyor", WordClockFormatter.formatTurkish(7, 25))
        assertEquals("Sekize yirmi beş var", WordClockFormatter.formatTurkish(7, 35))
        assertEquals("Sekize yirmi var", WordClockFormatter.formatTurkish(7, 40))
        assertEquals("Sekize on var", WordClockFormatter.formatTurkish(7, 50))
        assertEquals("Sekize beş var", WordClockFormatter.formatTurkish(7, 55))

        // Consonant softening: dört -> dördü / dörde.
        assertEquals("Dördü çeyrek geçiyor", WordClockFormatter.formatTurkish(4, 15))
        assertEquals("Dörde çeyrek var", WordClockFormatter.formatTurkish(3, 45))

        // Turkish dotted İ capitalization: ikiyi -> İkiyi, ikiye -> İkiye.
        assertEquals("İkiyi beş geçiyor", WordClockFormatter.formatTurkish(2, 5))
        assertEquals("İkiye on var", WordClockFormatter.formatTurkish(1, 50))
        assertEquals("İki buçuk", WordClockFormatter.formatTurkish(14, 30))

        // Nearest 5-minute rounding & rollover into next hour.
        assertEquals("Saat yedi", WordClockFormatter.formatTurkish(7, 2))
        assertEquals("Yediyi beş geçiyor", WordClockFormatter.formatTurkish(7, 3))
        assertEquals("Saat sekiz", WordClockFormatter.formatTurkish(7, 58))
        assertEquals("Saat bir", WordClockFormatter.formatTurkish(12, 59))
    }

    @Test
    fun englishSpokenClockWorks() {
        assertEquals("Seven o\u2019clock", WordClockFormatter.formatEnglish(7, 0))
        assertEquals("Ten past seven", WordClockFormatter.formatEnglish(7, 10))
        assertEquals("Half past seven", WordClockFormatter.formatEnglish(7, 30))
        assertEquals("Quarter to eight", WordClockFormatter.formatEnglish(7, 45))
    }
}
