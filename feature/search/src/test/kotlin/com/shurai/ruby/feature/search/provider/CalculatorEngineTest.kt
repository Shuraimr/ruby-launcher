// Unit tests for CalculatorEngine parsing, BigDecimal precision, Turkish formatting and CalculatorSearchProvider.
// CalculatorEngine ayrıştırma, BigDecimal hassasiyeti, Türkçe biçimlendirme ve CalculatorSearchProvider birim testleri.
package com.shurai.ruby.feature.search.provider

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CalculatorEngineTest {

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val enLocale = Locale.US

    @Test
    fun basicArithmeticAndOperatorPrecedence() {
        assertEval("2 + 3 * 4", "14")
        assertEval("(2 + 3) * 4", "20")
        assertEval("10 - 3 - 2", "5")
        assertEval("20 / 4 / 2", "2.5")
        assertEval("6 × 7", "42")
        assertEval("42 ÷ 6", "7")
        assertEval("2(3 + 4)", "14")
    }

    @Test
    fun unaryMinusAndRightAssociativePower() {
        assertEval("-2^2", "-4")
        assertEval("(-2)^2", "4")
        assertEval("2^3^2", "512")
        assertEval("2^-3", "0.125")
        assertEval("9^0.5", "3")
    }

    @Test
    fun percentPostfixAndBinaryModulo() {
        assertEval("50%", "0.5")
        assertEval("200 * 15%", "30")
        assertEval("50% + 0,5", "1")
        assertEval("10 % 3", "1")
        assertEval("10 % (1 + 2)", "1")
    }

    @Test
    fun turkishDecimalCommaAndThousandsSeparators() {
        assertEval("3,5 + 1,2", "4.7")
        assertEval("1.234,5 + 0,5", "1235")
        assertEval("0,1 + 0,2", "0.3")
        assertEval("1000 + 234,5", "1234.5")
    }

    @Test
    fun formatsForTurkishAndEnglishLocales() {
        val value = CalculatorEngine.evaluate("1000 + 234,5")
        assertNotNull(value)
        assertEquals("1.234,5", CalculatorEngine.format(value!!, trLocale))
        assertEquals("1,234.5", CalculatorEngine.format(value, enLocale))

        val negativeZero = CalculatorEngine.evaluate("0 * -5")
        assertNotNull(negativeZero)
        assertEquals("0", CalculatorEngine.format(negativeZero!!, trLocale))
    }

    @Test
    fun rejectsNonMathPlainNumbersAndErrors() {
        assertNull(CalculatorEngine.evaluate(""))
        assertNull(CalculatorEngine.evaluate("   "))
        assertNull(CalculatorEngine.evaluate("12345"))
        assertNull(CalculatorEngine.evaluate("+905321234567"))
        assertNull(CalculatorEngine.evaluate("-5"))
        assertNull(CalculatorEngine.evaluate("3,14"))
        assertNull(CalculatorEngine.evaluate("(42)"))
        assertNull(CalculatorEngine.evaluate("2 + a"))
        assertNull(CalculatorEngine.evaluate("10 / 0"))
        assertNull(CalculatorEngine.evaluate("10 % 0"))
        assertNull(CalculatorEngine.evaluate("0^-1"))
        assertNull(CalculatorEngine.evaluate("(-4)^0.5"))
        assertNull(CalculatorEngine.evaluate("2 + * 3"))
        assertNull(CalculatorEngine.evaluate("(2 + 3"))
        assertNull(CalculatorEngine.evaluate("2 + 3)"))
        assertNull(CalculatorEngine.evaluate("2^99999"))
    }

    @Test
    fun providerEmitsFormattedResultAndSkipsInvalidQueries() = runTest {
        val provider = CalculatorSearchProvider(localeProvider = { trLocale })

        val results = provider.search("1000 + 234,5").first()
        assertEquals(1, results.size)
        val calc = results.first() as SearchResult.Calculator
        assertEquals("1000 + 234,5", calc.expression)
        assertEquals("1.234,5", calc.formattedValue)

        assertTrue(provider.search("whatsapp").first().isEmpty())
        assertTrue(provider.search("1 / 0").first().isEmpty())
    }

    private fun assertEval(expression: String, expected: String) {
        val actual = CalculatorEngine.evaluate(expression)
        assertNotNull("Expected value for: $expression", actual)
        assertEquals(
            "Mismatch for: $expression",
            0,
            BigDecimal(expected).compareTo(actual),
        )
    }
}
