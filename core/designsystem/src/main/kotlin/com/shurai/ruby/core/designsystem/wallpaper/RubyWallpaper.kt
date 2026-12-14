// Default RUBY wallpaper: procedural faceted crystals derived from the active colour scheme's accent.
// Varsayılan RUBY duvar kâğıdı: etkin renk şemasının vurgusundan türetilen prosedürel fasetli kristaller.
package com.shurai.ruby.core.designsystem.wallpaper

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperAdjustments
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Design unit of the Figma frame. / Figma çerçevesinin tasarım birimi.
private const val DESIGN_W = 412f
private const val DESIGN_H = 915f

/**
 * Facet palette derived from the active theme tokens so the crystal wallpaper follows every colour
 * scheme (Tela, Yakut, Gece, Lavanta, Kehribar, Dinamik).
 *
 * Etkin tema token'larından türetilen faset paleti; kristal duvar kâğıdı her renk şemasını izler
 * (Tela, Yakut, Gece, Lavanta, Kehribar, Dinamik).
 */
internal data class WallpaperPalette(
    val base: Color,
    val glow: Color,
    val glowAlpha: Float,
    val edge: Color,
    val stops: List<Pair<Float, Color>>,
) {
    fun color(t: Float): Color {
        val v = t.coerceIn(0f, 1f)
        for (i in 1 until stops.size) {
            val (p1, c1) = stops[i]
            if (v <= p1) {
                val (p0, c0) = stops[i - 1]
                val f = if (p1 == p0) 0f else (v - p0) / (p1 - p0)
                return lerp(c0, c1, f)
            }
        }
        return stops.last().second
    }
}

internal fun paletteFor(dark: Boolean, colors: RubyColors, saturationPercent: Int): WallpaperPalette {
    val basePalette = if (dark) {
        WallpaperPalette(
            base = colors.zemin,
            glow = colors.vurgu,
            glowAlpha = 0.28f,
            edge = lerp(colors.vurgu, Color.White, 0.45f).copy(alpha = 0.14f),
            stops = listOf(
                0f to lerp(colors.zemin, colors.vurgu, 0.08f),
                0.5f to lerp(colors.zemin, colors.vurgu, 0.28f),
                0.8f to lerp(colors.zemin, colors.vurgu, 0.56f),
                1f to lerp(colors.zemin, colors.vurgu, 0.85f),
            ),
        )
    } else {
        WallpaperPalette(
            base = colors.zemin,
            glow = colors.vurgu,
            glowAlpha = 0.22f,
            edge = colors.vurgu.copy(alpha = 0.12f),
            stops = listOf(
                0f to lerp(colors.vurgu, Color.White, 0.42f),
                0.5f to lerp(colors.vurgu, Color.White, 0.64f),
                0.8f to lerp(colors.vurgu, Color.White, 0.82f),
                1f to lerp(colors.vurgu, Color.White, 0.96f),
            ),
        )
    }
    if (saturationPercent == Settings.DEFAULT_WALLPAPER_SATURATION) return basePalette
    return basePalette.copy(
        base = basePalette.base.withSaturationPercent(saturationPercent),
        glow = basePalette.glow.withSaturationPercent(saturationPercent),
        edge = basePalette.edge.withSaturationPercent(saturationPercent),
        stops = basePalette.stops.map { (pos, c) -> pos to c.withSaturationPercent(saturationPercent) },
    )
}

private class Face(val path: Path, val color: Color)

/**
 * Draws the wallpaper. Paths are built in drawWithCache, i.e. only when the size or palette changes,
 * never per frame; there is no animation, so an idle home screen does no drawing work.
 *
 * Duvar kâğıdını çizer. Path'ler drawWithCache içinde, yani yalnızca boyut ya da palet değişince kurulur,
 * her karede değil; animasyon yok, bu yüzden boştaki ana ekran çizim işi yapmaz.
 */
@Composable
fun RubyWallpaper(
    dark: Boolean,
    modifier: Modifier = Modifier,
    colors: RubyColors = RubyTheme.colors,
    adjustments: WallpaperAdjustments = WallpaperAdjustments.NONE,
    scrollProgress: Float = 0.5f,
    // When given, read at draw time instead of [scrollProgress] (no recomposition while swiping).
    // Verilirse [scrollProgress] yerine çizim anında okunur (kaydırırken yeniden oluşturma yok).
    scrollProgressProvider: (() -> Float)? = null,
    currentPage: Int = 0,
    pageCount: Int = 1,
) {
    val palette = remember(dark, colors, adjustments.saturation) {
        paletteFor(dark, colors, adjustments.saturation)
    }
    val effectiveDim = adjustments.effectiveDimPercent(dark)
    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .wallpaperTransformAndBlur(
                    adjustments = adjustments,
                    scrollProgress = scrollProgressProvider ?: { scrollProgress },
                    currentPage = currentPage,
                    pageCount = pageCount,
                )
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val sx = w / DESIGN_W
                    val sy = h / DESIGN_H
                    val sr = min(sx, sy)
                    val glow = Brush.radialGradient(
                        colors = listOf(
                            palette.glow.copy(alpha = palette.glowAlpha),
                            palette.glow.copy(alpha = 0f),
                        ),
                        center = Offset(0.8f * w, 0.82f * h),
                        radius = 0.7f * max(w, h),
                    )
                    val faces = gemFaces(338f * sx, 800f * sy, 250f * sr, 0.2f, palette) +
                        gemFaces(352f * sx, 268f * sy, 30f * sr, -0.25f, palette)
                    val edgeStroke = Stroke(width = 1f)
                    onDrawBehind {
                        drawRect(color = palette.base)
                        drawRect(brush = glow)
                        for (face in faces) {
                            drawPath(path = face.path, color = face.color)
                            drawPath(path = face.path, color = palette.edge, style = edgeStroke)
                        }
                    }
                },
        )
        WallpaperDimScrim(
            dimPercent = effectiveDim,
            modifier = Modifier.matchParentSize(),
        )
    }
}

/**
 * One octagonal brilliant seen from above: 8 star triangles, 8 kite triangles and the table octagon.
 * Tepeden görülen sekizgen bir pırlanta: 8 yıldız üçgeni, 8 uçurtma üçgeni ve tabla sekizgeni.
 */
private fun gemFaces(cx: Float, cy: Float, r: Float, rot: Float, palette: WallpaperPalette): List<Face> {
    val n = 8
    val step = (2.0 * PI / n).toFloat()
    val eighth = (PI / 8.0).toFloat()
    val table = Array(n) { i ->
        val a = rot + i * step
        Offset(cx + 0.5f * r * cos(a), cy + 0.5f * r * sin(a))
    }
    val girdle = Array(n) { i ->
        val a = rot + i * step + eighth
        Offset(cx + r * cos(a), cy + r * sin(a))
    }
    val faces = ArrayList<Face>(2 * n + 1)
    for (i in 0 until n) {
        val star = listOf(table[i], table[(i + 1) % n], girdle[i])
        faces += Face(polygon(star), palette.color(shade(star, cx, cy, 0f)))
        val kite = listOf(girdle[(i - 1 + n) % n], table[i], girdle[i])
        faces += Face(polygon(kite), palette.color(shade(kite, cx, cy, -0.18f)))
    }
    faces += Face(polygon(table.toList()), palette.color(0.62f))
    return faces
}

/** Light from the top-left: L = (-0.6, -0.8). / Işık sol üstten: L = (-0,6, -0,8). */
private fun shade(points: List<Offset>, cx: Float, cy: Float, offset: Float): Float {
    var mx = 0f
    var my = 0f
    for (p in points) {
        mx += p.x
        my += p.y
    }
    val dx = mx / points.size - cx
    val dy = my / points.size - cy
    val len = sqrt(dx * dx + dy * dy)
    val dot = if (len == 0f) 0f else (dx * -0.6f + dy * -0.8f) / len
    return (0.5f + 0.5f * dot + offset).coerceIn(0f, 1f)
}

private fun polygon(points: List<Offset>): Path = Path().apply {
    moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
    close()
}
