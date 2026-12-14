// Static pre-blurred wallpaper backdrop for translucent surfaces (widgets, menus, sheets, pills, folders).
// IMPORTANT: This is NOT real-time backdrop blur like Haze. RUBY renders a single 1/4-resolution blurred
// copy of the active wallpaper once on Dispatchers.Default when wallpaper/theme/effects change, and each
// translucent surface crops its screen rectangle out of that cached bitmap. If another widget sits behind
// a menu, the blurred wallpaper shows through rather than the widget underneath — fast, zero per-frame blur
// cost, and ideal for a launcher home screen.
//
// Yarı saydam yüzeyler (widget, menü, alt sayfa, hap, klasör) için statik ön-bulanık duvar kâğıdı katmanı.
// ÖNEMLİ: Bu, Haze gibi gerçek zamanlı bir bulanıklık değildir. RUBY duvar kâğıdı/tema/efekt değişince
// Dispatchers.Default üzerinde ekranın 1/4 boyutunda tek bir bulanık kopya üretir; her yarı saydam yüzey
// bu önbellekteki bitmap'ten kendi konumuna düşen bölgeyi kırpar. Menü arkasında başka bir widget varsa
// alttaki widget değil bulanık duvar kâğıdı görünür — hızlı, kare başına sıfır bulanıklık maliyeti ve ana
// ekran için en doğru yaklaşımdır.
package com.shurai.ruby.core.designsystem.wallpaper

import android.graphics.Bitmap
import android.os.PowerManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import java.io.File
import kotlin.math.floor
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Integer source rectangle inside the 1/4-resolution backdrop bitmap.
 * 1/4 çözünürlüklü arka plan bitmap'i içindeki tamsayı kaynak dikdörtgen.
 */
data class BackdropCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

/**
 * Pure, JVM-testable coordinate math mapping a surface's bounds in the root container (plus live
 * wallpaper scroll offset and scale) onto the matching rectangle in the pre-blurred backdrop bitmap.
 *
 * Yüzeyin kök kapsayıcıdaki sınırlarını (canlı duvar kâğıdı kaydırma oranı ve ölçeğiyle birlikte)
 * ön-bulanık arka plan bitmap'indeki karşılık gelen dikdörtgene eşleyen saf, JVM'de test edilebilir matematik.
 */
object BackdropCropMath {
    fun computeSourceRect(
        surfaceLeftPx: Float,
        surfaceTopPx: Float,
        surfaceRightPx: Float,
        surfaceBottomPx: Float,
        rootWidthPx: Float,
        rootHeightPx: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        scrollOffsetRatio: Float = 0f,
        scrollScale: Float = 1f,
    ): BackdropCropRect {
        val bw = bitmapWidth.coerceAtLeast(1)
        val bh = bitmapHeight.coerceAtLeast(1)
        if (rootWidthPx <= 0f || rootHeightPx <= 0f) {
            return BackdropCropRect(0, 0, bw, bh)
        }
        val safeScale = scrollScale.coerceAtLeast(1f)

        // Invert the wallpaper's graphicsLayer transform:
        // screenU = 0.5 + (bitmapU - 0.5) * scrollScale + scrollOffsetRatio
        // => bitmapU = 0.5 + (screenU - 0.5 - scrollOffsetRatio) / scrollScale
        // Duvar kâğıdının graphicsLayer dönüşümünü tersine çevir.
        fun mapX(screenX: Float): Float {
            val screenU = screenX / rootWidthPx
            val bmpU = 0.5f + (screenU - 0.5f - scrollOffsetRatio) / safeScale
            return (bmpU * bw).coerceIn(0f, bw.toFloat())
        }

        fun mapY(screenY: Float): Float {
            val screenV = screenY / rootHeightPx
            val bmpV = 0.5f + (screenV - 0.5f) / safeScale
            return (bmpV * bh).coerceIn(0f, bh.toFloat())
        }

        val leftF = mapX(minOf(surfaceLeftPx, surfaceRightPx))
        val rightF = mapX(maxOf(surfaceLeftPx, surfaceRightPx))
        val topF = mapY(minOf(surfaceTopPx, surfaceBottomPx))
        val bottomF = mapY(maxOf(surfaceTopPx, surfaceBottomPx))

        val left = floor(leftF + 1e-3f).toInt().coerceIn(0, bw - 1)
        val top = floor(topF + 1e-3f).toInt().coerceIn(0, bh - 1)
        val right = ceil(rightF).toInt().coerceIn(left + 1, bw)
        val bottom = ceil(bottomF).toInt().coerceIn(top + 1, bh)

        return BackdropCropRect(
            left = left,
            top = top,
            width = (right - left).coerceAtLeast(1),
            height = (bottom - top).coerceAtLeast(1),
        )
    }
}

/**
 * Snapshot of the active static backdrop distributed via [LocalBackdrop].
 * [rootOriginX]/[rootOriginY] default to 0 for full-screen roots and can be set to a preview
 * card's origin in root coordinates so embedded previews crop accurately too.
 *
 * [LocalBackdrop] üzerinden dağıtılan etkin statik arka plan durumu.
 * Tam ekran köklerde [rootOriginX]/[rootOriginY] 0 olur; gömülü önizleme kartlarında kartın kök
 * başlangıç noktası verilerek kırpma tam isabetli yapılır.
 */
@Immutable
data class RubyBackdropState(
    val image: ImageBitmap,
    val bitmapWidth: Int,
    val bitmapHeight: Int,
    val rootWidthPx: Float,
    val rootHeightPx: Float,
    val rootOriginX: Float = 0f,
    val rootOriginY: Float = 0f,
    // Parallax changes every frame while swiping. It is read through this lambda at draw time
    // only, so a swipe never recomposes the tree under LocalBackdrop (a static local: a new value
    // would recompose everything below it, which was the main FPS drop).
    // Paralaks kaydırırken her karede değişir. Yalnızca çizim anında bu lambda ile okunur; böylece
    // kaydırma LocalBackdrop altındaki ağacı yeniden oluşturmaz (statik yerel: yeni değer altındaki
    // her şeyi yeniden oluştururdu, FPS düşüşünün ana sebebi buydu).
    val scroll: () -> WallpaperScrollTransform = NoScroll,
) {
    val scrollOffsetRatio: Float get() = scroll().scrollOffsetRatio
    val scrollScale: Float get() = scroll().scrollScale
}

private val NoScrollTransform = WallpaperScrollTransform(scrollScale = 1f, scrollOffsetRatio = 0f)
private val NoScroll: () -> WallpaperScrollTransform = { NoScrollTransform }

val LocalBackdrop = staticCompositionLocalOf<RubyBackdropState?> { null }

/**
 * Builds and caches a 1/4-resolution pre-blurred static wallpaper backdrop off the main thread.
 * Automatically disables itself (returning null) when blur is disabled, blur == 0, system
 * power-save mode is active, or the wallpaper is [WallpaperKind.SYSTEM].
 * Recycles previous bitmaps when replaced or disposed so memory stays bounded to a single copy.
 *
 * Ana iş parçacığı dışında 1/4 çözünürlüklü ön-bulanık statik duvar kâğıdı kopyasını üretip önbellekler.
 * Bulanıklık kapalıysa, 0 ise, pil tasarrufu açıksa ya da [WallpaperKind.SYSTEM] seçiliyse null döner.
 * Bellek tek kopyada kalsın diye eski bitmap değiştirilince veya ekrandan çıkınca recycle edilir.
 */
@Composable
fun rememberWallpaperBackdrop(
    wallpaperKind: WallpaperKind,
    photoFile: File?,
    photoVersion: Long,
    dark: Boolean,
    colors: RubyColors,
    adjustments: WallpaperAdjustments,
    backgroundBlurEnabled: Boolean,
    backgroundBlur: Int,
    rootWidthPx: Int,
    rootHeightPx: Int,
    scrollProgress: () -> Float = { 0.5f },
    currentPage: Int = 0,
    pageCount: Int = 1,
): RubyBackdropState? {
    val context = LocalContext.current
    val motion = RubyTheme.motion
    val powerSaveMode = remember(context) {
        runCatching {
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

    val safePageCount = pageCount.coerceAtLeast(1)
    val targetPageProgress = if (safePageCount <= 1) {
        0.5f
    } else {
        (currentPage.toFloat() / (safePageCount - 1).toFloat()).coerceIn(0f, 1f)
    }
    val animatedPageProgress = animateFloatAsState(
        targetValue = targetPageProgress,
        animationSpec = motion.tweenSpec(RubyMotion.ORTA),
        label = "backdropPageStep",
    )
    val animationsEnabled = motion.animationsEnabled
    val scrollMode = adjustments.scrollMode
    val latestScrollProgress by rememberUpdatedState(scrollProgress)
    // Built once per mode/page count; every state it reads is read lazily inside (draw time).
    // Mod/sayfa sayısı başına bir kez kurulur; okuduğu durumlar içeride, çizim anında okunur.
    val scroll = remember(scrollMode, safePageCount, animationsEnabled, targetPageProgress) {
        {
            computeWallpaperScrollTransform(
                scrollMode = scrollMode,
                scrollProgress = latestScrollProgress(),
                pageProgress = if (animationsEnabled) animatedPageProgress.value else targetPageProgress,
                pageCount = safePageCount,
            )
        }
    }

    val active = backgroundBlurEnabled &&
        backgroundBlur > 0 &&
        !powerSaveMode &&
        wallpaperKind != WallpaperKind.SYSTEM &&
        rootWidthPx > 0 &&
        rootHeightPx > 0

    var ownedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(
        active,
        wallpaperKind,
        photoFile?.path,
        photoVersion,
        dark,
        colors.zemin,
        colors.vurgu,
        adjustments.offsetX,
        adjustments.offsetY,
        adjustments.zoom,
        adjustments.blur,
        adjustments.dim,
        adjustments.saturation,
        adjustments.autoDimDark,
        backgroundBlur,
        rootWidthPx,
        rootHeightPx,
    ) {
        if (!active) {
            val old = ownedBitmap
            ownedBitmap = null
            imageBitmap = null
            old?.recycle()
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.Default) {
            WallpaperBitmapRenderer.renderBackdropBitmap(
                kind = wallpaperKind,
                photoFile = photoFile,
                screenWidthPx = rootWidthPx,
                screenHeightPx = rootHeightPx,
                dark = dark,
                colors = colors,
                adjustments = adjustments,
                backgroundBlur = backgroundBlur,
            )
        }
        val old = ownedBitmap
        ownedBitmap = rendered
        imageBitmap = rendered?.asImageBitmap()
        if (old != null && old !== rendered) {
            old.recycle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ownedBitmap?.recycle()
            ownedBitmap = null
            imageBitmap = null
        }
    }

    val bmp = ownedBitmap
    val img = imageBitmap
    if (!active || bmp == null || bmp.isRecycled || img == null) return null

    return remember(img, bmp.width, bmp.height, rootWidthPx, rootHeightPx, scroll) {
        RubyBackdropState(
            image = img,
            bitmapWidth = bmp.width,
            bitmapHeight = bmp.height,
            rootWidthPx = rootWidthPx.toFloat(),
            rootHeightPx = rootHeightPx.toFloat(),
            scroll = scroll,
        )
    }
}

/**
 * Synchronous static backdrop builder intended for small embedded previews (e.g. the 150 dp UI Style
 * live preview card) and deterministic Roborazzi screenshot tests.
 *
 * Küçük gömülü önizlemeler (ör. 150 dp Arayüz stili canlı önizleme kartı) ve deterministik Roborazzi
 * ekran görüntüsü testleri için eşzamanlı statik arka plan üreticisi.
 */
fun createStaticBackdropState(
    wallpaperKind: WallpaperKind,
    photoFile: File?,
    rootWidthPx: Int,
    rootHeightPx: Int,
    dark: Boolean,
    colors: RubyColors,
    adjustments: WallpaperAdjustments,
    backgroundBlur: Int,
    scrollOffsetRatio: Float = 0f,
    scrollScale: Float = 1f,
    rootOriginX: Float = 0f,
    rootOriginY: Float = 0f,
): Pair<Bitmap, RubyBackdropState>? {
    if (backgroundBlur <= 0 || wallpaperKind == WallpaperKind.SYSTEM || rootWidthPx <= 0 || rootHeightPx <= 0) {
        return null
    }
    val bmp = WallpaperBitmapRenderer.renderBackdropBitmap(
        kind = wallpaperKind,
        photoFile = photoFile,
        screenWidthPx = rootWidthPx,
        screenHeightPx = rootHeightPx,
        dark = dark,
        colors = colors,
        adjustments = adjustments,
        backgroundBlur = backgroundBlur,
    ) ?: return null
    val state = RubyBackdropState(
        image = bmp.asImageBitmap(),
        bitmapWidth = bmp.width,
        bitmapHeight = bmp.height,
        rootWidthPx = rootWidthPx.toFloat(),
        rootHeightPx = rootHeightPx.toFloat(),
        rootOriginX = rootOriginX,
        rootOriginY = rootOriginY,
        scroll = { WallpaperScrollTransform(scrollScale = scrollScale, scrollOffsetRatio = scrollOffsetRatio) },
    )
    return bmp to state
}

/**
 * Draws the cropped pre-blurred wallpaper slice behind the composable, clipped to [shape].
 * No-op when blur is disabled or [LocalBackdrop] is null (e.g. power-save mode or SYSTEM wallpaper).
 *
 * Ön-bulanık duvar kâğıdının bu bileşenin arkasına düşen parçasını [shape]'e kırparak çizer.
 * Bulanıklık kapalıysa ya da [LocalBackdrop] null ise hiçbir işlem yapmaz.
 */
@Composable
fun Modifier.rubyBackdrop(
    shape: Shape,
    enabled: Boolean = true,
): Modifier {
    val backdrop = LocalBackdrop.current
    val surfaces = RubyTheme.surfaces
    if (!enabled || !surfaces.backgroundBlurEnabled || backdrop == null) return this
    if (backdrop.rootWidthPx <= 0f || backdrop.rootHeightPx <= 0f) return this

    var bounds by remember { mutableStateOf(Rect.Zero) }
    return this
        .onGloballyPositioned { coords ->
            bounds = coords.boundsInRoot()
        }
        .drawWithContent {
            if (size.width > 0f && size.height > 0f && bounds.width > 0f && bounds.height > 0f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val draw: DrawScope.() -> Unit = {
                    drawBackdrop(backdrop, surfaceLeftInRoot = bounds.left, surfaceTopInRoot = bounds.top)
                }
                when (outline) {
                    is Outline.Rectangle -> clipRect(block = draw)
                    is Outline.Rounded -> clipPath(Path().apply { addRoundRect(outline.roundRect) }, block = draw)
                    is Outline.Generic -> clipPath(outline.path, block = draw)
                }
            }
            drawContent()
        }
}

/**
 * Draws the whole blurred backdrop at its exact on-screen place (sub-pixel translate + scale), so the
 * caller only has to clip it to its shape. Older code cropped an integer rectangle out of the 1/4-size
 * bitmap and stretched it; while a surface moved (folder opening, page swipe) that crop snapped in
 * ~4 px steps and the blur visibly jittered.
 *
 * Bulanık arka planın tamamını ekrandaki tam yerine (piksel altı kaydırma + ölçek) çizer; çağıran
 * yalnızca kendi şekline göre keser. Eski kod 1/4 boyutlu bitmap'ten tamsayı bir dikdörtgen kırpıp
 * esnetiyordu; yüzey hareket ederken (klasör açılışı, sayfa kaydırma) kırpım ~4 px adımlarla sıçrıyor
 * ve bulanıklık titriyordu.
 *
 * @param surfaceLeftInRoot / surfaceTopInRoot the drawing scope's origin in root coordinates.
 *   Çizim alanının başlangıcının kök koordinatlarındaki yeri.
 */
fun DrawScope.drawBackdrop(
    backdrop: RubyBackdropState,
    surfaceLeftInRoot: Float,
    surfaceTopInRoot: Float,
    alpha: Float = 1f,
) {
    if (backdrop.rootWidthPx <= 0f || backdrop.rootHeightPx <= 0f) return
    val scale = backdrop.scrollScale.coerceAtLeast(1f)
    // Same transform the wallpaper layer uses: screenU = 0.5 + (bitmapU - 0.5) * scale + offset.
    // Duvar kâğıdı katmanıyla aynı dönüşüm.
    val imageLeft = backdrop.rootWidthPx * (0.5f - 0.5f * scale + backdrop.scrollOffsetRatio)
    val imageTop = backdrop.rootHeightPx * (0.5f - 0.5f * scale)
    val dx = imageLeft - (surfaceLeftInRoot - backdrop.rootOriginX)
    val dy = imageTop - (surfaceTopInRoot - backdrop.rootOriginY)
    val sx = backdrop.rootWidthPx * scale / backdrop.bitmapWidth.coerceAtLeast(1)
    val sy = backdrop.rootHeightPx * scale / backdrop.bitmapHeight.coerceAtLeast(1)
    withTransform({
        translate(dx, dy)
        scale(sx, sy, pivot = Offset.Zero)
    }) {
        drawImage(image = backdrop.image, alpha = alpha)
    }
}
