// RubyTheme: picks dark/light tokens, provides them via CompositionLocal and wraps MaterialTheme.
// RubyTheme: koyu/açık token'ları seçer, CompositionLocal ile verir ve MaterialTheme'i sarar.
package com.shurai.ruby.core.designsystem.theme

import android.content.Context
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.ThemeMode

private val LocalRubyColors = staticCompositionLocalOf { TelaDark }
private val LocalRubyMotion = staticCompositionLocalOf { RubyMotion(animationsEnabled = true) }
private val LocalRubyIsDark = staticCompositionLocalOf { true }

object RubyTheme {
    val colors: RubyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyColors.current

    val motion: RubyMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyMotion.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyIsDark.current
}

@Composable
fun RubyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    scheme: ColorSchemeId = ColorSchemeId.TELA,
    font: FontChoice = FontChoice.INTER,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = when (scheme) {
        ColorSchemeId.DINAMIK -> remember(context, dark, configuration) { dynamicRubyColors(context, dark) }
        else -> {
            val pair = RubyColorSchemes[scheme] ?: RubyColorSchemes.getValue(ColorSchemeId.TELA)
            if (dark) pair.first else pair.second
        }
    }
    val motion = remember(context) { RubyMotion(animationsEnabled = animatorScale(context) != 0f) }
    val materialScheme = remember(colors, dark) { colors.toMaterialScheme(dark) }
    val typography = remember(font) { rubyTypography(font.fontFamily()) }

    CompositionLocalProvider(
        LocalRubyColors provides colors,
        LocalRubyMotion provides motion,
        LocalRubyIsDark provides dark,
    ) {
        MaterialTheme(colorScheme = materialScheme, typography = typography, content = content)
    }
}

/**
 * Read once per theme, not per frame: it is a settings provider lookup (cached by the system).
 * Tema başına bir kez okunur, her karede değil: sistemin önbelleklediği bir ayar sağlayıcı sorgusu.
 */
private fun animatorScale(context: Context): Float =
    AndroidSettings.Global.getFloat(
        context.contentResolver,
        AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
