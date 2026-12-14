// Off-screen Canvas bitmap renderer for syncing RUBY's crystal or photo wallpaper to Android's
// system home wallpaper (FLAG_SYSTEM) with identical zoom, pan, saturation, blur and dim (G5).
//
// RUBY'nin kristal ya da fotoğraf duvar kâğıdını yakınlaştırma, konum, doygunluk, bulanıklık ve
// karartma dahil birebir aynı biçimde sistem ana ekran duvar kâğıdına (FLAG_SYSTEM) aktarmak için
// ekran dışı Canvas bitmap üreticisi (G5).
package com.shurai.ruby.core.designsystem.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object WallpaperBitmapRenderer {
    private const val DESIGN_W = 412f
    private const val DESIGN_H = 915f

    /**
     * Deterministic summary hash of all inputs that affect the rendered system wallpaper bitmap.
     * Üretilen sistem duvar kâğıdını etkileyen tüm girdilerin deterministik özeti.
     */
    fun computeSyncHash(
        kind: WallpaperKind,
        photoVersion: Long,
        dark: Boolean,
        colors: RubyColors,
        adjustments: WallpaperAdjustments,
        width: Int,
        height: Int,
    ): String {
        val colorPart = if (kind == WallpaperKind.RUBY) {
            "${colors.zemin.toArgb()}_${colors.vurgu.toArgb()}"
        } else {
            "v$photoVersion"
        }
        return listOf(
            kind.name,
            colorPart,
            if (dark) "D" else "L",
            (adjustments.offsetX * 1000f).roundToInt(),
            (adjustments.offsetY * 1000f).roundToInt(),
            (adjustments.zoom * 1000f).roundToInt(),
            adjustments.blur,
            adjustments.dim,
            adjustments.saturation,
            if (adjustments.autoDimDark) 1 else 0,
            width,
            height,
        ).joinToString("|")
    }

    /**
     * Renders the RUBY crystal wallpaper onto an ARGB_8888 [Bitmap] matching [RubyWallpaper] on screen.
     * RUBY kristal duvar kâğıdını ekrandaki [RubyWallpaper] ile aynı görünümde ARGB_8888 bitmap'e çizer.
     */
    fun renderRubyCrystalBitmap(
        width: Int,
        height: Int,
        dark: Boolean,
        colors: RubyColors,
        adjustments: WallpaperAdjustments,
    ): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val palette = paletteFor(dark, colors, adjustments.saturation)
        val baseBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(baseBmp)

        canvas.save()
        applyTransformToCanvas(canvas, w.toFloat(), h.toFloat(), adjustments)

        val wf = w.toFloat()
        val hf = h.toFloat()
        val sx = wf / DESIGN_W
        val sy = hf / DESIGN_H
        val sr = min(sx, sy)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        fillPaint.color = palette.base.toArgb()
        canvas.drawRect(0f, 0f, wf, hf, fillPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0.8f * wf,
                0.82f * hf,
                (0.7f * max(wf, hf)).coerceAtLeast(1f),
                intArrayOf(
                    palette.glow.copy(alpha = palette.glowAlpha).toArgb(),
                    palette.glow.copy(alpha = 0f).toArgb(),
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, glowPaint)

        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = palette.edge.toArgb()
        }
        drawGemFaces(canvas, 338f * sx, 800f * sy, 250f * sr, 0.2f, palette, fillPaint, edgePaint)
        drawGemFaces(canvas, 352f * sx, 268f * sy, 30f * sr, -0.25f, palette, fillPaint, edgePaint)
        canvas.restore()

        return finishBlurAndDim(baseBmp, dark, adjustments)
    }

    /**
     * Renders the user's imported photo with pan, zoom, saturation, blur and dark dimming applied.
     * Kullanıcının fotoğrafını konum, yakınlaştırma, doygunluk, bulanıklık ve karartmayla çizer.
     */
    fun renderPhotoBitmap(
        photoFile: File,
        width: Int,
        height: Int,
        dark: Boolean,
        adjustments: WallpaperAdjustments,
    ): Bitmap? {
        if (!photoFile.exists()) return null
        val src = runCatching { BitmapFactory.decodeFile(photoFile.path) }.getOrNull() ?: return null
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        return try {
            val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)
            canvas.drawColor(AndroidColor.BLACK)

            canvas.save()
            applyTransformToCanvas(canvas, w.toFloat(), h.toFloat(), adjustments)

            // Center-crop src into (w × h) exactly like Compose ContentScale.Crop.
            // Fotoğrafı Compose ContentScale.Crop ile aynı biçimde (w × h) alanına ortadan kırp.
            val scale = max(w.toFloat() / src.width.toFloat(), h.toFloat() / src.height.toFloat())
            val dx = (w - src.width * scale) * 0.5f
            val dy = (h - src.height * scale) * 0.5f
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postTranslate(dx, dy)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val sat = adjustments.saturation.coerceIn(
                Settings.MIN_WALLPAPER_SATURATION,
                Settings.MAX_WALLPAPER_SATURATION,
            )
            if (sat != Settings.DEFAULT_WALLPAPER_SATURATION) {
                val cm = ColorMatrix().apply { setSaturation(sat / 100f) }
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.drawBitmap(src, matrix, paint)
            canvas.restore()

            finishBlurAndDim(outBmp, dark, adjustments)
        } finally {
            src.recycle()
        }
    }

    private fun applyTransformToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        adjustments: WallpaperAdjustments,
    ) {
        val zoom = adjustments.zoom.coerceIn(Settings.MIN_WALLPAPER_ZOOM, Settings.MAX_WALLPAPER_ZOOM)
        val offsetX = adjustments.offsetX.coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
        val offsetY = adjustments.offsetY.coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
        val panReserve = max(abs(offsetX), abs(offsetY)) * 0.25f
        val effectiveScale = maxOf(zoom, 1f + panReserve)
        if (effectiveScale == 1f && offsetX == 0f && offsetY == 0f) return

        val maxTx = (effectiveScale - 1f) * width * 0.5f
        val maxTy = (effectiveScale - 1f) * height * 0.5f
        val tx = (offsetX * maxTx).coerceIn(-maxTx, maxTx)
        val ty = (offsetY * maxTy).coerceIn(-maxTy, maxTy)
        canvas.translate(tx, ty)
        canvas.scale(effectiveScale, effectiveScale, width * 0.5f, height * 0.5f)
    }

    private fun finishBlurAndDim(
        source: Bitmap,
        dark: Boolean,
        adjustments: WallpaperAdjustments,
    ): Bitmap {
        val blurred = if (adjustments.blur > 0) {
            val b = downscaleBlurBitmap(source, adjustments.blur)
            if (b !== source) source.recycle()
            b
        } else {
            source
        }
        val dimPercent = adjustments.effectiveDimPercent(dark)
        if (dimPercent > 0) {
            val canvas = Canvas(blurred)
            val alpha = (dimPercent / 100f * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawColor(AndroidColor.argb(alpha, 0, 0, 0))
        }
        return blurred
    }

    /**
     * Renders a single 1/4-resolution, pre-blurred static backdrop bitmap matching the live wallpaper
     * (zoom, pan, saturation and dim included). Returns null for [WallpaperKind.SYSTEM] where RUBY
     * does not own the wallpaper pixels.
     *
     * Canlı duvar kâğıdıyla birebir aynı (yakınlaştırma, konum, doygunluk ve karartma dahil)
     * 1/4 çözünürlüklü tek bir ön-bulanık statik arka plan bitmap'i üretir. RUBY'nin piksellere
     * erişemediği [WallpaperKind.SYSTEM] için null döner.
     */
    fun renderBackdropBitmap(
        kind: WallpaperKind,
        photoFile: File?,
        screenWidthPx: Int,
        screenHeightPx: Int,
        dark: Boolean,
        colors: RubyColors,
        adjustments: WallpaperAdjustments,
        backgroundBlur: Int,
    ): Bitmap? {
        if (kind == WallpaperKind.SYSTEM) return null
        val targetW = (screenWidthPx / 4).coerceAtLeast(64)
        val targetH = (screenHeightPx / 4).coerceAtLeast(64)
        val combinedBlur = (adjustments.blur + backgroundBlur).coerceIn(
            Settings.MIN_BACKGROUND_BLUR,
            Settings.MAX_BACKGROUND_BLUR,
        )
        // Render without double-blurring first, then apply the combined backdrop blur once.
        // Çift bulanıklığı önlemek için önce bulanıksız çiz, sonra birleşik arka plan bulanıklığını tek kez uygula.
        val unblurredAdj = adjustments.copy(blur = 0)
        val base = when (kind) {
            WallpaperKind.RUBY -> renderRubyCrystalBitmap(
                width = targetW,
                height = targetH,
                dark = dark,
                colors = colors,
                adjustments = unblurredAdj,
            )

            WallpaperKind.PHOTO -> {
                val file = photoFile ?: return null
                renderPhotoBitmap(
                    photoFile = file,
                    width = targetW,
                    height = targetH,
                    dark = dark,
                    adjustments = unblurredAdj,
                ) ?: return null
            }

            WallpaperKind.SYSTEM -> return null
        }
        if (combinedBlur <= 0) return base
        val blurred = downscaleBlurBackdropBitmap(base, combinedBlur)
        if (blurred !== base) base.recycle()
        return blurred
    }

    private fun drawGemFaces(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        rot: Float,
        palette: WallpaperPalette,
        fillPaint: Paint,
        edgePaint: Paint,
    ) {
        val n = 8
        val step = (2.0 * PI / n).toFloat()
        val eighth = (PI / 8.0).toFloat()
        val tableX = FloatArray(n) { i -> cx + 0.5f * r * cos(rot + i * step) }
        val tableY = FloatArray(n) { i -> cy + 0.5f * r * sin(rot + i * step) }
        val girdleX = FloatArray(n) { i -> cx + r * cos(rot + i * step + eighth) }
        val girdleY = FloatArray(n) { i -> cy + r * sin(rot + i * step + eighth) }

        fun drawPoly(xs: FloatArray, ys: FloatArray, shadeT: Float) {
            val path = Path().apply {
                moveTo(xs[0], ys[0])
                for (i in 1 until xs.size) lineTo(xs[i], ys[i])
                close()
            }
            fillPaint.color = palette.color(shadeT).toArgb()
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, edgePaint)
        }

        fun shade(xs: FloatArray, ys: FloatArray, offset: Float): Float {
            var mx = 0f
            var my = 0f
            for (i in xs.indices) {
                mx += xs[i]
                my += ys[i]
            }
            val dx = mx / xs.size - cx
            val dy = my / ys.size - cy
            val len = sqrt(dx * dx + dy * dy)
            val dot = if (len == 0f) 0f else (dx * -0.6f + dy * -0.8f) / len
            return (0.5f + 0.5f * dot + offset).coerceIn(0f, 1f)
        }

        for (i in 0 until n) {
            val next = (i + 1) % n
            val prev = (i - 1 + n) % n
            val starX = floatArrayOf(tableX[i], tableX[next], girdleX[i])
            val starY = floatArrayOf(tableY[i], tableY[next], girdleY[i])
            drawPoly(starX, starY, shade(starX, starY, 0f))

            val kiteX = floatArrayOf(girdleX[prev], tableX[i], girdleX[i])
            val kiteY = floatArrayOf(girdleY[prev], tableY[i], girdleY[i])
            drawPoly(kiteX, kiteY, shade(kiteX, kiteY, -0.18f))
        }
        drawPoly(tableX, tableY, 0.62f)
    }
}
