// Pure-Kotlin wallpaper color extractor and palette matcher (OKLab + fixed-seed k-means, no extra libraries).
// Why custom: avoids adding androidx.palette, works identically on plain JVM pixel arrays in unit tests,
// and measures perceptual distance directly in OKLab against every RUBY scheme and external palette.
//
// Saf Kotlin duvar kâğıdı renk çıkarıcı ve palet eşleyici (OKLab + sabit tohumlu k-means, ek kütüphane yok).
// Neden özel: androidx.palette eklemeden çalışır, birim testlerde düz JVM piksel dizileriyle test edilir
// ve her RUBY şeması ile harici palete karşı algısal uzaklığı doğrudan OKLab'da ölçer.
package com.shurai.ruby.core.designsystem.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.ThemePalette
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Perceptual OKLab color coordinates (Björn Ottosson, 2020).
 * Algısal OKLab renk koordinatları (Björn Ottosson, 2020).
 */
data class OkLab(
    val l: Double,
    val a: Double,
    val b: Double,
) {
    /** Perceptual chroma (vibrancy) in OKLCh: sqrt(a² + b²). / OKLCh algısal canlılığı: sqrt(a² + b²). */
    val chroma: Double get() = sqrt(a * a + b * b)

    fun distanceTo(other: OkLab): Double {
        val dl = l - other.l
        val da = a - other.a
        val db = b - other.b
        return sqrt(dl * dl + da * da + db * db)
    }
}

/**
 * A single palette/scheme candidate evaluated during wallpaper matching.
 * Duvar kâğıdı eşlemesinde değerlendirilen tek bir palet/şema adayı.
 */
data class PaletteCandidate(
    val palette: ThemePalette,
    val colorScheme: ColorSchemeId?,
    val catppuccinFlavor: CatppuccinFlavor?,
    val isDark: Boolean,
    val colors: RubyColors,
)

/**
 * Result of matching a wallpaper's pixels against all palettes and static RUBY color schemes.
 * Note: [matchedDark] is informational only; callers must NOT change [com.shurai.ruby.core.model.ThemeMode].
 *
 * Duvar kâğıdı piksellerinin tüm paletler ve sabit RUBY renk şemalarıyla eşleşme sonucu.
 * Not: [matchedDark] yalnızca bilgi amaçlıdır; çağıranlar [com.shurai.ruby.core.model.ThemeMode]'u değiştirmemelidir.
 */
data class WallpaperMatchResult(
    val palette: ThemePalette,
    val colorScheme: ColorSchemeId?,
    val catppuccinFlavor: CatppuccinFlavor?,
    val matchedDark: Boolean,
    val score: Double,
    val averageColorArgb: Int,
    /** Up to 4 dominant cluster colors sorted by weight descending. / Ağırlığa göre sıralı en çok 4 baskın renk. */
    val dominantColorsArgb: List<Int>,
)

object WallpaperColorMatcher {
    const val SAMPLE_SIZE = 48
    private const val CLUSTER_COUNT = 4
    private const val KMEANS_ITERATIONS = 8
    private const val FIXED_SEED = 0x52554259L // "RUBY"
    private const val BASE_DISTANCE_WEIGHT = 0.4
    private const val ACCENT_DISTANCE_WEIGHT = 0.6

    /**
     * All candidate themes evaluated by [matchPixels]: dark and light variants of every external
     * palette (including all 3 Catppuccin dark flavours + Latte) and every static RUBY ColorSchemeId
     * (excluding DINAMIK).
     *
     * [matchPixels] tarafından değerlendirilen tüm aday temalar: her harici paletin koyu ve açık
     * sürümleri (3 Catppuccin koyu tadı + Latte dahil) ile sabit tüm RUBY ColorSchemeId şemaları
     * (DINAMIK hariç).
     */
    val candidates: List<PaletteCandidate> by lazy {
        buildList {
            for (scheme in ColorSchemeId.entries) {
                if (scheme == ColorSchemeId.DINAMIK) continue
                val pair = RubyColorSchemes[scheme] ?: continue
                add(PaletteCandidate(ThemePalette.RUBY, scheme, null, isDark = true, colors = pair.first))
                add(PaletteCandidate(ThemePalette.RUBY, scheme, null, isDark = false, colors = pair.second))
            }
            add(PaletteCandidate(ThemePalette.EVERFOREST, null, null, isDark = true, colors = EverforestDark))
            add(PaletteCandidate(ThemePalette.EVERFOREST, null, null, isDark = false, colors = EverforestLight))
            for (flavor in CatppuccinFlavor.entries) {
                add(
                    PaletteCandidate(
                        palette = ThemePalette.CATPPUCCIN,
                        colorScheme = null,
                        catppuccinFlavor = flavor,
                        isDark = true,
                        colors = paletteRubyColors(ThemePalette.CATPPUCCIN, dark = true, catppuccinFlavor = flavor),
                    ),
                )
            }
            add(
                PaletteCandidate(
                    palette = ThemePalette.CATPPUCCIN,
                    colorScheme = null,
                    catppuccinFlavor = CatppuccinFlavor.MOCHA,
                    isDark = false,
                    colors = CatppuccinLatte,
                ),
            )
            add(PaletteCandidate(ThemePalette.GRUVBOX, null, null, isDark = true, colors = GruvboxDark))
            add(PaletteCandidate(ThemePalette.GRUVBOX, null, null, isDark = false, colors = GruvboxLight))
            add(PaletteCandidate(ThemePalette.NORD, null, null, isDark = true, colors = NordDark))
            add(PaletteCandidate(ThemePalette.NORD, null, null, isDark = false, colors = NordLight))
            add(PaletteCandidate(ThemePalette.ROSE_PINE, null, null, isDark = true, colors = RosePineDark))
            add(PaletteCandidate(ThemePalette.ROSE_PINE, null, null, isDark = false, colors = RosePineLight))
            add(PaletteCandidate(ThemePalette.TOKYO_NIGHT, null, null, isDark = true, colors = TokyoNightDark))
            add(PaletteCandidate(ThemePalette.TOKYO_NIGHT, null, null, isDark = false, colors = TokyoNightLight))
        }
    }

    /**
     * Scales [bitmap] down to 48×48 and matches it against all palette candidates.
     * [bitmap]'i 48×48'e küçültür ve tüm palet adaylarıyla eşleştirir.
     */
    fun matchBitmap(bitmap: Bitmap): WallpaperMatchResult {
        val scaled = if (bitmap.width == SAMPLE_SIZE && bitmap.height == SAMPLE_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE, SAMPLE_SIZE, true)
        }
        return try {
            val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
            scaled.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
            matchPixels(pixels)
        } finally {
            if (scaled !== bitmap) {
                scaled.recycle()
            }
        }
    }

    /**
     * Builds a deterministic 48×48 sample array from up to 3 system WallpaperColors swatches so
     * SYSTEM wallpaper matching requires no storage permissions.
     *
     * Sistem duvar kâğıdı eşlemesinde depolama izni gerekmemesi için en çok 3 sistem renginden
     * 48×48 örnek piksel dizisi üretir.
     */
    fun pixelsFromSwatches(swatches: List<Int>): IntArray {
        val valid = swatches.filter { it != 0 }
        if (valid.isEmpty()) return IntArray(SAMPLE_SIZE * SAMPLE_SIZE) { TelaDark.zemin.toArgb() }
        val total = SAMPLE_SIZE * SAMPLE_SIZE
        val pixels = IntArray(total)
        when (valid.size) {
            1 -> pixels.fill(valid[0])
            2 -> {
                val split = (total * 0.65).roundToInt()
                for (i in 0 until total) pixels[i] = if (i < split) valid[0] else valid[1]
            }

            else -> {
                val s1 = (total * 0.56).roundToInt()
                val s2 = (total * 0.80).roundToInt()
                for (i in 0 until total) {
                    pixels[i] = when {
                        i < s1 -> valid[0]
                        i < s2 -> valid[1]
                        else -> valid[2]
                    }
                }
            }
        }
        return pixels
    }

    /**
     * Builds a 48×48 sample representing the default RUBY crystal wallpaper (neutral base + accent).
     * Varsayılan RUBY kristal duvar kâğıdını temsil eden 48×48 örnek piksel dizisi üretir.
     */
    fun pixelsForRubyCrystal(dark: Boolean): IntArray {
        val ref = if (dark) TelaDark else TelaLight
        val base = ref.zemin.toArgb()
        val mid = ref.ton.toArgb()
        val accent = ref.vurgu.toArgb()
        return pixelsFromSwatches(listOf(base, mid, accent))
    }

    /**
     * Pure-Kotlin entry point: converts ARGB [pixels] to OKLab, runs fixed-seed k-means (k=4,
     * 8 iterations) and picks the candidate minimizing `0.4 * dist(avg, base) + 0.6 * dist(vibrant, accent)`.
     *
     * Saf Kotlin giriş noktası: ARGB [pixels] dizisini OKLab'a çevirir, sabit tohumlu k-means
     * (k=4, 8 yineleme) çalıştırır ve `0,4 * uzaklık(ort, zemin) + 0,6 * uzaklık(canlı, vurgu)`
     * skorunu en küçük yapan adayı seçer.
     */
    fun matchPixels(pixels: IntArray): WallpaperMatchResult {
        if (pixels.isEmpty()) {
            val fallback = TelaDark
            return WallpaperMatchResult(
                palette = ThemePalette.RUBY,
                colorScheme = ColorSchemeId.TELA,
                catppuccinFlavor = null,
                matchedDark = true,
                score = 0.0,
                averageColorArgb = fallback.zemin.toArgb(),
                dominantColorsArgb = listOf(
                    fallback.zemin.toArgb(),
                    fallback.yuzey2.toArgb(),
                    fallback.ton.toArgb(),
                    fallback.vurgu.toArgb(),
                ),
            )
        }

        // Convert every pixel to OKLab and accumulate the global average in one pass.
        // Her pikseli OKLab'a çevirip tek geçişte genel ortalama rengi hesapla.
        val n = pixels.size
        val labL = DoubleArray(n)
        val labA = DoubleArray(n)
        val labB = DoubleArray(n)
        var sumL = 0.0
        var sumA = 0.0
        var sumB = 0.0
        for (i in 0 until n) {
            val lab = argbToOkLab(pixels[i])
            labL[i] = lab.l
            labA[i] = lab.a
            labB[i] = lab.b
            sumL += lab.l
            sumA += lab.a
            sumB += lab.b
        }
        val avgLab = OkLab(sumL / n, sumA / n, sumB / n)

        // K-means (k=4, 8 iterations, fixed seed) with deterministic k-means++ seeding so distinct
        // vibrant accents are captured even when they cover a minority of the wallpaper.
        // Sabit tohumlu k-means++ başlangıçlı k-means (k=4, 8 yineleme); böylece duvar kâğıdında
        // daha az yer kaplayan canlı vurgular bile güvenilir biçimde yakalanır.
        val rng = Random(FIXED_SEED)
        val centL = DoubleArray(CLUSTER_COUNT)
        val centA = DoubleArray(CLUSTER_COUNT)
        val centB = DoubleArray(CLUSTER_COUNT)

        val firstIdx = rng.nextInt(n)
        centL[0] = labL[firstIdx]
        centA[0] = labA[firstIdx]
        centB[0] = labB[firstIdx]

        val minDistSq = DoubleArray(n) { Double.POSITIVE_INFINITY }
        for (c in 1 until CLUSTER_COUNT) {
            val prevL = centL[c - 1]
            val prevA = centA[c - 1]
            val prevB = centB[c - 1]
            var totalWeight = 0.0
            for (i in 0 until n) {
                val dl = labL[i] - prevL
                val da = labA[i] - prevA
                val db = labB[i] - prevB
                val dSq = dl * dl + da * da + db * db
                if (dSq < minDistSq[i]) minDistSq[i] = dSq
                totalWeight += minDistSq[i]
            }
            val chosenIdx = if (totalWeight <= 1e-12) {
                rng.nextInt(n)
            } else {
                val target = rng.nextDouble() * totalWeight
                var acc = 0.0
                var idx = n - 1
                for (i in 0 until n) {
                    acc += minDistSq[i]
                    if (acc >= target) {
                        idx = i
                        break
                    }
                }
                idx
            }
            centL[c] = labL[chosenIdx]
            centA[c] = labA[chosenIdx]
            centB[c] = labB[chosenIdx]
        }

        val counts = IntArray(CLUSTER_COUNT)
        val accL = DoubleArray(CLUSTER_COUNT)
        val accA = DoubleArray(CLUSTER_COUNT)
        val accB = DoubleArray(CLUSTER_COUNT)

        repeat(KMEANS_ITERATIONS) {
            counts.fill(0)
            accL.fill(0.0)
            accA.fill(0.0)
            accB.fill(0.0)
            for (i in 0 until n) {
                val pl = labL[i]
                val pa = labA[i]
                val pb = labB[i]
                var bestC = 0
                var bestD = Double.POSITIVE_INFINITY
                for (c in 0 until CLUSTER_COUNT) {
                    val dl = pl - centL[c]
                    val da = pa - centA[c]
                    val db = pb - centB[c]
                    val d = dl * dl + da * da + db * db
                    if (d < bestD) {
                        bestD = d
                        bestC = c
                    }
                }
                counts[bestC]++
                accL[bestC] += pl
                accA[bestC] += pa
                accB[bestC] += pb
            }
            for (c in 0 until CLUSTER_COUNT) {
                if (counts[c] > 0) {
                    centL[c] = accL[c] / counts[c]
                    centA[c] = accA[c] / counts[c]
                    centB[c] = accB[c] / counts[c]
                }
            }
        }

        val clusters = (0 until CLUSTER_COUNT)
            .map { c -> Pair(OkLab(centL[c], centA[c], centB[c]), counts[c]) }
            .sortedByDescending { it.second }

        val nonEmpty = clusters.filter { it.second > 0 }.ifEmpty { listOf(avgLab to n) }
        val mostVibrantLab = nonEmpty.maxBy { it.first.chroma }.first
        val dominantArgb = clusters.map { (lab, _) -> okLabToArgb(lab) }

        var bestCandidate = candidates.first()
        var bestScore = Double.POSITIVE_INFINITY
        for (candidate in candidates) {
            val baseLab = colorToOkLab(candidate.colors.zemin)
            val accentLab = colorToOkLab(candidate.colors.vurgu)
            val score = avgLab.distanceTo(baseLab) * BASE_DISTANCE_WEIGHT +
                mostVibrantLab.distanceTo(accentLab) * ACCENT_DISTANCE_WEIGHT
            if (score < bestScore) {
                bestScore = score
                bestCandidate = candidate
            }
        }

        return WallpaperMatchResult(
            palette = bestCandidate.palette,
            colorScheme = bestCandidate.colorScheme,
            catppuccinFlavor = bestCandidate.catppuccinFlavor,
            matchedDark = bestCandidate.isDark,
            score = bestScore,
            averageColorArgb = okLabToArgb(avgLab),
            dominantColorsArgb = dominantArgb,
        )
    }

    fun colorToOkLab(color: Color): OkLab = argbToOkLab(color.toArgb())

    fun argbToOkLab(argb: Int): OkLab {
        val r = srgbToLinear(((argb ushr 16) and 0xFF) / 255.0)
        val g = srgbToLinear(((argb ushr 8) and 0xFF) / 255.0)
        val b = srgbToLinear((argb and 0xFF) / 255.0)

        val l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
        val m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
        val s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b

        val lCbrt = cbrt(l)
        val mCbrt = cbrt(m)
        val sCbrt = cbrt(s)

        return OkLab(
            l = 0.2104542553 * lCbrt + 0.7936177850 * mCbrt - 0.0040720468 * sCbrt,
            a = 1.9779984951 * lCbrt - 2.4285922050 * mCbrt + 0.4505937099 * sCbrt,
            b = 0.0259040371 * lCbrt + 0.7827717662 * mCbrt - 0.8086757660 * sCbrt,
        )
    }

    fun okLabToArgb(lab: OkLab): Int {
        val lCbrt = lab.l + 0.3963377774 * lab.a + 0.2158037573 * lab.b
        val mCbrt = lab.l - 0.1055613458 * lab.a - 0.0638541728 * lab.b
        val sCbrt = lab.l - 0.0894841775 * lab.a - 1.2914855480 * lab.b

        val l = lCbrt * lCbrt * lCbrt
        val m = mCbrt * mCbrt * mCbrt
        val s = sCbrt * sCbrt * sCbrt

        val r = linearToSrgb(+4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s)
        val g = linearToSrgb(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s)
        val b = linearToSrgb(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)

        val ri = (r.coerceIn(0.0, 1.0) * 255.0).roundToInt()
        val gi = (g.coerceIn(0.0, 1.0) * 255.0).roundToInt()
        val bi = (b.coerceIn(0.0, 1.0) * 255.0).roundToInt()
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }

    private fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun linearToSrgb(c: Double): Double {
        val clamped = c.coerceAtLeast(0.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
    }
}
