// Web search + live autocomplete suggestions provider (+ Play Store row when installed).
// Uses HttpURLConnection (UpdateChecker pattern) with 1.5 s timeout, silent error fallback,
// and zero network requests when suggestions are disabled in Settings.
//
// Web araması + canlı öneri sağlayıcısı (cihazda kuruluysa Play Store satırıyla).
// HttpURLConnection (UpdateChecker kalıbı), 1,5 sn zaman aşımı, sessiz hata yedeği kullanır;
// öneriler Ayarlar'dan kapalıysa hiç ağ isteği yapmaz.
package com.shurai.ruby.feature.search.provider

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

class WebSearchProvider(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_web

    private val playStoreMutex = Mutex()
    private var playStoreAvailable: Boolean? = null

    override fun search(query: String): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }

        val settings = settingsRepository.settings.first()
        val playStore = hasPlayStore()

        // Emit the direct web search row immediately so typing never waits on the network.
        // Doğrudan web araması satırını hemen yay; yazma hiç ağı beklemez.
        val baseItems = ArrayList<SearchResult>(2)
        baseItems += SearchResult.Web(query = trimmed)
        if (playStore) baseItems += SearchResult.PlayStore(query = trimmed)
        emit(baseItems)

        // When suggestions are turned off in Settings, never perform any network request.
        // Öneriler Ayarlar'da kapalıysa hiçbir ağ isteği yapılmaz.
        if (!settings.searchWebSuggestions) return@flow

        val engine = settings.webSearchEngine
        val suggestUrl = engine.suggestUrl(trimmed) ?: return@flow
        val suggestions = fetchSuggestions(engine, suggestUrl, trimmed)
        if (suggestions.isEmpty()) return@flow

        val enriched = ArrayList<SearchResult>(1 + suggestions.size + if (playStore) 1 else 0)
        enriched += SearchResult.Web(query = trimmed)
        suggestions.forEachIndexed { index, text ->
            enriched += SearchResult.WebSuggestion(
                suggestion = text,
                score = MAX_SUGGESTIONS - index,
            )
        }
        if (playStore) enriched += SearchResult.PlayStore(query = trimmed)
        emit(enriched)
    }.flowOn(Dispatchers.IO)

    private fun fetchSuggestions(
        engine: WebSearchEngine,
        urlString: String,
        originalQuery: String,
    ): List<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URI.create(urlString).toURL()
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = SUGGEST_TIMEOUT_MS
                readTimeout = SUGGEST_TIMEOUT_MS
                // No personal or device-identifying data in headers. / Başlıklarda kişisel veri yok.
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                WebSuggestionParser.parse(
                    engine = engine,
                    body = body,
                    originalQuery = originalQuery,
                    limit = MAX_SUGGESTIONS,
                )
            } else {
                emptyList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }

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
        const val ID = SearchProviderIds.WEB
        const val ORDER = 20
        private const val SUGGEST_TIMEOUT_MS = 1_500
        private const val MAX_SUGGESTIONS = WebSuggestionParser.DEFAULT_LIMIT
        private const val USER_AGENT = "RUBY-launcher"
    }
}
