// Always-available web search fallback provider (+ Play Store row when installed on the device).
// Her zaman hazır web araması yedek sağlayıcısı (cihazda kuruluysa Play Store satırıyla birlikte).
package com.shurai.ruby.feature.search.provider

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WebSearchProvider(
    private val context: Context,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = Int.MAX_VALUE
    override val sectionTitleRes: Int = R.string.search_section_web

    private val playStoreMutex = Mutex()
    private var playStoreAvailable: Boolean? = null

    override fun search(query: String): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        val items = ArrayList<SearchResult>(2)
        items += SearchResult.Web(query = trimmed)
        if (hasPlayStore()) {
            items += SearchResult.PlayStore(query = trimmed)
        }
        emit(items)
    }.flowOn(Dispatchers.IO)

    private suspend fun hasPlayStore(): Boolean = playStoreMutex.withLock {
        playStoreAvailable?.let { return@withLock it }
        val resolved = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=test"))
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= 33) {
                pm.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            info != null
        }.getOrDefault(false)
        playStoreAvailable = resolved
        resolved
    }

    companion object {
        const val ID = "web"
    }
}
