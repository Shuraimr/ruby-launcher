// Shared visual effect modifiers for RUBY crystal and user photo wallpapers:
// pan/zoom, scroll parallax/page stepping, API 31+ RenderEffect blur, saturation and dark dimming.
//
// RUBY kristal ve kullanıcı fotoğrafı duvar kâğıtları için ortak görsel efekt yardımcıları:
// kaydırma/yakınlaştırma, paralaks/sayfa adımı, API 31+ RenderEffect bulanıklık, doygunluk ve karartma.
package com.shurai.ruby.core.designsystem.wallpaper

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import android.graphics.Bitmap
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperScrollMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_BLUR_DP = 40f
private const val PARALLAX_SPEED_RATIO = 0.15f
private const val MAX_PARALLAX_SHIFT_RATIO = 0.45f
private const val PAGE_STEP_RATIO = 0.25f
private const val MAX_PAGE_SHIFT_RATIO = 0.50f

/**
 * Pure scroll scale and horizontal offset ratio shared between live wallpaper rendering and
 * the static pre-blurred backdrop so surfaces track parallax/page motion identically.
 *
 * Canlı duvar kâğıdı çizimi ile statik ön-bulanık arka planın paylaştığı saf kaydırma ölçeği
 * ve yatay kayma oranı; yüzeyler paralaks/sayfa hareketini birebir izler.
 */
data class WallpaperScrollTransform(
    val scrollScale: Float,
    val scrollOffsetRatio: Float,
)

/**
 * Computes [WallpaperScrollTransform] for the given scroll mode, page count and normalized progress.
 * Verilen kaydırma kipi, sayfa sayısı ve normalleştirilmiş ilerleme için [WallpaperScrollTransform] hesaplar.
 */
fun computeWallpaperScrollTransform(
    scrollMode: WallpaperScrollMode,
    scrollProgress: Float,
    pageProgress: Float,
    pageCount: Int,
): WallpaperScrollTransform {
    val safePageCount = pageCount.coerceAtLeast(1)
    return when (scrollMode) {
        WallpaperScrollMode.FIXED -> WallpaperScrollTransform(
            scrollScale = 1f,
            scrollOffsetRatio = 0f,
        )

        WallpaperScrollMode.PARALLAX -> {
            val transitions = (safePageCount - 1).coerceAtLeast(0)
            val totalShiftRatio = (PARALLAX_SPEED_RATIO * transitions).coerceAtMost(MAX_PARALLAX_SHIFT_RATIO)
            WallpaperScrollTransform(
                scrollScale = 1f + totalShiftRatio,
                scrollOffsetRatio = (0.5f - scrollProgress.coerceIn(0f, 1f)) * totalShiftRatio,
            )
        }

        WallpaperScrollMode.PAGE -> {
            val transitions = (safePageCount - 1).coerceAtLeast(0)
            val totalShiftRatio = (PAGE_STEP_RATIO * transitions).coerceAtMost(MAX_PAGE_SHIFT_RATIO)
            WallpaperScrollTransform(
                scrollScale = 1f + totalShiftRatio,
                scrollOffsetRatio = (0.5f - pageProgress.coerceIn(0f, 1f)) * totalShiftRatio,
            )
        }
    }
}

/**
 * Applies zoom, normalized pan offset, horizontal scroll mode (Fixed / Parallax / Page) and
 * API 31+ GPU RenderEffect blur (up to 40 dp) in the draw phase only.
 *
 * Yakınlaştırma, normalleştirilmiş konum kaydırma, yatay kaydırma kipi (Sabit / Paralaks / Sayfa)
 * ve API 31+ GPU RenderEffect bulanıklığını (en çok 40 dp) yalnızca çizim aşamasında uygular.
 */
@Composable
internal fun Modifier.wallpaperTransformAndBlur(
    adjustments: WallpaperAdjustments,
    scrollProgress: () -> Float,
    currentPage: Int,
    pageCount: Int,
    applyBlur: Boolean = true,
): Modifier {
    val density = LocalDensity.current
    val motion = RubyTheme.motion
    val maxBlurPx = with(density) { MAX_BLUR_DP.dp.toPx() }
    val safePageCount = pageCount.coerceAtLeast(1)

    val targetPageProgress = if (safePageCount <= 1) {
        0.5f
    } else {
        (currentPage.toFloat() / (safePageCount - 1).toFloat()).coerceIn(0f, 1f)
    }
    // Kept as State and read only inside graphicsLayer {} below: swiping and the page-step
    // animation then only re-run the layer block, never recomposition.
    // State olarak tutulur ve yalnızca aşağıdaki graphicsLayer {} içinde okunur: kaydırma ve sayfa
    // adımı animasyonu yalnızca katman bloğunu yeniden çalıştırır, yeniden oluşturma olmaz.
    val animatedPageProgress = animateFloatAsState(
        targetValue = targetPageProgress,
        animationSpec = motion.tweenSpec(RubyMotion.ORTA),
        label = "wallpaperPageStep",
    )
    val animationsEnabled = motion.animationsEnabled
    val scrollMode = adjustments.scrollMode
    val latestScrollProgress by rememberUpdatedState(scrollProgress)

    val zoom = adjustments.zoom.coerceIn(Settings.MIN_WALLPAPER_ZOOM, Settings.MAX_WALLPAPER_ZOOM)
    val offsetX = adjustments.offsetX.coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
    val offsetY = adjustments.offsetY.coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
    val blurPercent = adjustments.blur.coerceIn(Settings.MIN_WALLPAPER_BLUR, Settings.MAX_WALLPAPER_BLUR)

    // Reserve slight extra scale when panned at 1x zoom so dragging never reveals empty edges.
    // 1x yakınlaştırmada kaydırırken boş kenar görünmemesi için küçük bir ek ölçek ayır.
    val panReserve = max(abs(offsetX), abs(offsetY)) * 0.25f
    val blurActive = applyBlur && blurPercent > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // The blur RenderEffect is built once per radius, not on every frame of a swipe.
    // Bulanıklık RenderEffect'i her kaydırma karesinde değil, yarıçap başına bir kez kurulur.
    val renderEffect = remember(blurActive, blurPercent, maxBlurPx) {
        val radiusPx = (blurPercent / 100f) * maxBlurPx
        if (blurActive && radiusPx >= 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AndroidRenderEffect
                .createBlurEffect(radiusPx, radiusPx, AndroidShader.TileMode.CLAMP)
                .asComposeRenderEffect()
        } else {
            null
        }
    }

    val needsLayer = zoom != 1f ||
        offsetX != 0f ||
        offsetY != 0f ||
        scrollMode != WallpaperScrollMode.FIXED ||
        renderEffect != null

    if (!needsLayer) return this

    return this.graphicsLayer {
        val scrollTransform = computeWallpaperScrollTransform(
            scrollMode = scrollMode,
            scrollProgress = latestScrollProgress(),
            pageProgress = if (animationsEnabled) animatedPageProgress.value else targetPageProgress,
            pageCount = safePageCount,
        )
        val effectiveScale = maxOf(zoom, scrollTransform.scrollScale, 1f + panReserve)
        scaleX = effectiveScale
        scaleY = effectiveScale
        val maxTx = (effectiveScale - 1f) * size.width * 0.5f
        val maxTy = (effectiveScale - 1f) * size.height * 0.5f
        val tx = offsetX * maxTx + scrollTransform.scrollOffsetRatio * size.width
        val ty = offsetY * maxTy
        translationX = tx.coerceIn(-maxTx, maxTx)
        translationY = ty.coerceIn(-maxTy, maxTy)
        this.renderEffect = renderEffect
    }
}

/**
 * Overlay scrim applying the effective dim percentage (0..80%).
 * Etkin karartma yüzdesini (0..%80) uygulayan siyah örtü katmanı.
 */
@Composable
fun WallpaperDimScrim(
    dimPercent: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = dimPercent.coerceIn(Settings.MIN_WALLPAPER_DIM, Settings.MAX_WALLPAPER_DIM)
    if (clamped > 0) {
        Box(modifier = modifier.background(Color.Black.copy(alpha = clamped / 100f)))
    }
}

/**
 * Applies Android ColorMatrix.setToSaturation weights (Rec.709 luminance) to a single Compose Color.
 * Tek bir Compose rengine Android ColorMatrix.setToSaturation katsayılarını uygular.
 */
internal fun Color.withSaturationPercent(saturationPercent: Int): Color {
    val s = saturationPercent.coerceIn(Settings.MIN_WALLPAPER_SATURATION, Settings.MAX_WALLPAPER_SATURATION) / 100f
    if (s == 1f) return this
    val inv = 1f - s
    val rw = 0.213f * inv
    val gw = 0.715f * inv
    val bw = 0.072f * inv
    val r = (red * (rw + s) + green * gw + blue * bw).coerceIn(0f, 1f)
    val g = (red * rw + green * (gw + s) + blue * bw).coerceIn(0f, 1f)
    val b = (red * rw + green * gw + blue * (bw + s)).coerceIn(0f, 1f)
    return Color(red = r, green = g, blue = b, alpha = alpha)
}

/**
 * Pre-API 31 blur fallback: downscales and upscales the bitmap with bilinear filtering.
 * API 31 altı bulanıklık yedeği: bitmap'i küçültüp çift doğrusal süzgeçle yeniden büyütür.
 */
internal fun downscaleBlurBitmap(source: Bitmap, blurPercent: Int): Bitmap {
    val clamped = blurPercent.coerceIn(Settings.MIN_WALLPAPER_BLUR, Settings.MAX_WALLPAPER_BLUR)
    if (clamped <= 0 || source.width <= 2 || source.height <= 2) return source
    val factor = (1f - (clamped / 100f) * 0.90f).coerceIn(0.06f, 1f)
    val smallW = (source.width * factor).roundToInt().coerceAtLeast(2)
    val smallH = (source.height * factor).roundToInt().coerceAtLeast(2)
    val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
    return try {
        Bitmap.createScaledBitmap(small, source.width, source.height, true)
    } finally {
        if (small !== source) small.recycle()
    }
}

/**
 * Two-pass bilinear downscale blur for 1/4-resolution static backdrop copies: smooths bilinear
 * grid artifacts on small bitmaps while keeping generation under a couple of milliseconds.
 *
 * 1/4 çözünürlüklü statik arka plan kopyaları için iki geçişli küçültme bulanıklığı: küçük
 * bitmap'lerde çift doğrusal izleri yumuşatır ve üretimi birkaç milisaniye içinde tutar.
 */
internal fun downscaleBlurBackdropBitmap(source: Bitmap, blurPercent: Int): Bitmap {
    val clamped = blurPercent.coerceIn(Settings.MIN_BACKGROUND_BLUR, Settings.MAX_BACKGROUND_BLUR)
    if (clamped <= 0 || source.width <= 2 || source.height <= 2) return source
    // First pass drives the main radius; second lighter pass softens pixel blocks into frosted glass.
    // İlk geçiş ana yarıçapı belirler; ikinci hafif geçiş piksel bloklarını buzlu cam gibi yumuşatır.
    val primaryStrength = (clamped * 0.88f + 12f).roundToInt().coerceIn(1, 100)
    val pass1 = downscaleBlurBitmap(source, primaryStrength)
    val secondaryStrength = (clamped * 0.55f).roundToInt().coerceIn(0, 100)
    if (secondaryStrength <= 0) return pass1
    val pass2 = downscaleBlurBitmap(pass1, secondaryStrength)
    if (pass1 !== source && pass1 !== pass2) pass1.recycle()
    return pass2
}
