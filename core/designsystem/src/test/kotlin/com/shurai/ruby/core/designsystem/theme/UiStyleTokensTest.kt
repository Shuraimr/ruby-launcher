// Pure JVM unit tests for Task 12 UI Style tokens: corner strength -> radius mapping (MATERIAL
// vs FIXED, Expressive vs Classic), density multipliers & >= 44 dp touch target floor, static
// backdrop crop rectangle math, container saturation tone derivation, and button color roles.
//
// Görev 12 Arayüz stili token'ları için saf JVM birim testleri: köşe gücü → yarıçap eşlemesi
// (MATERIAL ve FIXED, İfadeli ve Klasik), yoğunluk çarpanı ve >= 44 dp dokunma hedefi tabanı,
// statik arka plan kırpma dikdörtgeni hesabı, kap doygunluğu ve düğme rengi rolleri.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.wallpaper.BackdropCropMath
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class UiStyleTokensTest {

    @Test
    fun cornerStrengthMappingCoversMaterialFixedAndClassic() {
        // 0 always sharp across both MATERIAL and FIXED
        assertEquals(0f, computeCornerRadiusDp(24f, CornerStyle.MATERIAL, 0, UiStyle.EXPRESSIVE), 0.001f)
        assertEquals(0f, computeCornerRadiusDp(24f, CornerStyle.FIXED, 0, UiStyle.EXPRESSIVE), 0.001f)

        // MATERIAL at strength 50 reproduces today's exact base radius (1.0x)
        assertEquals(24f, computeCornerRadiusDp(24f, CornerStyle.MATERIAL, 50, UiStyle.EXPRESSIVE), 0.001f)
        assertEquals(12f, computeCornerRadiusDp(12f, CornerStyle.MATERIAL, 50, UiStyle.EXPRESSIVE), 0.001f)

        // MATERIAL at strength 100 scales up to 1.5x
        assertEquals(36f, computeCornerRadiusDp(24f, CornerStyle.MATERIAL, 100, UiStyle.EXPRESSIVE), 0.001f)

        // FIXED applies the exact same uniform radius regardless of component baseDp
        val fixed50Small = computeCornerRadiusDp(12f, CornerStyle.FIXED, 50, UiStyle.EXPRESSIVE)
        val fixed50Large = computeCornerRadiusDp(28f, CornerStyle.FIXED, 50, UiStyle.EXPRESSIVE)
        assertEquals(16f, fixed50Small, 0.001f)
        assertEquals(fixed50Small, fixed50Large, 0.001f)
        assertEquals(32f, computeCornerRadiusDp(28f, CornerStyle.FIXED, 100, UiStyle.EXPRESSIVE), 0.001f)

        // CLASSIC produces slightly tighter corners than EXPRESSIVE
        val expressive = computeCornerRadiusDp(24f, CornerStyle.MATERIAL, 50, UiStyle.EXPRESSIVE)
        val classic = computeCornerRadiusDp(24f, CornerStyle.MATERIAL, 50, UiStyle.CLASSIC)
        assertTrue("Expected Classic corners ($classic) < Expressive ($expressive)", classic < expressive)
        assertEquals(18f, classic, 0.001f)
    }

    @Test
    fun densityMultipliersScaleSpacingAndNeverDropTouchTargetsBelow44Dp() {
        assertEquals(1.2f, UiDensity.SPACIOUS.multiplier, 0.001f)
        assertEquals(1.0f, UiDensity.COMFORTABLE.multiplier, 0.001f)
        assertEquals(0.85f, UiDensity.COMPACT.multiplier, 0.001f)

        assertEquals(19.2f, UiDensity.SPACIOUS.scaleSpacing(16f), 0.001f)
        assertEquals(16.0f, UiDensity.COMFORTABLE.scaleSpacing(16f), 0.001f)
        assertEquals(13.6f, UiDensity.COMPACT.scaleSpacing(16f), 0.001f)

        // Compact 0.85 * 48 = 40.8 -> must clamp to 44 dp minimum touch target.
        // Sıkı 0,85 * 48 = 40,8 -> dokunma hedefi asla 44 dp altına inmemeli.
        assertEquals(44f, UiDensity.COMPACT.scaleTouchTarget(48f), 0.001f)
        assertEquals(44f, UiDensity.COMPACT.scaleTouchTarget(44f), 0.001f)
        assertEquals(54.4f, UiDensity.COMPACT.scaleTouchTarget(64f), 0.001f)

        val compactSurfaces = RubySurfaces(density = UiDensity.COMPACT)
        assertEquals(44.dp, compactSurfaces.rowMinHeight(48.dp))
        assertEquals(44.dp, compactSurfaces.rowMinHeight(40.dp))
    }

    @Test
    fun backdropCropMathMapsSurfaceBoundsScrollAndScaleAccurately() {
        // Fixed wallpaper (scale = 1, scroll = 0): exact quarter-res mapping.
        val fixed = BackdropCropMath.computeSourceRect(
            surfaceLeftPx = 100f,
            surfaceTopPx = 200f,
            surfaceRightPx = 500f,
            surfaceBottomPx = 600f,
            rootWidthPx = 1000f,
            rootHeightPx = 2000f,
            bitmapWidth = 250,
            bitmapHeight = 500,
            scrollOffsetRatio = 0f,
            scrollScale = 1f,
        )
        assertEquals(25, fixed.left)
        assertEquals(50, fixed.top)
        assertEquals(100, fixed.width)
        assertEquals(100, fixed.height)

        // Parallax shifted to page 0 (scrollScale = 1.3f, scrollOffsetRatio = +0.15f):
        // Left edge of screen (x=0) maps to bitmapU = 0.5 + (0 - 0.5 - 0.15)/1.3 = 0.0.
        val parallaxLeft = BackdropCropMath.computeSourceRect(
            surfaceLeftPx = 0f,
            surfaceTopPx = 0f,
            surfaceRightPx = 500f,
            surfaceBottomPx = 1000f,
            rootWidthPx = 1000f,
            rootHeightPx = 2000f,
            bitmapWidth = 260,
            bitmapHeight = 520,
            scrollOffsetRatio = 0.15f,
            scrollScale = 1.3f,
        )
        assertEquals(0, parallaxLeft.left)
        assertTrue(parallaxLeft.top > 0)
        assertTrue(parallaxLeft.width in 99..102)

        // Out-of-bounds surface coordinates are safely clamped inside bitmap bounds.
        val clamped = BackdropCropMath.computeSourceRect(
            surfaceLeftPx = -200f,
            surfaceTopPx = -100f,
            surfaceRightPx = 1500f,
            surfaceBottomPx = 2500f,
            rootWidthPx = 1000f,
            rootHeightPx = 2000f,
            bitmapWidth = 250,
            bitmapHeight = 500,
        )
        assertEquals(0, clamped.left)
        assertEquals(0, clamped.top)
        assertEquals(250, clamped.width)
        assertEquals(500, clamped.height)
    }

    @Test
    fun containerSaturationAdjustsChromaAndMaintainsReadableContrast() {
        val base = TelaDark
        // 100% returns exact original palette untouched.
        assertEquals(base, adjustContainerSaturation(base, 100))

        // 0% desaturates tonal container to neutral gray (near-zero OKLab chroma).
        val zero = adjustContainerSaturation(base, 0)
        val zeroLab = WallpaperColorMatcher.colorToOkLab(zero.ton)
        assertTrue("Expected near-zero chroma at 0%, got ${zeroLab.chroma}", zeroLab.chroma < 0.01)

        // 200% increases OKLab chroma compared to 100%.
        val baseChroma = WallpaperColorMatcher.colorToOkLab(base.ton).chroma
        val vivid = adjustContainerSaturation(base, 200)
        val vividChroma = WallpaperColorMatcher.colorToOkLab(vivid.ton).chroma
        assertTrue("Expected chroma at 200% ($vividChroma) > 100% ($baseChroma)", vividChroma > baseChroma)

        // Across 0%, 100%, 200% in both dark & light, tonUstu on ton preserves WCAG AA >= 4.5:1.
        for (dark in listOf(true, false)) {
            val palette = paletteRubyColors(ThemePalette.RUBY, dark = dark)
            for (sat in listOf(0, 50, 100, 150, 200)) {
                val adjusted = adjustContainerSaturation(palette, sat)
                val ratio = wcagContrast(adjusted.tonUstu, adjusted.ton)
                assertTrue("Expected tonUstu/ton >= 4.5 at dark=$dark sat=$sat, got $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun buttonColorRolesMaintainReadableContrast() {
        for (dark in listOf(true, false)) {
            val colors = paletteRubyColors(ThemePalette.RUBY, dark = dark)
            for (role in ButtonColorRole.entries) {
                val (bg, fg) = resolveButtonColors(colors, role)
                val ratio = wcagContrast(fg, bg)
                assertTrue("Expected readable button contrast for $role dark=$dark, got $ratio", ratio >= 4.5)
            }
        }
    }

    private fun wcagContrast(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(c: Float): Double {
            val v = c.toDouble().coerceIn(0.0, 1.0)
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
