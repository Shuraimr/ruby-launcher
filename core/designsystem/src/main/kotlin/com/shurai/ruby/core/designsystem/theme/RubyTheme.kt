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
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle

private val LocalRubyColors = staticCompositionLocalOf { TelaDark }
private val LocalRubyMotion = staticCompositionLocalOf { RubyMotion(animationsEnabled = true) }
private val LocalRubyCorners = staticCompositionLocalOf { RubyCorners() }
private val LocalRubySurfaces = staticCompositionLocalOf { RubySurfaces.Default }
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

    val surfaces: RubySurfaces
        @Composable
        @ReadOnlyComposable
        get() = LocalRubySurfaces.current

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
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    density: UiDensity = UiDensity.COMFORTABLE,
    surfaceOpacity: Int = Settings.DEFAULT_SURFACE_OPACITY,
    foregroundLayersEnabled: Boolean = Settings.DEFAULT_FOREGROUND_LAYERS_ENABLED,
    foregroundOpacity: Int = Settings.DEFAULT_FOREGROUND_OPACITY,
    layerOutline: Boolean = Settings.DEFAULT_LAYER_OUTLINE,
    borderEnabled: Boolean = Settings.DEFAULT_BORDER_ENABLED,
    borderColor: UiBorderColor = UiBorderColor.KENAR,
    borderWidthDp: Float = Settings.DEFAULT_BORDER_WIDTH_DP,
    backgroundBlurEnabled: Boolean = Settings.DEFAULT_BACKGROUND_BLUR_ENABLED,
    backgroundBlur: Int = Settings.DEFAULT_BACKGROUND_BLUR,
    shadowEnabled: Boolean = Settings.DEFAULT_SHADOW_ENABLED,
    shadowStrength: Int = Settings.DEFAULT_SHADOW_STRENGTH,
    shadowDirection: ShadowDirection = ShadowDirection.TOP,
    cornerStyle: CornerStyle = CornerStyle.MATERIAL,
    cornerStrength: Int = Settings.DEFAULT_CORNER_STRENGTH,
    buttonColor: ButtonColorRole = ButtonColorRole.PRIMARY,
    containerSaturation: Int = Settings.DEFAULT_CONTAINER_SATURATION,
    menuOpacity: Int = Settings.DEFAULT_MENU_OPACITY,
    sheetOpacity: Int = Settings.DEFAULT_SHEET_OPACITY,
    scrimEnabled: Boolean = Settings.DEFAULT_SCRIM_ENABLED,
    scrimAmount: Int = Settings.DEFAULT_SCRIM_AMOUNT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val baseColors = when {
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
    val targetColors = remember(baseColors, containerSaturation) {
        adjustContainerSaturation(baseColors, containerSaturation)
    }
    val systemAnimationsEnabled = remember(context) { animatorScale(context) != 0f }
    // System animator scale 0 always forces animations off, regardless of in-app preference.
    // Sistem animasyon ölçeği 0 ise uygulama içi ayardan bağımsız animasyonlar her zaman kapalıdır.
    val motion = remember(systemAnimationsEnabled, animationSpeed, uiStyle) {
        val enabled = systemAnimationsEnabled && animationSpeed != AnimationSpeed.OFF
        RubyMotion(
            animationsEnabled = enabled,
            speedMultiplier = if (enabled) animationSpeed.multiplier else 0f,
            uiStyle = uiStyle,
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
    val corners = remember(cornerStyle, cornerStrength, uiStyle) {
        RubyCorners(
            cornerStyle = cornerStyle,
            cornerStrength = cornerStrength,
            uiStyle = uiStyle,
        )
    }
    val surfaces = remember(
        uiStyle,
        density,
        surfaceOpacity,
        foregroundLayersEnabled,
        foregroundOpacity,
        layerOutline,
        borderEnabled,
        borderColor,
        borderWidthDp,
        backgroundBlurEnabled,
        backgroundBlur,
        shadowEnabled,
        shadowStrength,
        shadowDirection,
        buttonColor,
        containerSaturation,
        menuOpacity,
        sheetOpacity,
        scrimEnabled,
        scrimAmount,
    ) {
        RubySurfaces(
            uiStyle = uiStyle,
            density = density,
            surfaceOpacity = surfaceOpacity.coerceIn(Settings.MIN_SURFACE_OPACITY, Settings.MAX_SURFACE_OPACITY) / 100f,
            foregroundLayersEnabled = foregroundLayersEnabled,
            foregroundOpacity = foregroundOpacity.coerceIn(Settings.MIN_FOREGROUND_OPACITY, Settings.MAX_FOREGROUND_OPACITY) / 100f,
            layerOutline = layerOutline,
            borderEnabled = borderEnabled,
            borderColor = borderColor,
            borderWidth = borderWidthDp.coerceIn(Settings.MIN_BORDER_WIDTH_DP, Settings.MAX_BORDER_WIDTH_DP).dp,
            backgroundBlurEnabled = backgroundBlurEnabled,
            backgroundBlur = backgroundBlur.coerceIn(Settings.MIN_BACKGROUND_BLUR, Settings.MAX_BACKGROUND_BLUR),
            shadowEnabled = shadowEnabled,
            shadowStrength = shadowStrength.coerceIn(Settings.MIN_SHADOW_STRENGTH, Settings.MAX_SHADOW_STRENGTH),
            shadowDirection = shadowDirection,
            buttonColor = buttonColor,
            containerSaturation = containerSaturation.coerceIn(
                Settings.MIN_CONTAINER_SATURATION,
                Settings.MAX_CONTAINER_SATURATION,
            ),
            menuOpacity = menuOpacity.coerceIn(Settings.MIN_MENU_OPACITY, Settings.MAX_MENU_OPACITY) / 100f,
            sheetOpacity = sheetOpacity.coerceIn(Settings.MIN_SHEET_OPACITY, Settings.MAX_SHEET_OPACITY) / 100f,
            scrimEnabled = scrimEnabled,
            scrimAmount = scrimAmount.coerceIn(Settings.MIN_SCRIM_AMOUNT, Settings.MAX_SCRIM_AMOUNT) / 100f,
        )
    }
    val materialScheme = remember(colors, dark) { colors.toMaterialScheme(dark) }
    val typography = remember(font) { rubyTypography(font.fontFamily()) }
    val shapes = remember(corners) { corners.toMaterialShapes() }

    CompositionLocalProvider(
        LocalRubyColors provides colors,
        LocalRubyMotion provides motion,
        LocalRubyCorners provides corners,
        LocalRubySurfaces provides surfaces,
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
 * Temporarily overrides UI Style tokens ([RubyTheme.surfaces], [RubyTheme.corners], [RubyTheme.colors]
 * container saturation and [RubyTheme.motion]) within a subtree so the UI Style live preview and slider
 * drags respond immediately without writing DataStore on every drag frame.
 *
 * Bir alt ağaçta Arayüz stili token'larını geçici olarak ezer; böylece canlı önizleme ve kaydırıcı
 * sürüklemeleri her karede DataStore'a yazmadan anında güncellenir.
 */
@Composable
fun RubyUiStyleOverride(
    settings: Settings,
    content: @Composable () -> Unit,
) {
    val currentColors = RubyTheme.colors
    val currentDark = RubyTheme.isDark
    val systemAnim = RubyTheme.systemAnimationsEnabled
    val baseColors = remember(
        settings.themePalette,
        currentDark,
        settings.catppuccinFlavor,
        settings.colorScheme,
        currentColors,
    ) {
        if (settings.themePalette == ThemePalette.RUBY && settings.colorScheme == ColorSchemeId.DINAMIK) {
            currentColors
        } else {
            paletteRubyColors(
                palette = settings.themePalette,
                dark = currentDark,
                catppuccinFlavor = settings.catppuccinFlavor,
                rubyScheme = settings.colorScheme,
            )
        }
    }
    val adjustedColors = remember(baseColors, settings.containerSaturation) {
        adjustContainerSaturation(baseColors, settings.containerSaturation)
    }
    val surfaces = remember(settings) { RubySurfaces.fromSettings(settings) }
    val corners = remember(settings.cornerStyle, settings.cornerStrength, settings.uiStyle) {
        RubyCorners(
            cornerStyle = settings.cornerStyle,
            cornerStrength = settings.cornerStrength,
            uiStyle = settings.uiStyle,
        )
    }
    val motion = remember(systemAnim, settings.animationSpeed, settings.uiStyle) {
        val enabled = systemAnim && settings.animationSpeed != AnimationSpeed.OFF
        RubyMotion(
            animationsEnabled = enabled,
            speedMultiplier = if (enabled) settings.animationSpeed.multiplier else 0f,
            uiStyle = settings.uiStyle,
        )
    }
    val materialScheme = remember(adjustedColors, currentDark) { adjustedColors.toMaterialScheme(currentDark) }
    val shapes = remember(corners) { corners.toMaterialShapes() }
    CompositionLocalProvider(
        LocalRubyColors provides adjustedColors,
        LocalRubySurfaces provides surfaces,
        LocalRubyCorners provides corners,
        LocalRubyMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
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
