// Colour tokens. Names match the Figma "Renk" variable collection (camelCase in Kotlin).
// Renk token'ları. Adlar Figma "Renk" değişken koleksiyonuyla aynı (Kotlin'de camelCase).
package com.shurai.ruby.core.designsystem.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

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
    // Semantic status, warning & critical tones (settings statuses, battery ring).
    // Anlamsal durum, uyarı ve kritik tonlar (ayar durumları, pil halkası).
    val uyari: Color = Color(0xFFF2C14E),
    val kritik: Color = Color(0xFFEF6B6B),
    val durumTamam: Color = Color(0xFF7FD8A8),
    val durumBekliyor: Color = Color(0xFFF2C14E),
) {
    /** Thin border for widget cards and floating panels. / Widget kartları ve yüzen paneller için ince kenar. */
    val kenarInce: Color get() = kenar.copy(alpha = 0.6f)
}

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
    uyari = Color(0xFFC28200),
    kritik = Color(0xFFC93030),
    durumTamam = Color(0xFF1B7A4A),
    durumBekliyor = Color(0xFFB87800),
)

// Static schemes share Tela's neutral surfaces so switching accent keeps contrast identical.
// Sabit şemalar Tela'nın nötr yüzeylerini paylaşır; vurgu değişince kontrast aynı kalır.
internal val YakutDark = TelaDark.copy(
    vurgu = Color(0xFFFF8A9A),
    vurguUstu = Color(0xFF3A0010),
    ton = Color(0xFF4A1824),
    tonUstu = Color(0xFFFFD9DF),
)

internal val YakutLight = TelaLight.copy(
    vurgu = Color(0xFFB4233F),
    vurguUstu = Color(0xFFFFFFFF),
    ton = Color(0xFFFFDDE2),
    tonUstu = Color(0xFF5C0A1F),
)

internal val GeceDark = TelaDark.copy(
    vurgu = Color(0xFF9DB4FF),
    vurguUstu = Color(0xFF0A1433),
    ton = Color(0xFF1F2A4D),
    tonUstu = Color(0xFFD6DFFF),
)

internal val GeceLight = TelaLight.copy(
    vurgu = Color(0xFF2F55D4),
    vurguUstu = Color(0xFFFFFFFF),
    ton = Color(0xFFDCE5FF),
    tonUstu = Color(0xFF14306E),
)

internal val LavantaDark = TelaDark.copy(
    vurgu = Color(0xFFD2BEFF),
    vurguUstu = Color(0xFF24104F),
    ton = Color(0xFF352659),
    tonUstu = Color(0xFFEBDDFF),
)

internal val LavantaLight = TelaLight.copy(
    vurgu = Color(0xFF6A45C8),
    vurguUstu = Color(0xFFFFFFFF),
    ton = Color(0xFFEBE0FF),
    tonUstu = Color(0xFF2E1468),
)

internal val KehribarDark = TelaDark.copy(
    vurgu = Color(0xFFFFD77A),
    vurguUstu = Color(0xFF3B2800),
    ton = Color(0xFF3F300D),
    tonUstu = Color(0xFFFFE3A6),
)

internal val KehribarLight = TelaLight.copy(
    vurgu = Color(0xFF8A5A00),
    vurguUstu = Color(0xFFFFFFFF),
    ton = Color(0xFFFFEBC2),
    tonUstu = Color(0xFF4A3000),
)

/**
 * Every static colour scheme: first = dark, second = light. DINAMIK is resolved from Android 12+ Material You.
 * Tüm sabit renk şemaları: first = koyu, second = açık. DINAMIK Android 12+ Material You'dan çözülür.
 */
val RubyColorSchemes: Map<ColorSchemeId, Pair<RubyColors, RubyColors>> = mapOf(
    ColorSchemeId.TELA to (TelaDark to TelaLight),
    ColorSchemeId.YAKUT to (YakutDark to YakutLight),
    ColorSchemeId.GECE to (GeceDark to GeceLight),
    ColorSchemeId.LAVANTA to (LavantaDark to LavantaLight),
    ColorSchemeId.KEHRIBAR to (KehribarDark to KehribarLight),
)

// ============================================================================================
// External MIT-licensed palettes (all RubyColors tokens derived from official values;
// muted text adjusted where needed to guarantee WCAG AA >= 4.5:1 contrast).
// Harici MIT lisanslı paletler (tüm RubyColors token'ları resmî değerlerden türetilir;
// soluk metinler WCAG AA >= 4,5:1 kontrastı korumak için gerektiğinde ayarlanır).
// ============================================================================================

// Everforest (MIT) — https://github.com/sainnhe/everforest (dark medium / light medium)
internal val EverforestDark = RubyColors(
    zemin = Color(0xFF2D353B), // bg0
    yuzey1 = Color(0xFF343F44), // bg1
    yuzey2 = Color(0xFF3D484D), // bg2
    yuzey3 = Color(0xFF475258), // bg3
    kenar = Color(0xFF56635F), // bg5 (one step lighter than yuzey3)
    yazi = Color(0xFFD3C6AA), // fg
    yazi2 = Color(0xFFB2BCB3), // adjusted grey2 for WCAG AA across bg0..bg2
    ton = lerp(Color(0xFF2D353B), Color(0xFFA7C080), 0.25f),
    tonUstu = Color(0xFFE3F0CC),
    vurgu = Color(0xFFA7C080), // green
    vurguUstu = Color(0xFF232A2E), // bg_dim
    uyari = Color(0xFFDBBC7F), // yellow
    kritik = Color(0xFFE67E80), // red
    durumTamam = Color(0xFF83C092), // aqua
    durumBekliyor = Color(0xFFDBBC7F), // yellow
)

internal val EverforestLight = RubyColors(
    zemin = Color(0xFFFDF6E3), // bg0
    yuzey1 = Color(0xFFF4F0D9), // bg1
    yuzey2 = Color(0xFFEFEBD4), // bg2
    yuzey3 = Color(0xFFE6E2CC), // bg3
    kenar = Color(0xFFC5C8B5), // one step darker than yuzey3
    yazi = Color(0xFF5C6A72), // fg
    yazi2 = Color(0xFF56635E), // adjusted grey for WCAG AA on bg0..bg2
    ton = lerp(Color(0xFFFDF6E3), Color(0xFF8DA101), 0.25f),
    tonUstu = Color(0xFF2A3200),
    vurgu = Color(0xFF8DA101), // green
    vurguUstu = Color(0xFF1F2629),
    uyari = Color(0xFFDFA000), // yellow
    kritik = Color(0xFFF85552), // red
    durumTamam = Color(0xFF35A77C), // aqua
    durumBekliyor = Color(0xFFDFA000), // yellow
)

// Catppuccin (MIT) — https://github.com/catppuccin/catppuccin (Mocha / Macchiato / Frappé / Latte)
internal val CatppuccinMocha = RubyColors(
    zemin = Color(0xFF11111B), // crust
    yuzey1 = Color(0xFF181825), // mantle
    yuzey2 = Color(0xFF1E1E2E), // base
    yuzey3 = Color(0xFF313244), // surface0
    kenar = Color(0xFF45475A), // surface1
    yazi = Color(0xFFCDD6F4), // text
    yazi2 = Color(0xFFA6ADC8), // subtext0
    ton = lerp(Color(0xFF11111B), Color(0xFFCBA6F7), 0.25f),
    tonUstu = Color(0xFFEFE3FE),
    vurgu = Color(0xFFCBA6F7), // mauve
    vurguUstu = Color(0xFF11111B), // crust
    uyari = Color(0xFFF9E2AF), // yellow
    kritik = Color(0xFFF38BA8), // red
    durumTamam = Color(0xFFA6E3A1), // green
    durumBekliyor = Color(0xFFFAB387), // peach
)

internal val CatppuccinMacchiato = RubyColors(
    zemin = Color(0xFF181926), // crust
    yuzey1 = Color(0xFF1E2030), // mantle
    yuzey2 = Color(0xFF24273A), // base
    yuzey3 = Color(0xFF363A4F), // surface0
    kenar = Color(0xFF494D64), // surface1
    yazi = Color(0xFFCAD3F5), // text
    yazi2 = Color(0xFFA5ADCB), // subtext0
    ton = lerp(Color(0xFF181926), Color(0xFFC6A0F6), 0.25f),
    tonUstu = Color(0xFFECE0FD),
    vurgu = Color(0xFFC6A0F6), // mauve
    vurguUstu = Color(0xFF181926), // crust
    uyari = Color(0xFFEED49F), // yellow
    kritik = Color(0xFFED8796), // red
    durumTamam = Color(0xFFA6DA95), // green
    durumBekliyor = Color(0xFFF5A97F), // peach
)

internal val CatppuccinFrappe = RubyColors(
    zemin = Color(0xFF232634), // crust
    yuzey1 = Color(0xFF292C3C), // mantle
    yuzey2 = Color(0xFF303446), // base
    yuzey3 = Color(0xFF414559), // surface0
    kenar = Color(0xFF51576D), // surface1
    yazi = Color(0xFFC6D0F5), // text
    yazi2 = Color(0xFFA5ADCE), // subtext0
    ton = lerp(Color(0xFF232634), Color(0xFFCA9EE6), 0.25f),
    tonUstu = Color(0xFFEFE0FA),
    vurgu = Color(0xFFCA9EE6), // mauve
    vurguUstu = Color(0xFF232634), // crust
    uyari = Color(0xFFE5C890), // yellow
    kritik = Color(0xFFE78284), // red
    durumTamam = Color(0xFFA6D189), // green
    durumBekliyor = Color(0xFFEF9F76), // peach
)

internal val CatppuccinLatte = RubyColors(
    zemin = Color(0xFFEFF1F5), // base
    yuzey1 = Color(0xFFE6E9EF), // mantle
    yuzey2 = Color(0xFFF7F8FB), // elevated surface
    yuzey3 = Color(0xFFDCE0E8), // crust
    kenar = Color(0xFFBCC0CC), // surface1
    yazi = Color(0xFF4C4F69), // text
    yazi2 = Color(0xFF5C5F77), // subtext1 (WCAG AA on base & mantle)
    ton = lerp(Color(0xFFEFF1F5), Color(0xFF8839EF), 0.25f),
    tonUstu = Color(0xFF38106E),
    vurgu = Color(0xFF8839EF), // mauve
    vurguUstu = Color(0xFFFFFFFF),
    uyari = Color(0xFFDF8E1D), // yellow
    kritik = Color(0xFFD20F39), // red
    durumTamam = Color(0xFF40A02B), // green
    durumBekliyor = Color(0xFFFE640B), // peach
)

// Gruvbox (MIT) — https://github.com/morhetz/gruvbox (dark / light)
internal val GruvboxDark = RubyColors(
    zemin = Color(0xFF282828), // bg0
    yuzey1 = Color(0xFF3C3836), // bg1
    yuzey2 = Color(0xFF504945), // bg2
    yuzey3 = Color(0xFF665C54), // bg3
    kenar = Color(0xFF7C6F64), // bg4
    yazi = Color(0xFFEBDBB2), // fg1
    yazi2 = Color(0xFFCBBBA0), // adjusted fg3 for WCAG AA on bg0..bg2
    ton = lerp(Color(0xFF282828), Color(0xFFFABD2F), 0.25f),
    tonUstu = Color(0xFFFFF0BE),
    vurgu = Color(0xFFFABD2F), // yellow
    vurguUstu = Color(0xFF1D2021), // bg0_h
    uyari = Color(0xFFFE8019), // orange
    kritik = Color(0xFFFB4934), // red
    durumTamam = Color(0xFF8EC07C), // aqua
    durumBekliyor = Color(0xFFFABD2F), // yellow
)

internal val GruvboxLight = RubyColors(
    zemin = Color(0xFFFBF1C7), // bg0
    yuzey1 = Color(0xFFF2E5BC), // bg0_s
    yuzey2 = Color(0xFFFBF1C7), // bg0
    yuzey3 = Color(0xFFEBDBB2), // bg1
    kenar = Color(0xFFD5C4A1), // bg2
    yazi = Color(0xFF3C3836), // fg1
    yazi2 = Color(0xFF665C54), // fg3
    ton = lerp(Color(0xFFFBF1C7), Color(0xFFD79921), 0.25f),
    tonUstu = Color(0xFF3B2600),
    vurgu = Color(0xFFD79921), // yellow
    vurguUstu = Color(0xFF1D2021),
    uyari = Color(0xFFAF3A03), // orange
    kritik = Color(0xFFCC241D), // red
    durumTamam = Color(0xFF427B58), // aqua
    durumBekliyor = Color(0xFFB57614), // dark yellow
)

// Nord (MIT) — https://github.com/nordtheme/nord (Polar Night / Snow Storm + Frost)
internal val NordDark = RubyColors(
    zemin = Color(0xFF2E3440), // nord0
    yuzey1 = Color(0xFF3B4252), // nord1
    yuzey2 = Color(0xFF434C5E), // nord2
    yuzey3 = Color(0xFF4C566A), // nord3
    kenar = Color(0xFF5E6A82), // one step lighter than nord3
    yazi = Color(0xFFECEFF4), // nord6
    yazi2 = Color(0xFFB8C3D4), // muted Snow Storm for WCAG AA across nord0..nord2
    ton = lerp(Color(0xFF2E3440), Color(0xFF88C0D0), 0.25f),
    tonUstu = Color(0xFFE1F5FA),
    vurgu = Color(0xFF88C0D0), // nord8 (Frost)
    vurguUstu = Color(0xFF1E242E),
    uyari = Color(0xFFEBCB8B), // nord13
    kritik = Color(0xFFBF616A), // nord11
    durumTamam = Color(0xFFA3BE8C), // nord14
    durumBekliyor = Color(0xFFEBCB8B), // nord13
)

internal val NordLight = RubyColors(
    zemin = Color(0xFFECEFF4), // nord6
    yuzey1 = Color(0xFFE5E9F0), // nord5
    yuzey2 = Color(0xFFF7F9FC), // elevated snow
    yuzey3 = Color(0xFFD8DEE9), // nord4
    kenar = Color(0xFFBAC4D6), // one step darker than nord4
    yazi = Color(0xFF2E3440), // nord0
    yazi2 = Color(0xFF4C566A), // nord3
    ton = lerp(Color(0xFFECEFF4), Color(0xFF3F6C94), 0.25f),
    tonUstu = Color(0xFF162B40),
    vurgu = Color(0xFF3F6C94), // deep Frost for WCAG AA on Snow Storm
    vurguUstu = Color(0xFFFFFFFF),
    uyari = Color(0xFFB8860B),
    kritik = Color(0xFFB44852),
    durumTamam = Color(0xFF4F7A48),
    durumBekliyor = Color(0xFFB8860B),
)

// Rosé Pine (MIT) — https://github.com/rose-pine/rose-pine-theme (main / Dawn)
internal val RosePineDark = RubyColors(
    zemin = Color(0xFF191724), // base
    yuzey1 = Color(0xFF1F1D2E), // surface
    yuzey2 = Color(0xFF26233A), // overlay
    yuzey3 = Color(0xFF403D52), // highlight med
    kenar = Color(0xFF524F67), // highlight high
    yazi = Color(0xFFE0DEF4), // text
    yazi2 = Color(0xFF908CAA), // subtle
    ton = lerp(Color(0xFF191724), Color(0xFFEBBCBA), 0.25f),
    tonUstu = Color(0xFFFCEAE9),
    vurgu = Color(0xFFEBBCBA), // rose
    vurguUstu = Color(0xFF191724), // base
    uyari = Color(0xFFF6C177), // gold
    kritik = Color(0xFFEB6F92), // love
    durumTamam = Color(0xFF9CCFD8), // foam
    durumBekliyor = Color(0xFFF6C177), // gold
)

internal val RosePineLight = RubyColors(
    zemin = Color(0xFFFAF4ED), // base
    yuzey1 = Color(0xFFF2E9E1), // overlay
    yuzey2 = Color(0xFFFFFAF3), // surface
    yuzey3 = Color(0xFFDFDAD9), // highlight med
    kenar = Color(0xFFCECACD), // highlight high
    yazi = Color(0xFF575279), // text
    yazi2 = Color(0xFF666282), // adjusted subtle for WCAG AA on base & overlay
    ton = lerp(Color(0xFFFAF4ED), Color(0xFFD7827E), 0.25f),
    tonUstu = Color(0xFF4A1C20),
    vurgu = Color(0xFFD7827E), // rose
    vurguUstu = Color(0xFF23181C),
    uyari = Color(0xFFEA9D34), // gold
    kritik = Color(0xFFB4637A), // love
    durumTamam = Color(0xFF56949F), // foam
    durumBekliyor = Color(0xFFEA9D34), // gold
)

// Tokyo Night (MIT) — https://github.com/folke/tokyonight.nvim (Night / Day)
internal val TokyoNightDark = RubyColors(
    zemin = Color(0xFF16161E), // bg_dark
    yuzey1 = Color(0xFF1A1B26), // bg
    yuzey2 = Color(0xFF24283B), // storm bg
    yuzey3 = Color(0xFF292E42), // bg_highlight
    kenar = Color(0xFF414868), // terminal_black
    yazi = Color(0xFFC0CAF5), // fg
    yazi2 = Color(0xFFA9B1D6), // fg_dark
    ton = lerp(Color(0xFF16161E), Color(0xFF7AA2F7), 0.25f),
    tonUstu = Color(0xFFDCE8FE),
    vurgu = Color(0xFF7AA2F7), // blue
    vurguUstu = Color(0xFF15161E),
    uyari = Color(0xFFE0AF68), // yellow
    kritik = Color(0xFFF7768E), // red
    durumTamam = Color(0xFF9ECE6A), // green
    durumBekliyor = Color(0xFFE0AF68), // yellow
)

internal val TokyoNightLight = RubyColors(
    zemin = Color(0xFFE1E2E7), // bg
    yuzey1 = Color(0xFFE9EBEF), // surface low
    yuzey2 = Color(0xFFF4F5F8), // elevated card
    yuzey3 = Color(0xFFD0D5E3), // bg_dark
    kenar = Color(0xFFB4B8CC), // one step darker than bg_dark
    yazi = Color(0xFF343B58), // deep indigo-slate fg
    yazi2 = Color(0xFF535A75), // muted indigo-slate for WCAG AA
    ton = lerp(Color(0xFFE1E2E7), Color(0xFF3760BF), 0.25f),
    tonUstu = Color(0xFF182C5C),
    vurgu = Color(0xFF3760BF), // blue
    vurguUstu = Color(0xFFFFFFFF),
    uyari = Color(0xFF8C6C3E), // yellow
    kritik = Color(0xFFF52A65), // red
    durumTamam = Color(0xFF587539), // green
    durumBekliyor = Color(0xFF8C6C3E), // yellow
)

/**
 * Resolves static [RubyColors] for any [ThemePalette] + dark/light + [CatppuccinFlavor].
 * For [ThemePalette.RUBY], resolves static [ColorSchemeId] (falling back to Tela if DINAMIK).
 *
 * Herhangi bir [ThemePalette] + koyu/açık + [CatppuccinFlavor] için sabit [RubyColors] döner.
 * [ThemePalette.RUBY] için sabit [ColorSchemeId] çözer (DINAMIK ise Tela'ya düşer).
 */
fun paletteRubyColors(
    palette: ThemePalette,
    dark: Boolean,
    catppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.MOCHA,
    rubyScheme: ColorSchemeId = ColorSchemeId.TELA,
): RubyColors = when (palette) {
    ThemePalette.RUBY -> {
        val pair = RubyColorSchemes[rubyScheme] ?: RubyColorSchemes.getValue(ColorSchemeId.TELA)
        if (dark) pair.first else pair.second
    }

    ThemePalette.EVERFOREST -> if (dark) EverforestDark else EverforestLight

    ThemePalette.CATPPUCCIN -> if (dark) {
        when (catppuccinFlavor) {
            CatppuccinFlavor.FRAPPE -> CatppuccinFrappe
            CatppuccinFlavor.MACCHIATO -> CatppuccinMacchiato
            CatppuccinFlavor.MOCHA -> CatppuccinMocha
        }
    } else {
        CatppuccinLatte
    }

    ThemePalette.GRUVBOX -> if (dark) GruvboxDark else GruvboxLight
    ThemePalette.NORD -> if (dark) NordDark else NordLight
    ThemePalette.ROSE_PINE -> if (dark) RosePineDark else RosePineLight
    ThemePalette.TOKYO_NIGHT -> if (dark) TokyoNightDark else TokyoNightLight
}

/**
 * Linearly interpolates every token of [RubyColors] for smooth palette switches.
 * Akıcı palet geçişleri için [RubyColors]'ın tüm token'larını doğrusal olarak ara değerler.
 */
internal fun lerpRubyColors(start: RubyColors, stop: RubyColors, fraction: Float): RubyColors {
    val t = fraction.coerceIn(0f, 1f)
    if (t <= 0f) return start
    if (t >= 1f) return stop
    return RubyColors(
        zemin = lerp(start.zemin, stop.zemin, t),
        yuzey1 = lerp(start.yuzey1, stop.yuzey1, t),
        yuzey2 = lerp(start.yuzey2, stop.yuzey2, t),
        yuzey3 = lerp(start.yuzey3, stop.yuzey3, t),
        kenar = lerp(start.kenar, stop.kenar, t),
        yazi = lerp(start.yazi, stop.yazi, t),
        yazi2 = lerp(start.yazi2, stop.yazi2, t),
        ton = lerp(start.ton, stop.ton, t),
        tonUstu = lerp(start.tonUstu, stop.tonUstu, t),
        vurgu = lerp(start.vurgu, stop.vurgu, t),
        vurguUstu = lerp(start.vurguUstu, stop.vurguUstu, t),
        uyari = lerp(start.uyari, stop.uyari, t),
        kritik = lerp(start.kritik, stop.kritik, t),
        durumTamam = lerp(start.durumTamam, stop.durumTamam, t),
        durumBekliyor = lerp(start.durumBekliyor, stop.durumBekliyor, t),
    )
}

/**
 * Maps Android 12+ Material You dynamic colors onto RUBY tokens. Falls back to Tela below API 31.
 * Android 12+ Material You dinamik renklerini RUBY token'larına eşler. API 31 altında Tela'ya düşer.
 */
internal fun dynamicRubyColors(context: Context, dark: Boolean): RubyColors {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return if (dark) TelaDark else TelaLight
    }
    val cs = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return RubyColors(
        zemin = cs.surface,
        yuzey1 = cs.surfaceContainerLow,
        yuzey2 = cs.surfaceContainer,
        yuzey3 = cs.surfaceContainerHighest,
        kenar = cs.outlineVariant,
        yazi = cs.onSurface,
        yazi2 = cs.onSurfaceVariant,
        ton = cs.primaryContainer,
        tonUstu = cs.onPrimaryContainer,
        vurgu = cs.primary,
        vurguUstu = cs.onPrimary,
        uyari = if (dark) TelaDark.uyari else TelaLight.uyari,
        kritik = if (dark) TelaDark.kritik else TelaLight.kritik,
        durumTamam = if (dark) TelaDark.durumTamam else TelaLight.durumTamam,
        durumBekliyor = if (dark) TelaDark.durumBekliyor else TelaLight.durumBekliyor,
    )
}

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

/**
 * Adjusts the chroma of tonal container tokens ([RubyColors.ton], [RubyColors.tonUstu]) in OKLab
 * while preserving lightness L so WCAG AA contrast holds across 0..200% saturation.
 *
 * Tonlu kap token'larının ([RubyColors.ton], [RubyColors.tonUstu]) doygunluğunu OKLab uzayında
 * açıklık L'yi koruyarak ölçekler; böylece %0..%200 aralığında WCAG AA kontrastı korunur.
 */
fun adjustContainerSaturation(
    colors: RubyColors,
    saturationPercent: Int,
): RubyColors {
    val clamped = saturationPercent.coerceIn(
        Settings.MIN_CONTAINER_SATURATION,
        Settings.MAX_CONTAINER_SATURATION,
    )
    if (clamped == Settings.DEFAULT_CONTAINER_SATURATION) return colors
    val factor = clamped / 100.0
    return colors.copy(
        ton = scaleOkLabChroma(colors.ton, factor),
        tonUstu = scaleOkLabChroma(colors.tonUstu, factor),
    )
}

/**
 * Resolves filled button (container, content) colors for the selected [ButtonColorRole].
 * Seçili [ButtonColorRole] için dolu düğme (zemin, metin) renk çiftini döner.
 */
fun resolveButtonColors(
    colors: RubyColors,
    role: ButtonColorRole,
): Pair<Color, Color> = when (role) {
    ButtonColorRole.PRIMARY -> colors.vurgu to colors.vurguUstu
    ButtonColorRole.SECONDARY -> colors.ton to colors.tonUstu
    ButtonColorRole.TERTIARY -> {
        val bg = rotateOkLabHue(colors.vurgu, degrees = 60.0)
        val darkInk = Color(0xFF0E1716)
        val lightInk = Color.White
        val fg = if (contrastRatio(bg, darkInk) >= contrastRatio(bg, lightInk)) darkInk else lightInk
        bg to fg
    }
    ButtonColorRole.NEUTRAL -> colors.yuzey3 to colors.yazi
}

private fun scaleOkLabChroma(color: Color, factor: Double): Color {
    val lab = WallpaperColorMatcher.colorToOkLab(color)
    val scaled = OkLab(l = lab.l, a = lab.a * factor, b = lab.b * factor)
    return Color(WallpaperColorMatcher.okLabToArgb(scaled)).copy(alpha = color.alpha)
}

private fun rotateOkLabHue(color: Color, degrees: Double): Color {
    val lab = WallpaperColorMatcher.colorToOkLab(color)
    val rad = degrees * PI / 180.0
    val cosA = cos(rad)
    val sinA = sin(rad)
    val rotated = OkLab(
        l = lab.l,
        a = lab.a * cosA - lab.b * sinA,
        b = lab.a * sinA + lab.b * cosA,
    )
    return Color(WallpaperColorMatcher.okLabToArgb(rotated)).copy(alpha = color.alpha)
}

private fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05) / (lo + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    fun linear(c: Float): Double {
        val v = c.toDouble().coerceIn(0.0, 1.0)
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
}
