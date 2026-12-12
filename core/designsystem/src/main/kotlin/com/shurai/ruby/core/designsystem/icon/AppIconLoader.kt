// App icon loading contract for Compose. The real loader (platform IconProvider) is provided by `app`.
// Why an interface here: designsystem must not depend on core:platform, yet every feature draws icons.
// Compose için uygulama simgesi yükleme sözleşmesi. Gerçek yükleyiciyi (platform IconProvider) `app` verir.
// Neden burada arayüz: designsystem core:platform'a bağlanmamalı, ama her özellik simge çizer.
package com.shurai.ruby.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Full icon plus optional monochrome layer (API 33+) or centered theme mask for duotone fallback.
 * Tam simge ve isteğe bağlı tek renk katman (API 33+) ya da çift ton yedek tema maskesi.
 */
@Immutable
class AppIconImage(
    val full: ImageBitmap,
    val monochrome: ImageBitmap?,
    val themeMask: ImageBitmap? = null,
)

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

/**
 * Icon for [key]: cached value immediately if present, otherwise loaded in the background;
 * reloaded when that package changes. The bitmap is kept in state, so it is not converted again on recomposition.
 *
 * [key] için simge: önbellekte varsa hemen, yoksa arka planda yüklenir; paket değişince yeniden yüklenir.
 * Bitmap durumda tutulur, yeniden çizimde tekrar dönüştürülmez.
 */
@Composable
fun rememberAppIconImage(key: AppKey): AppIconImage? {
    val loader = LocalAppIconLoader.current
    val image by produceState(initialValue = loader.peek(key), key, loader) {
        value = loader.peek(key) ?: loader.load(key)
        loader.changes.collect { packageName ->
            if (packageName == key.packageName) value = loader.load(key)
        }
    }
    return image
}
