// Default RUBY wallpaper: procedural faceted crystals on a dark/light base with a soft tela glow.
// Varsayılan RUBY duvar kâğıdı: koyu/açık zemin üstünde hafif tela ışımalı, prosedürel fasetli kristaller.
package com.shurai.ruby.core.designsystem.wallpaper

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
 * Wallpaper artwork palette. These are fixed on purpose: the wallpaper is an illustration from
 * Figma (component set 9:691), not UI chrome, so it does not follow colour tokens.
 *
 * Duvar kâğıdı çizim paleti. Bilerek sabit: duvar kâğıdı Figma'dan (bileşen seti 9:691) bir çizim,
 * arayüz parçası değil; bu yüzden renk token'larını izlemez.
 */
private class WallpaperPalette(
    val base: Color,
    val glow: Color,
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

private val DarkPalette = WallpaperPalette(
    base = Color(0xFF0A1212),
    glow = Color(0xFF1E8C7E),
    edge = Color(0xFF9BEADC).copy(alpha = 0.12f),
    stops = listOf(
        0f to Color(0xFF051615),
        0.5f to Color(0xFF0A3934),
        0.8f to Color(0xFF146A60),
        1f to Color(0xFF3EBFAB),
    ),
)

private val LightPalette = WallpaperPalette(
    base = Color(0xFFEAF4F2),
    glow = Color(0xFF5ED8C6),
    edge = Color(0xFF0F5A52).copy(alpha = 0.10f),
    stops = listOf(
        0f to Color(0xFF7DC4B8),
        0.5f to Color(0xFFA9DED5),
        0.8f to Color(0xFFCFEEE8),
        1f to Color(0xFFF7FCFB),
    ),
)

private class Face(val path: Path, val color: Color)

/**
 * Draws the wallpaper. Paths are built in drawWithCache, i.e. only when the size changes, never per frame;
 * there is no animation, so an idle home screen does no drawing work.
 *
 * Duvar kâğıdını çizer. Path'ler drawWithCache içinde, yani yalnızca boyut değişince kurulur, her karede değil;
 * animasyon yok, bu yüzden boştaki ana ekran çizim işi yapmaz.
 */
@Composable
fun RubyWallpaper(dark: Boolean, modifier: Modifier = Modifier) {
    val palette = if (dark) DarkPalette else LightPalette
    Spacer(
        modifier = modifier
            .fillMaxSize()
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
                    colors = listOf(palette.glow.copy(alpha = 0.35f), palette.glow.copy(alpha = 0f)),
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
