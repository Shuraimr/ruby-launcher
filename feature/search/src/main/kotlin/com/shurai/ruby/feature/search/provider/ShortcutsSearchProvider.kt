// App shortcuts search provider: queries LauncherApps across profiles (30 s cache) and loads shortcut icons on IO.
// Uygulama kısayolları arama sağlayıcısı: tüm profillerde LauncherApps'i sorgular (30 sn önbellek) ve simgeleri IO'da yükler.
package com.shurai.ruby.feature.search.provider

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.ShortcutQuery
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.os.UserManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class ShortcutsSearchProvider(
    private val context: Context,
    private val allApps: StateFlow<List<AppEntry>>,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_shortcuts

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val densityDpi = context.resources.displayMetrics.densityDpi
    private val iconSizePx = (ICON_SIZE_DP * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    private val cacheMutex = Mutex()
    private var cachedAtMs: Long = 0L
    private var cachedShortcuts: List<CachedShortcut>? = null
    private var shortcutInfoMap: Map<String, ShortcutInfo> = emptyMap()

    private val iconCache = LruCache<String, ImageBitmap>(ICON_CACHE_MAX)

    override fun search(query: String): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        val entries = loadCachedShortcuts()
        if (entries.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        val appLabels = allApps.value.associate { (it.key.packageName to it.key.userSerial) to it.label }
        val matched = entries.mapNotNull { entry ->
            val shortScore = AppSearchProvider.score(entry.shortLabel, trimmed)
            val longScore = if (entry.longLabel.isNotEmpty() && entry.longLabel != entry.shortLabel) {
                AppSearchProvider.score(entry.longLabel, trimmed)
            } else {
                0
            }
            val best = maxOf(shortScore, longScore)
            if (best > 0) {
                ScoredShortcut(entry = entry, score = best)
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<ScoredShortcut> { it.score }
                .thenBy { it.entry.rank }
                .thenBy { it.entry.displayLabel.length }
                .thenBy { it.entry.displayLabel.lowercase() },
        ).take(MAX_RESULTS).map { scored ->
            SearchResult.Shortcut(
                shortcutId = scored.entry.shortcutId,
                packageName = scored.entry.packageName,
                userSerial = scored.entry.userSerial,
                label = scored.entry.displayLabel,
                appLabel = appLabels[scored.entry.packageName to scored.entry.userSerial].orEmpty(),
                score = scored.score,
            )
        }
        emit(matched)
    }.flowOn(Dispatchers.IO)

    /** Memory cache only, never blocks the main thread. / Yalnızca bellek önbelleği, ana iş parçacığını bekletmez. */
    fun peekIcon(cacheKey: String): ImageBitmap? = iconCache.get(cacheKey)

    /** Loads the shortcut drawable via LauncherApps on IO and caches its ImageBitmap. */
    suspend fun loadIcon(cacheKey: String): ImageBitmap? {
        iconCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(cacheKey) ?: runCatching {
                val info = shortcutInfoMap[cacheKey] ?: return@runCatching null
                val drawable = launcherApps?.getShortcutIconDrawable(info, densityDpi) ?: return@runCatching null
                renderDrawable(drawable)
            }.getOrNull()?.also { iconCache.put(cacheKey, it) }
        }
    }

    private suspend fun loadCachedShortcuts(): List<CachedShortcut> {
        val manager = launcherApps ?: return emptyList()
        val users = userManager ?: return emptyList()

        return cacheMutex.withLock {
            val now = SystemClock.elapsedRealtime()
            val existing = cachedShortcuts
            if (existing != null && now - cachedAtMs < CACHE_TTL_MS) {
                return@withLock existing
            }
            if (!runCatching { manager.hasShortcutHostPermission() }.getOrDefault(false)) {
                return@withLock emptyList()
            }

            val selfPackage = context.packageName
            val seen = HashSet<String>()
            val result = ArrayList<CachedShortcut>()
            val infoByKey = HashMap<String, ShortcutInfo>()

            val queryFlags = ShortcutQuery.FLAG_MATCH_DYNAMIC or
                ShortcutQuery.FLAG_MATCH_MANIFEST or
                ShortcutQuery.FLAG_MATCH_PINNED

            for (user in users.userProfiles) {
                val serial = users.getSerialNumberForUser(user)
                val shortcuts = runCatching {
                    manager.getShortcuts(ShortcutQuery().setQueryFlags(queryFlags), user)
                }.getOrNull().orEmpty()

                for (info in shortcuts) {
                    if (!info.isEnabled) continue
                    val pkg = info.`package`
                    if (pkg == selfPackage) continue

                    val cacheKey = "$pkg/${info.id}#$serial"
                    if (!seen.add(cacheKey)) continue

                    val shortLabel = info.shortLabel?.toString()?.trim().orEmpty()
                    val longLabel = info.longLabel?.toString()?.trim().orEmpty()
                    val displayLabel = shortLabel.ifEmpty { longLabel }
                    if (displayLabel.isEmpty()) continue

                    result += CachedShortcut(
                        shortcutId = info.id,
                        packageName = pkg,
                        userSerial = serial,
                        shortLabel = shortLabel,
                        longLabel = longLabel,
                        displayLabel = displayLabel,
                        rank = info.rank,
                    )
                    infoByKey[cacheKey] = info
                }
            }

            cachedShortcuts = result
            shortcutInfoMap = infoByKey
            cachedAtMs = now
            result
        }
    }

    private fun renderDrawable(drawable: Drawable): ImageBitmap {
        val bitmap = Bitmap.createBitmap(iconSizePx, iconSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, iconSizePx, iconSizePx)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    private data class CachedShortcut(
        val shortcutId: String,
        val packageName: String,
        val userSerial: Long,
        val shortLabel: String,
        val longLabel: String,
        val displayLabel: String,
        val rank: Int,
    )

    private data class ScoredShortcut(
        val entry: CachedShortcut,
        val score: Int,
    )

    companion object {
        const val ID = "shortcuts"
        const val ORDER = 10
        private const val MAX_RESULTS = 4
        private const val CACHE_TTL_MS = 30_000L
        private const val ICON_SIZE_DP = 40f
        private const val ICON_CACHE_MAX = 48
    }
}
