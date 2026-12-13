// Dominant hue extraction and Material You-like tonal pair derivation for IconStyle.TONAL.
// Why a 24×24 36-bucket histogram: fast enough to compute off-main-thread per app icon without
// external palette libraries, while ignoring transparent and low-saturation gray pixels.
//
// IconStyle.TONAL için baskın renk tonu (hue) çıkarma ve Material You benzeri ton çifti türetme.
// Neden 24×24 36 kovalı histogram: ek kütüphane olmadan uygulama başına ana iş parçacığı dışında
// hızlıca hesaplanır; saydam ve düşük doygunluklu gri pikselleri atar.
package com.shurai.ruby.core.designsystem.icon

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlin.math.abs

private const val SAMPLE_SIZE_PX = 24
private const val MIN_ALPHA = 128
private const val MIN_SATURATION = 0.2f
internal const val HUE_BUCKETS = 36
private const val BUCKET_DEGREES = 360f / HUE_BUCKETS

@Immutable
data class TonalIconColors(
    val background: Color,
    val glyph: Color,
)

/**
 * Downscales [bitmap] to ~24×24 and returns its dominant hue in degrees (0f..350f in 10° buckets),
 * or `null` when no colourful pixels exist (neutral/greyscale icon).
 *
 * [bitmap]'i ~24×24'e küçültüp baskın renk tonunu derece cinsinden döner (10° kovalarla 0f..350f);
 * renkli piksel yoksa `null` (nötr/gri simge) döner.
 */
fun extractDominantHue(bitmap: Bitmap): Float? {
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    val needsScale = bitmap.width > SAMPLE_SIZE_PX || bitmap.height > SAMPLE_SIZE_PX
    val sampled = if (needsScale) {
        Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, true)
    } else {
        bitmap
    }
    return try {
        val pixels = IntArray(sampled.width * sampled.height)
        sampled.getPixels(pixels, 0, sampled.width, 0, 0, sampled.width, sampled.height)
        extractDominantHue(pixels)
    } finally {
        if (needsScale && sampled !== bitmap) {
            sampled.recycle()
        }
    }
}

/** Convenience overload for Compose [ImageBitmap]. / Compose [ImageBitmap] için yardımcı aşırı yük. */
fun extractDominantHue(image: ImageBitmap): Float? = extractDominantHue(image.asAndroidBitmap())

/**
 * Pure ARGB pixel-array hue extractor (unit-testable on JVM without Android Bitmap).
 * Buckets are centered at 0°, 10°, …, 350° so red around 355°..5° lands in bucket 0.
 *
 * Saf ARGB piksel dizisi renk tonu çıkarıcı (Android Bitmap olmadan JVM'de test edilebilir).
 * Kovalar 0°, 10°, …, 350° merkezli olduğu için 355°..5° arası kırmızı 0. kovada birleşir.
 */
fun extractDominantHue(pixels: IntArray): Float? {
    if (pixels.isEmpty()) return null
    val histogram = IntArray(HUE_BUCKETS)
    var bestBucket = -1
    var bestCount = 0

    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < MIN_ALPHA) continue

        val r = ((pixel shr 16) and 0xFF) / 255f
        val g = ((pixel shr 8) and 0xFF) / 255f
        val b = (pixel and 0xFF) / 255f

        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        if (delta == 0f) continue

        val lightness = (maxC + minC) * 0.5f
        val denom = 1f - abs(2f * lightness - 1f)
        val saturation = if (denom <= 0f) 0f else delta / denom
        if (saturation < MIN_SATURATION) continue

        var hue = when (maxC) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        if (hue < 0f) hue += 360f

        val bucket = (((hue + BUCKET_DEGREES * 0.5f) % 360f) / BUCKET_DEGREES)
            .toInt()
            .coerceIn(0, HUE_BUCKETS - 1)
        val count = ++histogram[bucket]
        if (count > bestCount) {
            bestCount = count
            bestBucket = bucket
        }
    }

    return if (bestBucket < 0) null else bestBucket * BUCKET_DEGREES
}

/**
 * Derives background and glyph HSL colors for [IconStyle.TONAL] from the extracted [hue].
 * Neutral (`hue == null`) uses low saturation (0.06) so greyscale apps keep a clean neutral tile.
 *
 * Çıkarılan [hue] değerinden [IconStyle.TONAL] için zemin ve glif HSL renklerini türetir.
 * Nötrde (`hue == null`) doygunluk 0.06 olur; gri simgeler temiz nötr zemin alır.
 */
fun tonalIconColors(hue: Float?, dark: Boolean): TonalIconColors {
    val resolvedHue = ((hue ?: 0f) % 360f + 360f) % 360f
    val neutral = hue == null
    return if (dark) {
        TonalIconColors(
            background = Color.hsl(
                hue = resolvedHue,
                saturation = if (neutral) 0.06f else 0.40f,
                lightness = 0.24f,
            ),
            glyph = Color.hsl(
                hue = resolvedHue,
                saturation = if (neutral) 0.06f else 0.70f,
                lightness = 0.84f,
            ),
        )
    } else {
        TonalIconColors(
            background = Color.hsl(
                hue = resolvedHue,
                saturation = if (neutral) 0.06f else 0.55f,
                lightness = 0.88f,
            ),
            glyph = Color.hsl(
                hue = resolvedHue,
                saturation = if (neutral) 0.06f else 0.60f,
                lightness = 0.30f,
            ),
        )
    }
}
