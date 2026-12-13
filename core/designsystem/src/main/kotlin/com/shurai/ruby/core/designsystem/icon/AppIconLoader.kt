// App icon loading contract for Compose. The real loader (platform IconProvider) is provided by `app`.
// Why an interface here: designsystem must not depend on core:platform, yet every feature draws icons.
// Compose için uygulama simgesi yükleme sözleşmesi. Gerçek yükleyiciyi (platform IconProvider) `app` verir.
// Neden burada arayüz: designsystem core:platform'a bağlanmamalı, ama her özellik simge çizer.
package com.shurai.ruby.core.designsystem.icon

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext

/**
 * Full icon plus optional monochrome layer (API 33+), centered theme mask for duotone fallback,
 * and cached dominant hue (degrees, null = neutral) for IconStyle.TONAL.
 *
 * Tam simge ve isteğe bağlı tek renk katman (API 33+), çift ton yedek tema maskesi ve
 * IconStyle.TONAL için önbellekli baskın renk tonu (derece, null = nötr).
 */
@Immutable
class AppIconImage(
    val full: ImageBitmap,
    val monochrome: ImageBitmap?,
    val themeMask: ImageBitmap? = null,
    val dominantHue: Float? = null,
    val dominantHueComputed: Boolean = false,
) {
    fun withDominantHue(hue: Float?): AppIconImage = AppIconImage(
        full = full,
        monochrome = monochrome,
        themeMask = themeMask,
        dominantHue = hue,
        dominantHueComputed = true,
    )
}

interface AppIconLoader {
    /** Package names whose icons changed (app updated). / Simgesi değişen paket adları (uygulama güncellendi). */
    val changes: Flow<String>

    /** Memory cache only, never blocks. / Yalnızca bellek önbelleği, asla bekletmez. */
    fun peek(key: AppKey): AppIconImage?

    /** Loads off the main thread. / Ana iş parçacığı dışında yükler. */
    suspend fun load(key: AppKey): AppIconImage?
}

private object EmptyIconLoader : AppIconLoader {
    override val changes: Flow<String> = emptyFlow()
    override fun peek(key: AppKey): AppIconImage? = null
    override suspend fun load(key: AppKey): AppIconImage? = null
}

val LocalAppIconLoader = staticCompositionLocalOf<AppIconLoader> { EmptyIconLoader }

// Per-icon cached dominant hue when a loader does not precompute it (Float.NaN = neutral).
// Yükleyici önceden hesaplamadıysa simge başına baskın ton önbelleği (Float.NaN = nötr).
private val dominantHueCache = LruCache<AppKey, Float>(512)

private fun peekCachedHueImage(key: AppKey, image: AppIconImage?): AppIconImage? {
    if (image == null || image.dominantHueComputed) return image
    val cached = dominantHueCache.get(key) ?: return image
    return image.withDominantHue(if (cached.isNaN()) null else cached)
}

private suspend fun resolveDominantHue(key: AppKey, image: AppIconImage?): AppIconImage? {
    if (image == null || image.dominantHueComputed) return image
    val cached = dominantHueCache.get(key)
    if (cached != null) {
        return image.withDominantHue(if (cached.isNaN()) null else cached)
    }
    // Never block the main thread with pixel sampling; compute on Default dispatcher and cache.
    // Piksel örneklemesiyle ana iş parçacığını bloklama; Default üzerinde hesaplayıp önbelleğe al.
    val hue = withContext(Dispatchers.Default) {
        runCatching { extractDominantHue(image.full) }.getOrNull()
    }
    dominantHueCache.put(key, hue ?: Float.NaN)
    return image.withDominantHue(hue)
}

/**
 * Icon for [key]: cached value immediately if present, otherwise loaded in the background;
 * reloaded when that package changes. Dominant hue is also resolved off the main thread and cached.
 *
 * [key] için simge: önbellekte varsa hemen, yoksa arka planda yüklenir; paket değişince yeniden yüklenir.
 * Baskın renk tonu da ana iş parçacığı dışında hesaplanıp önbelleklenir.
 */
@Composable
fun rememberAppIconImage(key: AppKey): AppIconImage? {
    val loader = LocalAppIconLoader.current
    val initial = peekCachedHueImage(key, loader.peek(key))
    val image by produceState(initialValue = initial, key, loader) {
        val loaded = loader.peek(key) ?: loader.load(key)
        value = resolveDominantHue(key, loaded)
        loader.changes.collect { packageName ->
            if (packageName == key.packageName) {
                dominantHueCache.remove(key)
                value = resolveDominantHue(key, loader.load(key))
            }
        }
    }
    return image
}
