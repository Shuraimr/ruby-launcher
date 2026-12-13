// RubyTheme: picks dark/light tokens, provides them via CompositionLocal and wraps MaterialTheme.
// RubyTheme: koyu/açık token'ları seçer, CompositionLocal ile verir ve MaterialTheme'i sarar.
package com.shurai.ruby.core.designsystem.theme

import android.content.Context
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette

private val LocalRubyColors = staticCompositionLocalOf { TelaDark }
private val LocalRubyMotion = staticCompositionLocalOf { RubyMotion(animationsEnabled = true) }
private val LocalRubyCorners = staticCompositionLocalOf { RubyCorners(scale = 1f) }
private val LocalRubyIsDark = staticCompositionLocalOf { true }
private val LocalRubyHapticsLevel = staticCompositionLocalOf { HapticsLevel.LIGHT }
private val LocalRubySystemAnimationsEnabled = staticCompositionLocalOf { true }

object RubyTheme {
    val colors: RubyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyColors.current

    val motion: RubyMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyMotion.current

    val corners: RubyCorners
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyCorners.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyIsDark.current

    val hapticsLevel: HapticsLevel
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyHapticsLevel.current

    /** False when the system animator duration scale is 0. / Sistem animasyon ölçeği 0 ise false. */
    val systemAnimationsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalRubySystemAnimationsEnabled.current
}

private const val PALETTE_TRANSITION_MS = 300

@Composable
fun RubyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    scheme: ColorSchemeId = ColorSchemeId.TELA,
    palette: ThemePalette = ThemePalette.RUBY,
    catppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.MOCHA,
    font: FontChoice = FontChoice.INTER,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    hapticsLevel: HapticsLevel = HapticsLevel.LIGHT,
    uiCornerPercent: Int = Settings.DEFAULT_UI_CORNER_PERCENT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val targetColors = when {
        palette == ThemePalette.RUBY && scheme == ColorSchemeId.DINAMIK -> {
            remember(context, dark, configuration) { dynamicRubyColors(context, dark) }
        }

        else -> {
            remember(palette, dark, catppuccinFlavor, scheme) {
                paletteRubyColors(
                    palette = palette,
                    dark = dark,
                    catppuccinFlavor = catppuccinFlavor,
                    rubyScheme = scheme,
                )
            }
        }
    }
    val systemAnimationsEnabled = remember(context) { animatorScale(context) != 0f }
    // System animator scale 0 always forces animations off, regardless of in-app preference.
    // Sistem animasyon ölçeği 0 ise uygulama içi ayardan bağımsız animasyonlar her zaman kapalıdır.
    val motion = remember(systemAnimationsEnabled, animationSpeed) {
        val enabled = systemAnimationsEnabled && animationSpeed != AnimationSpeed.OFF
        RubyMotion(
            animationsEnabled = enabled,
            speedMultiplier = if (enabled) animationSpeed.multiplier else 0f,
        )
    }

    // Smoothly interpolate all color tokens over 300 ms when the palette/theme changes;
    // snap immediately when animations are disabled.
    // Palet/tema değişince tüm renk token'ları 300 ms'de yumuşak geçer; animasyon kapalıysa anında değişir.
    var fromColors by remember { mutableStateOf(targetColors) }
    var toColors by remember { mutableStateOf(targetColors) }
    val colorProgress = remember { Animatable(1f) }
    LaunchedEffect(targetColors, motion.animationsEnabled) {
        if (!motion.animationsEnabled) {
            fromColors = targetColors
            toColors = targetColors
            colorProgress.snapTo(1f)
        } else if (toColors != targetColors) {
            fromColors = lerpRubyColors(fromColors, toColors, colorProgress.value)
            toColors = targetColors
            colorProgress.snapTo(0f)
            colorProgress.animateTo(1f, motion.tweenSpec(PALETTE_TRANSITION_MS))
        }
    }
    val colors = if (!motion.animationsEnabled) {
        targetColors
    } else {
        lerpRubyColors(fromColors, toColors, colorProgress.value)
    }
    val corners = remember(uiCornerPercent) {
        val clamped = uiCornerPercent.coerceIn(Settings.MIN_UI_CORNER_PERCENT, Settings.MAX_UI_CORNER_PERCENT)
        RubyCorners(scale = clamped / 100f)
    }
    val materialScheme = remember(colors, dark) { colors.toMaterialScheme(dark) }
    val typography = remember(font) { rubyTypography(font.fontFamily()) }
    val shapes = remember(corners) { corners.toMaterialShapes() }

    CompositionLocalProvider(
        LocalRubyColors provides colors,
        LocalRubyMotion provides motion,
        LocalRubyCorners provides corners,
        LocalRubyIsDark provides dark,
        LocalRubyHapticsLevel provides hapticsLevel,
        LocalRubySystemAnimationsEnabled provides systemAnimationsEnabled,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

/**
 * Temporarily overrides [RubyTheme.corners] and Material shapes within a subtree so Settings can
 * preview corner slider drags live before writing the settled value to DataStore.
 *
 * Bir alt ağaçta [RubyTheme.corners] ve Material şekillerini geçici olarak ezer; böylece Ayarlar
 * kaydırıcı sürüklenirken DataStore'a yazmadan önce ekranı canlı güncelleyebilir.
 */
@Composable
fun RubyCornersOverride(
    uiCornerPercent: Int,
    content: @Composable () -> Unit,
) {
    val corners = remember(uiCornerPercent) {
        val clamped = uiCornerPercent.coerceIn(Settings.MIN_UI_CORNER_PERCENT, Settings.MAX_UI_CORNER_PERCENT)
        RubyCorners(scale = clamped / 100f)
    }
    val shapes = remember(corners) { corners.toMaterialShapes() }
    CompositionLocalProvider(LocalRubyCorners provides corners) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = MaterialTheme.typography,
            shapes = shapes,
            content = content,
        )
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
