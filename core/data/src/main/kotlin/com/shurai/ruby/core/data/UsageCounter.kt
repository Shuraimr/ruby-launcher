// Local on-device app launch counter shared by Drawer ("Frequently used") and Search (empty-query frequent apps).
// Keeps the existing "ruby_drawer_usage" SharedPreferences file so upgrade preserves user history.
//
// Çekmece ("Sık kullandıkların") ve Arama (boş sorgu sık açılan 4 uygulama) tarafından paylaşılan
// yerel uygulama açılış sayacı. Mevcut "ruby_drawer_usage" dosyasını korur ki geçmiş kaybolmasın.
package com.shurai.ruby.core.data

import android.content.Context
import android.content.SharedPreferences
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Immutable snapshot of recent launch timestamps (epoch ms) keyed by "packageName/className".
 * "paketAdı/sınıfAdı" anahtarıyla son açılış zaman damgalarının (epoch ms) değişmez anlık görüntüsü.
 */
data class UsageSnapshot(
    val launchesByKey: Map<String, List<Long>> = emptyMap(),
) {
    fun count(key: AppKey): Int = launchesByKey[usageStorageKey(key)]?.size ?: 0

    fun hasBeenLaunched(key: AppKey): Boolean = count(key) > 0

    fun lastLaunchedAt(key: AppKey): Long = launchesByKey[usageStorageKey(key)]?.lastOrNull() ?: 0L

    /**
     * Returns up to [limit] most frequently launched apps from [candidates] (at least 1 launch).
     * [candidates] içinden en çok açılan en fazla [limit] uygulamayı döner (en az 1 açılış).
     */
    fun topFrequent(candidates: List<AppEntry>, limit: Int = 4): List<AppEntry> {
        if (launchesByKey.isEmpty() || candidates.isEmpty()) return emptyList()
        return candidates
            .asSequence()
            .filter { count(it.key) > 0 }
            .sortedWith(
                compareByDescending<AppEntry> { count(it.key) }
                    .thenByDescending { lastLaunchedAt(it.key) }
                    .thenBy { it.label },
            )
            .take(limit)
            .toList()
    }

    /**
     * Returns up to [limit] most recently launched apps from [candidates], ordered newest-first
     * by [lastLaunchedAt]. Excludes never-launched apps, hidden apps, RUBY's own package, and
     * apps sitting in the dock so the home "Recent" card never duplicates dock shortcuts.
     *
     * [candidates] içinden [lastLaunchedAt] değerine göre en yeniden eskiye en fazla [limit]
     * uygulamayı döner. Hiç açılmamışlar, gizli uygulamalar, RUBY'nin kendisi ve dock'taki
     * uygulamalar dışarıda bırakılır ki "Son kullanılanlar" kartı dock'u tekrarlamasın.
     */
    fun topRecent(
        candidates: List<AppEntry>,
        hiddenAppIds: Set<String> = emptySet(),
        dockKeys: Set<AppKey> = emptySet(),
        ownPackageName: String? = null,
        limit: Int = 4,
    ): List<AppEntry> {
        if (launchesByKey.isEmpty() || candidates.isEmpty() || limit <= 0) return emptyList()
        return candidates
            .asSequence()
            .filter { entry ->
                lastLaunchedAt(entry.key) > 0L &&
                    entry.key.id !in hiddenAppIds &&
                    entry.key !in dockKeys &&
                    (ownPackageName == null || entry.key.packageName != ownPackageName)
            }
            .sortedWith(
                compareByDescending<AppEntry> { lastLaunchedAt(it.key) }
                    .thenBy { it.label }
                    .thenBy { it.key.id },
            )
            .take(limit)
            .toList()
    }

    companion object {
        fun usageStorageKey(key: AppKey): String = "${key.packageName}/${key.className}"
    }
}

class UsageCounter(private val context: Context) {
    private val mutex = Mutex()
    private val _snapshot = MutableStateFlow(UsageSnapshot())
    val snapshot: StateFlow<UsageSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var loaded = false

    // Resolved on Dispatchers.IO so SharedPreferences never touches disk on the main thread.
    // SharedPreferences ana iş parçacığında diske dokunmasın diye Dispatchers.IO üzerinde açılır.
    private var prefs: SharedPreferences? = null

    /** Loads and prunes stored timestamps off the main thread. / Saklı zaman damgalarını ana iş parçacığı dışında yükler ve temizler. */
    suspend fun load(nowMillis: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (loaded) return@withLock
            val sp = getPrefs()
            val cutoff = nowMillis - WINDOW_MS
            val parsed = LinkedHashMap<String, List<Long>>()
            var needsRewrite = false

            for ((rawKey, rawValue) in sp.all) {
                val str = rawValue as? String ?: continue
                val times = parseTimestamps(str)
                val pruned = times.filter { it >= cutoff }.sorted().takeLast(MAX_RECORDS_PER_APP)
                if (pruned.size != times.size) needsRewrite = true
                if (pruned.isNotEmpty()) {
                    parsed[rawKey] = pruned
                } else {
                    needsRewrite = true
                }
            }

            val trimmed = enforceMaxApps(parsed)
            if (trimmed.size != parsed.size) needsRewrite = true
            if (needsRewrite) {
                writeAll(sp, trimmed)
            }
            _snapshot.value = UsageSnapshot(trimmed)
            loaded = true
        }
    }

    /** Records a single app launch and persists the pruned history on IO. / Tek uygulama açılışını kaydeder ve temizlenmiş geçmişi IO'da yazar. */
    suspend fun recordLaunch(
        key: AppKey,
        nowMillis: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val sp = getPrefs()
            val cutoff = nowMillis - WINDOW_MS
            val storageKey = UsageSnapshot.usageStorageKey(key)

            val current = if (loaded) {
                LinkedHashMap(_snapshot.value.launchesByKey)
            } else {
                val initial = LinkedHashMap<String, List<Long>>()
                for ((rawKey, rawValue) in sp.all) {
                    val str = rawValue as? String ?: continue
                    val pruned = parseTimestamps(str).filter { it >= cutoff }.sorted().takeLast(MAX_RECORDS_PER_APP)
                    if (pruned.isNotEmpty()) initial[rawKey] = pruned
                }
                loaded = true
                initial
            }

            val updatedList = (current[storageKey].orEmpty().filter { it >= cutoff } + nowMillis)
                .sorted()
                .takeLast(MAX_RECORDS_PER_APP)
            current[storageKey] = updatedList

            val trimmed = enforceMaxApps(current)
            writeAll(sp, trimmed)
            _snapshot.value = UsageSnapshot(trimmed)
        }
    }

    private fun getPrefs(): SharedPreferences =
        prefs ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).also { prefs = it }

    private fun parseTimestamps(raw: String): List<Long> =
        raw.split(',').mapNotNull { token -> token.trim().toLongOrNull() }

    private fun enforceMaxApps(map: Map<String, List<Long>>): Map<String, List<Long>> {
        if (map.size <= MAX_TRACKED_APPS) return map
        return map.entries
            .sortedByDescending { it.value.lastOrNull() ?: 0L }
            .take(MAX_TRACKED_APPS)
            .associate { it.key to it.value }
    }

    private fun writeAll(sp: SharedPreferences, data: Map<String, List<Long>>) {
        val editor = sp.edit()
        editor.clear()
        for ((k, v) in data) {
            editor.putString(k, v.joinToString(","))
        }
        editor.apply()
    }

    private companion object {
        const val PREFS_NAME = "ruby_drawer_usage"
        const val WINDOW_MS = 14L * 24L * 60L * 60L * 1000L
        const val MAX_RECORDS_PER_APP = 50
        const val MAX_TRACKED_APPS = 50
    }
}
