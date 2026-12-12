// RubyFonts: the bundled font families (same set as rubychat) and the Material typography built from them.
// RubyFonts: gömülü yazı tipi aileleri (rubychat ile aynı takım) ve onlardan kurulan Material tipografisi.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.shurai.ruby.core.designsystem.R
import com.shurai.ruby.core.model.FontChoice

// Files are latin + latin-ext subsets (Turkish included), licensed OFL 1.1: docs/yazi-tipleri/.
// Dosyalar latin + latin-ext alt kümeleri (Türkçe dahil), OFL 1.1 lisanslı: docs/yazi-tipleri/.
private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val MapleMono = FontFamily(
    Font(R.font.maple_mono_regular, FontWeight.Normal),
    Font(R.font.maple_mono_medium, FontWeight.Medium),
    Font(R.font.maple_mono_semibold, FontWeight.SemiBold),
    Font(R.font.maple_mono_bold, FontWeight.Bold),
)

// Atkinson ships two weights; Compose picks the nearest for Medium/SemiBold.
// Atkinson iki ağırlıkla gelir; Compose Medium/SemiBold için en yakınını seçer.
private val Atkinson = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold),
)

fun FontChoice.fontFamily(): FontFamily = when (this) {
    FontChoice.INTER -> Inter
    FontChoice.SYSTEM -> FontFamily.Default
    FontChoice.ATKINSON -> Atkinson
    FontChoice.MAPLE_MONO -> MapleMono
}

/**
 * Material's default type scale with every style switched to [family]. Text without an explicit
 * style inherits bodyLarge, so the whole app follows the choice without touching each screen.
 *
 * Material'ın varsayılan yazı ölçeği, bütün stiller [family]'ye çevrilmiş. Stil verilmeyen Text
 * bodyLarge'ı devralır; böylece her ekrana dokunmadan bütün uygulama seçimi izler.
 */
internal fun rubyTypography(family: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}
