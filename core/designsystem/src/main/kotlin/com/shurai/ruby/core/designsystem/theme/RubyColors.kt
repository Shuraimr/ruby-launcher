// Colour tokens. Names match the Figma "Renk" variable collection (camelCase in Kotlin).
// Renk token'ları. Adlar Figma "Renk" değişken koleksiyonuyla aynı (Kotlin'de camelCase).
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.shurai.ruby.core.model.ColorSchemeId

@Immutable
data class RubyColors(
    val zemin: Color,
    val yuzey1: Color,
    val yuzey2: Color,
    val yuzey3: Color,
    val kenar: Color,
    val yazi: Color,
    val yazi2: Color,
    val ton: Color,
    val tonUstu: Color,
    val vurgu: Color,
    val vurguUstu: Color,
)

internal val TelaDark = RubyColors(
    zemin = Color(0xFF101414),
    yuzey1 = Color(0xFF161B1B),
    yuzey2 = Color(0xFF1C2222),
    yuzey3 = Color(0xFF242B2B),
    kenar = Color(0xFF34403F),
    yazi = Color(0xFFE6EDEC),
    yazi2 = Color(0xFF9DAAA8),
    ton = Color(0xFF12403C),
    tonUstu = Color(0xFFB5F0E6),
    vurgu = Color(0xFF5ED8C6),
    vurguUstu = Color(0xFF00201C),
)

internal val TelaLight = RubyColors(
    zemin = Color(0xFFEEF4F3),
    yuzey1 = Color(0xFFF6FAF9),
    yuzey2 = Color(0xFFFFFFFF),
    yuzey3 = Color(0xFFE3ECEA),
    kenar = Color(0xFFC3D1CE),
    yazi = Color(0xFF0E1716),
    yazi2 = Color(0xFF4B5B59),
    ton = Color(0xFFC9EEE7),
    tonUstu = Color(0xFF00332D),
    vurgu = Color(0xFF006B5F),
    vurguUstu = Color(0xFFFFFFFF),
)

/**
 * Every colour scheme: first = dark, second = light. Adding a scheme is one line here plus one enum value.
 * Tüm renk şemaları: first = koyu, second = açık. Yeni şema burada tek satır artı bir enum değeri.
 */
val RubyColorSchemes: Map<ColorSchemeId, Pair<RubyColors, RubyColors>> = mapOf(
    ColorSchemeId.TELA to (TelaDark to TelaLight),
)

/**
 * Maps RUBY tokens onto Material 3 roles so stock M3 components (menus, switches, sheets) match the theme.
 * RUBY token'larını Material 3 rollerine eşler ki hazır M3 bileşenleri (menü, anahtar, sayfa) temaya uysun.
 */
internal fun RubyColors.toMaterialScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        background = zemin,
        onBackground = yazi,
        surface = yuzey2,
        onSurface = yazi,
        surfaceVariant = yuzey3,
        onSurfaceVariant = yazi2,
        surfaceContainerLowest = zemin,
        surfaceContainerLow = yuzey1,
        surfaceContainer = yuzey1,
        surfaceContainerHigh = yuzey3,
        surfaceContainerHighest = yuzey3,
        outline = kenar,
        outlineVariant = kenar,
        primary = vurgu,
        onPrimary = vurguUstu,
        primaryContainer = ton,
        onPrimaryContainer = tonUstu,
        secondaryContainer = ton,
        onSecondaryContainer = tonUstu,
    )
}
