// Extracts dark dominant background and vibrant light accent colors from album artwork without androidx.palette.
// Why custom: project rule forbids adding new libraries; a compact HSV histogram on a 32x32 sample is fast on IO.
//
// androidx.palette olmadan albüm kapağından koyu baskın zemin ve canlı açık vurgu rengi çıkarır.
// Neden özel: proje kuralı yeni kütüphane yasaklar; 32x32 örnekte HSV histogramı IO'da çok hızlıdır.
package com.shurai.ruby.core.platform.widget

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Extracted album-art color set in ARGB format.
 * Albüm kapağından çıkarılan ARGB renk takımı.
 */
data class AlbumArtColors(
    val surfaceArgb: Int,
    val accentArgb: Int,
    val onSurfaceArgb: Int,
    val onAccentArgb: Int,
)

/**
 * Scales [source] down so its longest edge is at most [maxPx], keeping aspect ratio.
 * Must be called on a background/IO dispatcher.
 *
 * [source] görselini en uzun kenarı en çok [maxPx] olacak biçimde oranı koruyarak küçültür.
 * Arka plan/IO iş parçacığında çağrılmalıdır.
 */
fun downscaleBitmap(source: Bitmap, maxPx: Int = 256): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= 0 || h <= 0) return source
    val longest = max(w, h)
    if (longest <= maxPx) return source
    val scale = maxPx.toFloat() / longest.toFloat()
    val targetW = (w * scale).roundToInt().coerceAtLeast(1)
    val targetH = (h * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
}

/**
 * Computes a dark dominant background color and a vibrant light accent color from [bitmap].
 * Runs quickly by downsampling to 32×32 and bucketing pixels into 24 hue bins.
 *
 * [bitmap]'ten koyu baskın zemin rengi ve canlı açık vurgu rengi hesaplar.
 * 32×32'ye küçültüp pikselleri 24 renk tonu kutusuna ayırarak hızlı çalışır.
 */
fun extractAlbumArtColors(bitmap: Bitmap): AlbumArtColors {
    val sample = if (bitmap.width > SAMPLE_SIZE || bitmap.height > SAMPLE_SIZE) {
        Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE, SAMPLE_SIZE, true)
    } else {
        bitmap
    }
    val pixels = IntArray(sample.width * sample.height)
    sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
    if (sample !== bitmap) {
        sample.recycle()
    }

    val binCount = 24
    val dominantWeight = FloatArray(binCount)
    val vibrantWeight = FloatArray(binCount)
    val hueSum = FloatArray(binCount)
    val satSum = FloatArray(binCount)
    val count = IntArray(binCount)
    val hsv = FloatArray(3)

    var totalR = 0L
    var totalG = 0L
    var totalB = 0L
    var opaqueCount = 0

    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        totalR += r
        totalG += g
        totalB += b
        opaqueCount++

        Color.RGBToHSV(r, g, b, hsv)
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]
        val bin = ((h / 360f) * binCount).toInt().coerceIn(0, binCount - 1)

        // Dominant prefers mid-to-dark rich colors, avoiding pure black/white extremes.
        // Baskın renk saf siyah/beyaz uçları dışlayıp orta-koyu zengin tonları yeğler.
        val domScore = (0.35f + s * 0.65f) * (1f - kotlin.math.abs(v - 0.45f))
        dominantWeight[bin] += domScore.coerceAtLeast(0.05f)

        // Accent strongly favors saturated, bright hues so controls stand out cleanly.
        // Vurgu, denetimlerin net ayrışması için doygun ve parlak tonları güçlü biçimde yeğler.
        val vibScore = (s * s) * (0.25f + v * 0.75f)
        vibrantWeight[bin] += vibScore

        hueSum[bin] += h
        satSum[bin] += s
        count[bin]++
    }

    if (opaqueCount == 0) {
        return AlbumArtColors(
            surfaceArgb = 0xFF182222.toInt(),
            accentArgb = 0xFF5ED8C6.toInt(),
            onSurfaceArgb = 0xFFF2F6F6.toInt(),
            onAccentArgb = 0xFF061E1B.toInt(),
        )
    }

    var bestDomBin = 0
    var bestVibBin = 0
    for (i in 1 until binCount) {
        if (dominantWeight[i] > dominantWeight[bestDomBin]) bestDomBin = i
        if (vibrantWeight[i] > vibrantWeight[bestVibBin]) bestVibBin = i
    }

    val domHue = if (count[bestDomBin] > 0) hueSum[bestDomBin] / count[bestDomBin] else 0f
    val domSat = if (count[bestDomBin] > 0) satSum[bestDomBin] / count[bestDomBin] else 0f

    // Clamp surface to a deep, legible dark tone so white/light text always keeps ≥ 7:1 contrast.
    // Zemini derin, okunaklı koyu tona sabitle ki açık metin her zaman ≥ 7:1 kontrast korusun.
    val surfaceHsv = floatArrayOf(
        domHue,
        if (domSat < 0.08f) 0.06f else domSat.coerceIn(0.28f, 0.58f),
        0.18f,
    )
    val surfaceArgb = Color.HSVToColor(surfaceHsv)

    val vibHasColor = vibrantWeight[bestVibBin] > 0.4f && count[bestVibBin] > 0
    val accentHue = if (vibHasColor) hueSum[bestVibBin] / count[bestVibBin] else domHue
    val accentSat = if (vibHasColor) {
        (satSum[bestVibBin] / count[bestVibBin]).coerceIn(0.50f, 0.82f)
    } else {
        // Monochrome artwork: keep a clean low-saturation light accent.
        // Tek renkli kapak: temiz, düşük doygunluklu açık vurgu kullan.
        min(domSat, 0.14f)
    }
    val accentArgb = Color.HSVToColor(floatArrayOf(accentHue, accentSat, 0.90f))

    val onSurfaceArgb = Color.HSVToColor(floatArrayOf(domHue, 0.08f, 0.95f))
    val onAccentArgb = Color.HSVToColor(floatArrayOf(accentHue, 0.45f, 0.12f))

    return AlbumArtColors(
        surfaceArgb = surfaceArgb,
        accentArgb = accentArgb,
        onSurfaceArgb = onSurfaceArgb,
        onAccentArgb = onAccentArgb,
    )
}

private const val SAMPLE_SIZE = 32
