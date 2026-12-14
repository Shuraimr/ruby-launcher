// Shared RUBY surface composable combining background fill, static pre-blurred wallpaper backdrop,
// border / layer outline, and directional shadow driven strictly by RubyTheme.surfaces tokens.
//
// Zemin dolgusu, statik ön-bulanık duvar kâğıdı arka planı, kenarlık / katman kenarı ve yönlü gölgeyi
// yalnızca RubyTheme.surfaces token'larından okuyan ortak RUBY yüzey bileşeni.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.rubyBackdrop
import com.shurai.ruby.core.model.ShadowDirection

/**
 * Semantic surface category determining which [com.shurai.ruby.core.designsystem.theme.RubySurfaces]
 * opacity, border and shadow tokens apply.
 *
 * Hangi [com.shurai.ruby.core.designsystem.theme.RubySurfaces] opaklık, kenarlık ve gölge
 * token'larının uygulanacağını belirleyen anlamsal yüzey rolü.
 */
enum class SurfaceRole {
    /** Widgets, search pill, folder cards on the home screen. / Ana ekrandaki widget, arama hapı ve klasörler. */
    FOREGROUND,

    /** Context menus, popups, recent-apps menu. / Bağlam menüleri ve açılır menüler. */
    MENU,

    /** Bottom sheets. / Alt sayfalar. */
    SHEET,

    /** Settings cards and grouped panels inside full-screen pages. / Tam ekran sayfaların içindeki ayar kartları. */
    CARD,

    /** Full-screen overlay backgrounds (Settings, Drawer, Search). / Tam ekran yüzey zeminleri (Ayarlar, Çekmece, Arama). */
    FULL_SCREEN,
}

/**
 * Unified surface for RUBY components. Replaces ad-hoc `Surface` + hardcoded alpha/border/shadow
 * so every UI Style slider updates the entire launcher consistently.
 *
 * RUBY bileşenleri için tek ortak yüzey. Dağınık `Surface` + sabit opaklık/kenar/gölge kullanımlarının
 * yerini alır; böylece her Arayüz stili kaydırıcısı tüm başlatıcıyı tutarlı günceller.
 */
@Composable
fun RubySurface(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.FOREGROUND,
    shape: Shape = RubyTheme.corners.shape(24.dp),
    color: Color? = null,
    baseAlpha: Float? = null,
    contentColor: Color = RubyTheme.colors.yazi,
    baseShadowElevation: Dp = defaultShadowElevation(role),
    borderOverride: BorderStroke? = null,
    useBackdrop: Boolean = role != SurfaceRole.CARD,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces

    val baseColor = color ?: when (role) {
        SurfaceRole.FOREGROUND -> colors.yuzey2
        SurfaceRole.MENU -> colors.yuzey2
        SurfaceRole.SHEET -> colors.yuzey1
        SurfaceRole.CARD -> colors.yuzey2
        SurfaceRole.FULL_SCREEN -> colors.yuzey1
    }

    val resolvedAlpha = when (role) {
        SurfaceRole.FOREGROUND -> surfaces.effectiveForegroundAlpha(baseAlpha ?: 0.94f)
        SurfaceRole.MENU -> (surfaces.menuOpacity * (baseAlpha ?: 1f)).coerceIn(0f, 1f)
        SurfaceRole.SHEET -> (surfaces.sheetOpacity * (baseAlpha ?: 1f)).coerceIn(0f, 1f)
        SurfaceRole.CARD -> (baseAlpha ?: 1f).coerceIn(0f, 1f)
        SurfaceRole.FULL_SCREEN -> (surfaces.surfaceOpacity * (baseAlpha ?: 1f)).coerceIn(0f, 1f)
    }

    val resolvedBorder: BorderStroke? = when {
        borderOverride != null -> borderOverride
        role == SurfaceRole.MENU || role == SurfaceRole.SHEET -> {
            if (surfaces.borderEnabled && surfaces.borderWidth > 0.dp) {
                BorderStroke(surfaces.borderWidth, surfaces.resolveBorderColor(colors))
            } else {
                null
            }
        }

        role == SurfaceRole.FOREGROUND || role == SurfaceRole.CARD -> {
            if (surfaces.layerOutline) {
                BorderStroke(1.dp, surfaces.layerOutlineColor(colors))
            } else {
                null
            }
        }

        else -> null
    }

    val effectiveShadow = surfaces.effectiveShadowElevation(baseShadowElevation)
    val shouldDrawBackdrop = useBackdrop && surfaces.backgroundBlurEnabled && resolvedAlpha < 0.995f

    var surfaceModifier = modifier
    if (effectiveShadow > 0.dp) {
        if (surfaces.shadowDirection == ShadowDirection.TOP_LEFT) {
            // Subtle bottom-right directional offset shadow for top-left light source (no neon/glow).
            // Sol üst ışık kaynağı için sağ alta kaydırılmış yumuşak gölge (neon/parlama yok).
            val shadowAlpha = (0.14f * (surfaces.shadowStrength / 50f)).coerceIn(0.04f, 0.28f)
            surfaceModifier = surfaceModifier.drawBehind {
                val dx = (effectiveShadow.toPx() * 0.35f).coerceAtMost(14f)
                val dy = (effectiveShadow.toPx() * 0.45f).coerceAtMost(18f)
                val outline = shape.createOutline(size, layoutDirection, this)
                translate(left = dx, top = dy) {
                    val shadowColor = Color.Black.copy(alpha = shadowAlpha)
                    when (outline) {
                        is Outline.Rectangle -> drawRect(color = shadowColor)
                        is Outline.Rounded -> {
                            val p = Path().apply { addRoundRect(outline.roundRect) }
                            drawPath(path = p, color = shadowColor)
                        }
                        is Outline.Generic -> drawPath(path = outline.path, color = shadowColor)
                    }
                }
            }
        }
        surfaceModifier = surfaceModifier.shadow(
            elevation = effectiveShadow,
            shape = shape,
            clip = false,
        )
    }

    if (shouldDrawBackdrop) {
        surfaceModifier = surfaceModifier.rubyBackdrop(shape = shape, enabled = true)
    }

    surfaceModifier = surfaceModifier
        .clip(shape)
        .background(baseColor.copy(alpha = resolvedAlpha), shape)

    if (resolvedBorder != null) {
        surfaceModifier = surfaceModifier.border(resolvedBorder, shape)
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        // Children keep their own size (no propagateMinConstraints): callers align them with
        // Modifier.align, e.g. the drawer's bottom panel. A child that must fill the surface says
        // fillMaxSize itself. (Propagating min size once stretched that panel over the whole drawer.)
        // Çocuklar kendi boyutunu korur (propagateMinConstraints yok): çağıranlar Modifier.align ile
        // hizalar, ör. çekmecenin alt paneli. Yüzeyi doldurması gereken çocuk fillMaxSize'ı kendisi
        // yazar. (En küçük boyutu yaymak bir kez o paneli bütün çekmeceye germişti.)
        Box(modifier = surfaceModifier, content = content)
    }
}

private fun defaultShadowElevation(role: SurfaceRole): Dp = when (role) {
    SurfaceRole.FOREGROUND -> 0.dp
    SurfaceRole.MENU -> 8.dp
    SurfaceRole.SHEET -> 8.dp
    SurfaceRole.CARD -> 0.dp
    SurfaceRole.FULL_SCREEN -> 0.dp
}
