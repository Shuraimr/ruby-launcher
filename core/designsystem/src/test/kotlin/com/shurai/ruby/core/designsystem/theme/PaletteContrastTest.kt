// WCAG AA contrast verification across every built-in theme palette, dark/light mode,
// Catppuccin flavour and static RUBY color scheme (text/base >= 4.5:1).
//
// Her yerleşik tema paleti, koyu/açık sürüm, Catppuccin tadı ve sabit RUBY renk şeması için
// WCAG AA kontrast doğrulaması (yazi/zemin >= 4,5:1).
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.ThemePalette
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class PaletteContrastTest {

    @Test
    fun allPalettesAndModesMeetWcagAaTextContrast() {
        val variants = buildList {
            for (scheme in ColorSchemeId.entries) {
                if (scheme == ColorSchemeId.DINAMIK) continue
                add("RUBY/$scheme/dark" to paletteRubyColors(ThemePalette.RUBY, dark = true, rubyScheme = scheme))
                add("RUBY/$scheme/light" to paletteRubyColors(ThemePalette.RUBY, dark = false, rubyScheme = scheme))
            }
            for (palette in ThemePalette.entries) {
                if (palette == ThemePalette.RUBY) continue
                if (palette == ThemePalette.CATPPUCCIN) {
                    for (flavor in CatppuccinFlavor.entries) {
                        add(
                            "CATPPUCCIN/$flavor/dark" to paletteRubyColors(
                                palette = palette,
                                dark = true,
                                catppuccinFlavor = flavor,
                            ),
                        )
                    }
                    add(
                        "CATPPUCCIN/LATTE/light" to paletteRubyColors(
                            palette = palette,
                            dark = false,
                        ),
                    )
                } else {
                    add("$palette/dark" to paletteRubyColors(palette, dark = true))
                    add("$palette/light" to paletteRubyColors(palette, dark = false))
                }
            }
        }

        for ((name, colors) in variants) {
            assertContrast("$name yazi on zemin", colors.yazi, colors.zemin)
            assertContrast("$name yazi2 on zemin", colors.yazi2, colors.zemin)
            assertContrast("$name yazi on yuzey1", colors.yazi, colors.yuzey1)
            assertContrast("$name yazi on yuzey2", colors.yazi, colors.yuzey2)
            assertContrast("$name vurguUstu on vurgu", colors.vurguUstu, colors.vurgu)
            assertContrast("$name tonUstu on ton", colors.tonUstu, colors.ton)
        }
    }

    private fun assertContrast(label: String, fg: Color, bg: Color) {
        val ratio = wcagContrastRatio(fg, bg)
        assertTrue("$label contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
    }

    private fun wcagContrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun lin(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.04045) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(color.red) + 0.7152 * lin(color.green) + 0.0722 * lin(color.blue)
    }
}
