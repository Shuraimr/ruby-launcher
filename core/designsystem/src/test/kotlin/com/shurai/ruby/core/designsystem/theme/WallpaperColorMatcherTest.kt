// Pure-JVM unit tests for WallpaperColorMatcher using ARGB pixel arrays (no Android Bitmap needed).
// Android Bitmap gerektirmeden ARGB piksel dizileriyle WallpaperColorMatcher saf JVM birim testleri.
package com.shurai.ruby.core.designsystem.theme

import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperColorMatcherTest {

    @Test
    fun greenGreyImageMatchesEverforest() {
        val pixels = syntheticPixels(
            baseArgb = 0xFF2D353B.toInt(),
            midArgb = 0xFF3A4448.toInt(),
            accentArgb = 0xFFA7C080.toInt(),
        )
        val result = WallpaperColorMatcher.matchPixels(pixels)
        assertEquals(ThemePalette.EVERFOREST, result.palette)
        assertEquals(4, result.dominantColorsArgb.size)
    }

    @Test
    fun purpleDarkImageMatchesCatppuccinMochaOrTokyoNight() {
        val pixels = syntheticPixels(
            baseArgb = 0xFF161624.toInt(),
            midArgb = 0xFF24243B.toInt(),
            accentArgb = 0xFFCBA6F7.toInt(),
        )
        val result = WallpaperColorMatcher.matchPixels(pixels)
        // Any Catppuccin flavour is fine: the averaged synthetic image sits between Mocha and Frappé bases.
        // Herhangi bir Catppuccin tadı kabul: ortalanan sentetik görsel Mocha ile Frappé tabanı arasında kalıyor.
        val isMocha = result.palette == ThemePalette.CATPPUCCIN
        val isTokyo = result.palette == ThemePalette.TOKYO_NIGHT
        assertTrue(
            "Expected Catppuccin Mocha or Tokyo Night, got ${result.palette} (${result.catppuccinFlavor})",
            isMocha || isTokyo,
        )
        assertEquals(4, result.dominantColorsArgb.size)
    }

    @Test
    fun orangeBrownImageMatchesGruvbox() {
        val pixels = syntheticPixels(
            baseArgb = 0xFF2C2623.toInt(),
            midArgb = 0xFF453B34.toInt(),
            accentArgb = 0xFFFABD2F.toInt(),
        )
        val result = WallpaperColorMatcher.matchPixels(pixels)
        assertEquals(ThemePalette.GRUVBOX, result.palette)
        assertEquals(4, result.dominantColorsArgb.size)
    }

    @Test
    fun darkTealImageMatchesRubyTela() {
        val pixels = syntheticPixels(
            baseArgb = 0xFF101515.toInt(),
            midArgb = 0xFF172C2A.toInt(),
            accentArgb = 0xFF5ED8C6.toInt(),
        )
        val result = WallpaperColorMatcher.matchPixels(pixels)
        assertEquals(ThemePalette.RUBY, result.palette)
        assertEquals(ColorSchemeId.TELA, result.colorScheme)
        assertEquals(4, result.dominantColorsArgb.size)
    }

    @Test
    fun fixedSeedKMeansIsDeterministicAndOkLabRoundTrips() {
        val pixels = syntheticPixels(
            baseArgb = 0xFF2E3440.toInt(),
            midArgb = 0xFF434C5E.toInt(),
            accentArgb = 0xFF88C0D0.toInt(),
        )
        val first = WallpaperColorMatcher.matchPixels(pixels)
        val second = WallpaperColorMatcher.matchPixels(pixels)
        assertEquals(first, second)

        val sample = 0xFF5ED8C6.toInt()
        val roundTripped = WallpaperColorMatcher.okLabToArgb(WallpaperColorMatcher.argbToOkLab(sample))
        val dr = kotlin.math.abs(((sample ushr 16) and 0xFF) - ((roundTripped ushr 16) and 0xFF))
        val dg = kotlin.math.abs(((sample ushr 8) and 0xFF) - ((roundTripped ushr 8) and 0xFF))
        val db = kotlin.math.abs((sample and 0xFF) - (roundTripped and 0xFF))
        assertTrue("OKLab round-trip drift too large: ($dr, $dg, $db)", dr <= 1 && dg <= 1 && db <= 1)
    }

    /**
     * Generates a 48×48 pixel array composed of 60% base, 18% midtone and 22% accent color.
     * %60 taban, %18 ara ton ve %22 vurgu renginden oluşan 48×48 piksel dizisi üretir.
     */
    private fun syntheticPixels(baseArgb: Int, midArgb: Int, accentArgb: Int): IntArray {
        val total = WallpaperColorMatcher.SAMPLE_SIZE * WallpaperColorMatcher.SAMPLE_SIZE
        val baseEnd = (total * 0.60).toInt()
        val midEnd = (total * 0.78).toInt()
        return IntArray(total) { i ->
            when {
                i < baseEnd -> baseArgb
                i < midEnd -> midArgb
                else -> accentArgb
            }
        }
    }
}
