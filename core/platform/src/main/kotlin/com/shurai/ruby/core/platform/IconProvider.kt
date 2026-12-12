// Loads app icons (full + monochrome layer) off the main thread, with a memory-bounded LRU cache.
// Uygulama simgelerini (tam + tek renk katman) ana iş parçacığı dışında yükler; bellek sınırlı LRU önbellek.
package com.shurai.ruby.core.platform

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Rendered icon bitmaps. monochrome is null below API 33 or when the app has none;
 * when monochrome is null, themeMask holds a 66%-scaled foreground (or full-icon fallback)
 * that Compose duotone-tints with a ColorMatrix.
 *
 * Çizilmiş simge bitmap'leri. API 33 altı ya da uygulamada yoksa monochrome null olur;
 * monochrome null iken themeMask, Compose'un ColorMatrix ile çift ton boyayacağı %66 ölçekli
 * ön planı (ya da tam simge yedeğini) tutar.
 */
class IconBitmaps(
    val full: Bitmap,
    val monochrome: Bitmap?,
    val themeMask: Bitmap? = null,
) {
    val byteCount: Int
        get() = full.allocationByteCount +
            (monochrome?.allocationByteCount ?: 0) +
            (themeMask?.allocationByteCount ?: 0)
}

@OptIn(ExperimentalCoroutinesApi::class)
class IconProvider(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val densityDpi = context.resources.displayMetrics.densityDpi
    private val iconSizePx = (ICON_SIZE_DP * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    /** ~1/16 of the heap, counted in KB. / Belleğin ~1/16'sı, KB cinsinden. */
    private val cache = object : LruCache<AppKey, IconBitmaps>(cacheSizeKb()) {
        override fun sizeOf(key: AppKey, value: IconBitmaps): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    // Few parallel renders: enough to fill a page quickly without starving other IO work.
    // Az sayıda paralel çizim: sayfayı hızlı doldurur, diğer IO işlerini aç bırakmaz.
    private val loadDispatcher = Dispatchers.IO.limitedParallelism(4)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _changes = MutableSharedFlow<String>(extraBufferCapacity = 64)

    /** Package names whose cached icons were dropped. / Önbellekteki simgesi silinen paket adları. */
    val changes: SharedFlow<String> = _changes.asSharedFlow()

    init {
        // Registered on IO: Koin may create this object on the main thread.
        // IO'da kaydedilir: Koin bu nesneyi ana iş parçacığında oluşturabilir.
        scope.launch {
            launcherApps.registerCallback(
                object : LauncherApps.Callback() {
                    override fun onPackageRemoved(packageName: String, user: UserHandle) = evict(packageName)
                    override fun onPackageAdded(packageName: String, user: UserHandle) = evict(packageName)
                    override fun onPackageChanged(packageName: String, user: UserHandle) = evict(packageName)
                    override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                        packageNames.forEach { evict(it) }
                    }

                    override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                        packageNames.forEach { evict(it) }
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }
    }

    fun peek(key: AppKey): IconBitmaps? = cache.get(key)

    suspend fun load(key: AppKey): IconBitmaps? {
        cache.get(key)?.let { return it }
        return withContext(loadDispatcher) {
            cache.get(key) ?: runCatching { render(key) }.getOrNull()?.also { cache.put(key, it) }
        }
    }

    private fun evict(packageName: String) {
        cache.snapshot().keys
            .filter { it.packageName == packageName }
            .forEach { cache.remove(it) }
        _changes.tryEmit(packageName)
    }

    private fun render(key: AppKey): IconBitmaps? {
        val user = userManager.getUserForSerialNumber(key.userSerial) ?: return null
        val info = launcherApps.getActivityList(key.packageName, user)
            .firstOrNull { it.componentName.className == key.className }
            ?: return null
        val drawable = info.getIcon(densityDpi) ?: return null

        var full = drawFullBleed(drawable)
        if (user != Process.myUserHandle()) {
            // Work profile: add the system briefcase badge. / İş profili: sistem çanta rozetini ekle.
            val badged = context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, full), user)
            full = drawPlain(badged)
        }
        val mono = if (Build.VERSION.SDK_INT >= 33 && drawable is AdaptiveIconDrawable) {
            drawable.monochrome?.let { layer -> bitmapOf { canvas -> drawLayer(layer, canvas) } }
        } else {
            null
        }
        val themeMask = if (mono == null) {
            drawThemeMask(drawable, full).let { source -> extractGlyph(source).also { source.recycle() } }
        } else {
            null
        }
        return IconBitmaps(full, mono, themeMask)
    }

    /**
     * Produces the centered 66%-scaled bitmap used for duotone theming when an app ships no monochrome layer.
     * Adaptive icons use only the foreground layer so the app's background color does not swallow the tint;
     * if the foreground is nearly empty (average alpha < 8%), we fall back to the full icon.
     *
     * Tek renk katmanı olmayan uygulamalar için çift ton boyamada kullanılacak %66 ölçekli ortalanmış bitmap.
     * Uyarlanabilir simgede yalnız ön plan alınır; ön plan neredeyse boşsa (ortalama alfa < %8) tam simgeye düşülür.
     */
    private fun drawThemeMask(drawable: Drawable, full: Bitmap): Bitmap {
        if (drawable is AdaptiveIconDrawable) {
            val foreground = drawable.foreground
            if (foreground != null) {
                val candidate = bitmapOf { canvas ->
                    canvas.save()
                    val half = iconSizePx / 2f
                    canvas.scale(THEME_MASK_SCALE, THEME_MASK_SCALE, half, half)
                    drawLayer(foreground, canvas)
                    canvas.restore()
                }
                if (averageAlphaInCenter(candidate) >= MIN_FOREGROUND_ALPHA) {
                    return candidate
                }
                candidate.recycle()
            }
            // Adaptive foreground missing or nearly empty: fall back to full icon clipped to a circle.
            // Uyarlanabilir ön plan yok ya da neredeyse boş: daireye kırpılmış tam simgeye düş.
            return drawScaledFull(full, clipCircle = true)
        }
        return drawScaledFull(full, clipCircle = false)
    }

    /**
     * Turns any colourful icon into a one-colour glyph (white with alpha) so it can be tinted exactly
     * like a real monochrome layer. Plain luminance duotone made busy icons muddy; instead we find the
     * icon's dominant colour and keep what stands out from it:
     * - Full plate (the art covers most of the circle, e.g. a white rounded square): the plate becomes
     *   the background and everything that differs from it becomes the glyph.
     * - Shape on transparency: the shape itself is the glyph, and parts in a clearly different colour
     *   are cut out so inner details (a lens, a sun) stay readable.
     *
     * Her renkli simgeyi tek renk bir glife (beyaz + alfa) çevirir; böylece gerçek tek renk katman gibi
     * boyanır. Düz parlaklık çift tonu kalabalık simgeleri çamurlaştırıyordu; bunun yerine simgenin baskın
     * rengini bulup ondan ayrışanı tutarız:
     * - Tam plaka (çizim dairenin çoğunu kaplıyor, ör. beyaz yuvarlak kare): plaka zemin olur, ondan farklı
     *   olan her şey glif olur.
     * - Saydam üstünde şekil: şeklin kendisi gliftir; belirgin farklı renkteki kısımlar oyulur, böylece iç
     *   ayrıntılar (mercek, güneş) okunur kalır.
     */
    private fun extractGlyph(source: Bitmap): Bitmap {
        val size = source.width
        val pixels = IntArray(size * source.height)
        source.getPixels(pixels, 0, size, 0, 0, size, source.height)

        // Dominant colour from a 4-bit-per-channel histogram of mostly opaque pixels.
        // Baskın renk: çoğunlukla opak piksellerin kanal başına 4 bitlik histogramından.
        val histogram = IntArray(4096)
        var opaque = 0
        for (p in pixels) {
            if ((p ushr 24) and 0xFF < 160) continue
            opaque++
            histogram[(((p shr 20) and 0xF) shl 8) or (((p shr 12) and 0xF) shl 4) or ((p shr 4) and 0xF)]++
        }
        if (opaque == 0) return source.copy(Bitmap.Config.ARGB_8888, false)
        var best = 0
        for (i in histogram.indices) if (histogram[i] > histogram[best]) best = i
        val dr = ((best shr 8) and 0xF) * 17 + 8
        val dg = ((best shr 4) and 0xF) * 17 + 8
        val db = (best and 0xF) * 17 + 8

        // The art area is a THEME_MASK_SCALE circle; >80% coverage means the icon has its own plate.
        // Çizim alanı THEME_MASK_SCALE çaplı bir daire; %80'den fazla kaplama simgenin kendi plakası var demek.
        val artRadius = size * THEME_MASK_SCALE / 2f
        val artArea = (Math.PI * artRadius * artRadius).toFloat()
        val hasPlate = opaque > artArea * PLATE_COVERAGE

        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            // Perceptual-ish distance from the dominant colour, 0..1.
            // Baskın renkten algıya yakın uzaklık, 0..1.
            val distance = kotlin.math.sqrt(
                (0.30f * (r - dr) * (r - dr) + 0.59f * (g - dg) * (g - dg) + 0.11f * (b - db) * (b - db)),
            ) / 255f
            val differs = smoothstep(GLYPH_EDGE_LOW, GLYPH_EDGE_HIGH, distance)
            val glyph = if (hasPlate) differs else 1f - differs * DETAIL_CUT
            val alpha = (a * glyph).roundToInt().coerceIn(0, 255)
            out[i] = (alpha shl 24) or 0xFFFFFF
        }
        return Bitmap.createBitmap(out, size, source.height, Bitmap.Config.ARGB_8888)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun drawScaledFull(full: Bitmap, clipCircle: Boolean): Bitmap = bitmapOf { canvas ->
        val scaled = (iconSizePx * THEME_MASK_SCALE).roundToInt().coerceAtLeast(1)
        val pad = (iconSizePx - scaled) / 2f
        val dst = RectF(pad, pad, pad + scaled, pad + scaled)
        if (clipCircle) {
            val circle = Path().apply { addOval(dst, Path.Direction.CW) }
            canvas.clipPath(circle)
        }
        canvas.drawBitmap(full, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }

    private fun averageAlphaInCenter(bitmap: Bitmap): Float {
        val scaled = (iconSizePx * THEME_MASK_SCALE).roundToInt().coerceIn(1, iconSizePx)
        val pad = ((iconSizePx - scaled) / 2).coerceAtLeast(0)
        val pixels = IntArray(scaled * scaled)
        bitmap.getPixels(pixels, 0, scaled, pad, pad, scaled, scaled)
        var alphaSum = 0L
        for (pixel in pixels) {
            alphaSum += (pixel ushr 24) and 0xFF
        }
        return alphaSum.toFloat() / (pixels.size.toFloat() * 255f)
    }

    /**
     * Adaptive icons: draw background + foreground without the system mask, so the circle clip in
     * Compose is the only shape. Layers are 1.5× the visible area (108 vs 72 dp), hence the size/4 inset.
     *
     * Uyarlanabilir simgeler: arka plan + ön plan sistem maskesi olmadan çizilir; tek şekil Compose'daki
     * daire kırpması olur. Katmanlar görünen alanın 1,5 katı (108'e 72 dp), bu yüzden size/4 taşma.
     */
    private fun drawFullBleed(drawable: Drawable): Bitmap =
        if (drawable is AdaptiveIconDrawable) {
            bitmapOf { canvas ->
                drawable.background?.let { drawLayer(it, canvas) }
                drawable.foreground?.let { drawLayer(it, canvas) }
            }
        } else {
            drawPlain(drawable)
        }

    private fun drawPlain(drawable: Drawable): Bitmap = bitmapOf { canvas ->
        drawable.setBounds(0, 0, iconSizePx, iconSizePx)
        drawable.draw(canvas)
    }

    private fun drawLayer(layer: Drawable, canvas: Canvas) {
        val inset = iconSizePx / 4
        layer.setBounds(-inset, -inset, iconSizePx + inset, iconSizePx + inset)
        layer.draw(canvas)
    }

    private inline fun bitmapOf(block: (Canvas) -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(iconSizePx, iconSizePx, Bitmap.Config.ARGB_8888)
        block(Canvas(bitmap))
        return bitmap
    }

    private companion object {
        const val ICON_SIZE_DP = 56f
        const val THEME_MASK_SCALE = 0.66f
        const val MIN_FOREGROUND_ALPHA = 0.08f

        // Glyph extraction tuning (see extractGlyph). / Glif çıkarma ayarları (bkz. extractGlyph).
        const val PLATE_COVERAGE = 0.8f
        const val GLYPH_EDGE_LOW = 0.10f
        const val GLYPH_EDGE_HIGH = 0.30f
        const val DETAIL_CUT = 0.85f

        fun cacheSizeKb(): Int = (Runtime.getRuntime().maxMemory() / 1024L / 16L).toInt()
    }
}
