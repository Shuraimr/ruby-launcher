// Bridges core:platform IconProvider to core:designsystem AppIconLoader, caching ImageBitmap wrappers.
// Why cache here: avoids re-wrapping Bitmaps with asImageBitmap() on every peek/recomposition.
// core:platform IconProvider'ı core:designsystem AppIconLoader'a bağlar; ImageBitmap sarmalayıcılarını önbellekler.
// Neden burada önbellek: her peek/yeniden çizimde Bitmap'in asImageBitmap() ile tekrar sarılmasını önler.
package com.shurai.ruby

import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.designsystem.icon.AppIconImage
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.platform.IconBitmaps
import com.shurai.ruby.core.platform.IconProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class PlatformAppIconLoader(
    private val provider: IconProvider,
) : AppIconLoader {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val imageCache = LruCache<AppKey, AppIconImage>(MAX_CACHED_WRAPPERS)

    override val changes: Flow<String> = provider.changes

    init {
        scope.launch {
            provider.changes.collect { packageName ->
                imageCache.snapshot().keys
                    .filter { it.packageName == packageName }
                    .forEach { imageCache.remove(it) }
            }
        }
    }

    override fun peek(key: AppKey): AppIconImage? {
        imageCache.get(key)?.let { return it }
        val bitmaps = provider.peek(key) ?: return null
        return bitmaps.toImage().also { imageCache.put(key, it) }
    }

    override suspend fun load(key: AppKey): AppIconImage? {
        imageCache.get(key)?.let { return it }
        val bitmaps = provider.load(key) ?: return null
        return bitmaps.toImage().also { imageCache.put(key, it) }
    }

    private fun IconBitmaps.toImage(): AppIconImage =
        AppIconImage(
            full = full.asImageBitmap(),
            monochrome = monochrome?.asImageBitmap(),
            themeMask = themeMask?.asImageBitmap(),
        )

    private companion object {
        const val MAX_CACHED_WRAPPERS = 256
    }
}
