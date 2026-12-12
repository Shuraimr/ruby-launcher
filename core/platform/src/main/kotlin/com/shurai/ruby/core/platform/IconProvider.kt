// Loads app icons (full + monochrome layer) off the main thread, with a memory-bounded LRU cache.
// Uygulama simgelerini (tam + tek renk katman) ana iş parçacığı dışında yükler; bellek sınırlı LRU önbellek.
package com.shurai.ruby.core.platform

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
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

/** Rendered icon bitmaps. monochrome is null below API 33 or when the app has none. / API 33 altı ya da uygulamada yoksa monochrome null. */
class IconBitmaps(val full: Bitmap, val monochrome: Bitmap?) {
    val byteCount: Int get() = full.allocationByteCount + (monochrome?.allocationByteCount ?: 0)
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
        return IconBitmaps(full, mono)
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

        fun cacheSizeKb(): Int = (Runtime.getRuntime().maxMemory() / 1024L / 16L).toInt()
    }
}
