// Surface, border, shadow, blur, density and button color tokens distributed via RubyTheme.
// Why centralized: eliminates hardcoded alphas, border widths and shadow elevations in screens so
// every foreground layer, menu, sheet and card responds uniformly to the UI Style settings.
//
// RubyTheme üzerinden dağıtılan yüzey, kenarlık, gölge, bulanıklık, yoğunluk ve düğme rengi token'ları.
// Neden merkezî: ekranlardaki sabit opaklık, kenarlık kalınlığı ve gölge değerlerini kaldırır; böylece
// tüm ön katmanlar, menüler, alt sayfalar ve kartlar Arayüz stili ayarlarına tek elden uyar.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle

@Immutable
data class RubySurfaces(
    val uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    val density: UiDensity = UiDensity.COMFORTABLE,
    val surfaceOpacity: Float = Settings.DEFAULT_SURFACE_OPACITY / 100f,
    val foregroundLayersEnabled: Boolean = Settings.DEFAULT_FOREGROUND_LAYERS_ENABLED,
    val foregroundOpacity: Float = Settings.DEFAULT_FOREGROUND_OPACITY / 100f,
    val layerOutline: Boolean = Settings.DEFAULT_LAYER_OUTLINE,
    val borderEnabled: Boolean = Settings.DEFAULT_BORDER_ENABLED,
    val borderColor: UiBorderColor = UiBorderColor.KENAR,
    val borderWidth: Dp = Settings.DEFAULT_BORDER_WIDTH_DP.dp,
    val backgroundBlurEnabled: Boolean = Settings.DEFAULT_BACKGROUND_BLUR_ENABLED,
    val backgroundBlur: Int = Settings.DEFAULT_BACKGROUND_BLUR,
    val shadowEnabled: Boolean = Settings.DEFAULT_SHADOW_ENABLED,
    val shadowStrength: Int = Settings.DEFAULT_SHADOW_STRENGTH,
    val shadowDirection: ShadowDirection = ShadowDirection.TOP,
    val buttonColor: ButtonColorRole = ButtonColorRole.PRIMARY,
    val containerSaturation: Int = Settings.DEFAULT_CONTAINER_SATURATION,
    val menuOpacity: Float = Settings.DEFAULT_MENU_OPACITY / 100f,
    val sheetOpacity: Float = Settings.DEFAULT_SHEET_OPACITY / 100f,
    val scrimEnabled: Boolean = Settings.DEFAULT_SCRIM_ENABLED,
    val scrimAmount: Float = Settings.DEFAULT_SCRIM_AMOUNT / 100f,
) {
    /**
     * Resolves foreground opacity for widgets, search pill and folder cards.
     * When [foregroundLayersEnabled] is false, preserves [baseAlpha] (today's stock opacity).
     * When enabled at default (0.94f), returns [baseAlpha] unchanged so default visuals stay identical.
     *
     * Widget, arama hapı ve klasör kartları için ön katman opaklığını çözer.
     * [foregroundLayersEnabled] kapalıysa bugünkü [baseAlpha] değerini korur.
     * Varsayılan (0,94f) değerde [baseAlpha]'yı değiştirmeden döner; varsayılan görünüm aynı kalır.
     */
    fun effectiveForegroundAlpha(baseAlpha: Float = DEFAULT_FOREGROUND_BASE_ALPHA): Float {
        if (!foregroundLayersEnabled) return baseAlpha.coerceIn(0f, 1f)
        val ratio = foregroundOpacity / DEFAULT_FOREGROUND_BASE_ALPHA
        return (baseAlpha * ratio).coerceIn(0f, 1f)
    }

    /**
     * Resolves scrim alpha for menus and sheets. Returns 0 when [scrimEnabled] is false,
     * and scales proportionally around the default 0.50f scrim amount.
     *
     * Menü ve alt sayfalar için karartma opaklığını çözer. [scrimEnabled] kapalıysa 0 döner;
     * açıkken varsayılan 0,50f etrafında orantılı ölçekler.
     */
    fun effectiveScrimAlpha(baseAlpha: Float = DEFAULT_SCRIM_BASE_ALPHA): Float {
        if (!scrimEnabled || scrimAmount <= 0f) return 0f
        val ratio = scrimAmount / DEFAULT_SCRIM_BASE_ALPHA
        return (baseAlpha * ratio).coerceIn(0f, Settings.MAX_SCRIM_AMOUNT / 100f)
    }

    /** Resolves border color token for menus and bottom sheets. / Menü ve alt sayfa kenarlık rengini döner. */
    fun resolveBorderColor(colors: RubyColors): Color = when (borderColor) {
        UiBorderColor.KENAR -> colors.kenar
        UiBorderColor.VURGU -> colors.vurgu
        UiBorderColor.YAZI -> colors.yazi.copy(alpha = 0.28f)
    }

    /** Thin outline color applied to cards, pills and widgets when [layerOutline] is enabled. / [layerOutline] açıkken ince kenar rengi. */
    fun layerOutlineColor(colors: RubyColors): Color = colors.yazi.copy(alpha = 0.10f)

    /**
     * Scales a base shadow elevation by [shadowStrength] (50 = 1.0× today's elevation, 0 = none, 100 = 2.0×).
     * Temel gölge yüksekliğini [shadowStrength] ile ölçekler (50 = bugünkü 1,0×, 0 = yok, 100 = 2,0×).
     */
    fun effectiveShadowElevation(base: Dp): Dp {
        if (!shadowEnabled || shadowStrength <= 0 || base <= 0.dp) return 0.dp
        val factor = shadowStrength / Settings.DEFAULT_SHADOW_STRENGTH.toFloat()
        return (base.value * factor).dp
    }

    /** Scales spacing/padding by [density]. / İç boşluğu [density] çarpanıyla ölçekler. */
    fun spacing(base: Dp): Dp = density.scaleSpacing(base.value).dp

    /**
     * Scales row/control height by [density], never dropping below 44 dp for touch ergonomics.
     * Satır/denetim yüksekliğini [density] ile ölçekler, dokunma rahatlığı için asla 44 dp altına inmez.
     */
    fun rowMinHeight(base: Dp, minTouchTarget: Dp = 44.dp): Dp =
        density.scaleTouchTarget(base.value, minTouchTarget.value).dp

    /** Resolves filled button (container, content) pair from [buttonColor]. / [buttonColor] için dolu düğme renk çiftini döner. */
    fun buttonColors(colors: RubyColors): Pair<Color, Color> = resolveButtonColors(colors, buttonColor)

    companion object {
        private const val DEFAULT_FOREGROUND_BASE_ALPHA = Settings.DEFAULT_FOREGROUND_OPACITY / 100f
        private const val DEFAULT_SCRIM_BASE_ALPHA = Settings.DEFAULT_SCRIM_AMOUNT / 100f

        val Default = RubySurfaces()

        fun fromSettings(settings: Settings): RubySurfaces = RubySurfaces(
            uiStyle = settings.uiStyle,
            density = settings.density,
            surfaceOpacity = settings.surfaceOpacity.coerceIn(
                Settings.MIN_SURFACE_OPACITY,
                Settings.MAX_SURFACE_OPACITY,
            ) / 100f,
            foregroundLayersEnabled = settings.foregroundLayersEnabled,
            foregroundOpacity = settings.foregroundOpacity.coerceIn(
                Settings.MIN_FOREGROUND_OPACITY,
                Settings.MAX_FOREGROUND_OPACITY,
            ) / 100f,
            layerOutline = settings.layerOutline,
            borderEnabled = settings.borderEnabled,
            borderColor = settings.borderColor,
            borderWidth = settings.borderWidthDp.coerceIn(
                Settings.MIN_BORDER_WIDTH_DP,
                Settings.MAX_BORDER_WIDTH_DP,
            ).dp,
            backgroundBlurEnabled = settings.backgroundBlurEnabled,
            backgroundBlur = settings.backgroundBlur.coerceIn(
                Settings.MIN_BACKGROUND_BLUR,
                Settings.MAX_BACKGROUND_BLUR,
            ),
            shadowEnabled = settings.shadowEnabled,
            shadowStrength = settings.shadowStrength.coerceIn(
                Settings.MIN_SHADOW_STRENGTH,
                Settings.MAX_SHADOW_STRENGTH,
            ),
            shadowDirection = settings.shadowDirection,
            buttonColor = settings.buttonColor,
            containerSaturation = settings.containerSaturation.coerceIn(
                Settings.MIN_CONTAINER_SATURATION,
                Settings.MAX_CONTAINER_SATURATION,
            ),
            menuOpacity = settings.menuOpacity.coerceIn(
                Settings.MIN_MENU_OPACITY,
                Settings.MAX_MENU_OPACITY,
            ) / 100f,
            sheetOpacity = settings.sheetOpacity.coerceIn(
                Settings.MIN_SHEET_OPACITY,
                Settings.MAX_SHEET_OPACITY,
            ) / 100f,
            scrimEnabled = settings.scrimEnabled,
            scrimAmount = settings.scrimAmount.coerceIn(
                Settings.MIN_SCRIM_AMOUNT,
                Settings.MAX_SCRIM_AMOUNT,
            ) / 100f,
        )
    }
}
