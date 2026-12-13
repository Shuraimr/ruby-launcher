// Independent per-provider search aggregator: apps run with 0 ms debounce, other sources with 80 ms,
// and a slow provider never delays faster sections from appearing.
//
// Bağımsız sağlayıcı birleştirici: uygulamalar 0 ms gecikmeyle anında, diğer kaynaklar 80 ms ile çalışır;
// geciken bir sağlayıcı diğer bölümlerin görünmesini asla bekletmez.
package com.shurai.ruby.feature.search.vm

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.feature.search.provider.FileCategory
import com.shurai.ruby.feature.search.provider.FileSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/** Scope filter chips rendered above the search input bar. / Arama alanının üstündeki kapsam çipleri. */
enum class SearchScope {
    ALL,
    APPS,
    FILES,
    WEB,
    CONTACTS,
    SETTINGS,
}

@Immutable
data class SearchSection(
    val providerId: String,
    val order: Int,
    @get:StringRes val titleRes: Int,
    val results: List<SearchResult>,
)

data class SearchQuerySpec(
    val query: String,
    val scope: SearchScope = SearchScope.ALL,
    val fileCategory: FileCategory? = null,
    val disabledProviders: Set<String> = emptySet(),
    val providerOrder: List<String> = SearchProviderIds.DEFAULT_ORDER,
    val revision: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SearchAggregator(
    private val providers: List<SearchProvider>,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
) {
    fun aggregate(specs: Flow<SearchQuerySpec>): Flow<List<SearchSection>> =
        specs.flatMapLatest { spec -> searchOnce(spec) }

    internal fun searchOnce(spec: SearchQuerySpec): Flow<List<SearchSection>> {
        val trimmed = spec.query.trim()
        val allowEmptyFiles = spec.scope == SearchScope.FILES
        if (trimmed.isEmpty() && !allowEmptyFiles) {
            return flowOf(emptyList())
        }

        val activeProviders = filterProviders(spec)
        if (activeProviders.isEmpty()) {
            return flowOf(emptyList())
        }

        val orderMap = buildOrderMap(spec.providerOrder)
        val streams: List<Flow<Pair<SearchProvider, List<SearchResult>>>> = activeProviders.map { provider ->
            val rawFlow = if (provider is FileSearchProvider && spec.scope == SearchScope.FILES) {
                provider.searchFiltered(
                    query = trimmed,
                    category = spec.fileCategory,
                    allowEmptyBrowse = true,
                )
            } else {
                provider.search(trimmed)
            }
            flow {
                // Apps search is instant in memory (0 ms); I/O & network providers wait 80 ms so
                // rapid typing cancels stale work before it starts.
                // Uygulama araması bellekte anında (0 ms); G/Ç ve ağ sağlayıcıları 80 ms bekler ki
                // hızlı yazarken eski işler başlamadan iptal olsun.
                val shouldDebounce = provider.id != SearchProviderIds.APPS &&
                    debounceMs > 0L &&
                    trimmed.isNotEmpty()
                if (shouldDebounce) {
                    delay(debounceMs)
                }
                emitAll(rawFlow)
            }
                .catch { emit(emptyList()) }
                .map { results -> provider to results }
        }

        return flow {
            val sectionMap = LinkedHashMap<String, SearchSection>(activeProviders.size)
            streams.merge().collect { (provider, results) ->
                if (results.isEmpty()) {
                    sectionMap.remove(provider.id)
                } else {
                    sectionMap[provider.id] = SearchSection(
                        providerId = provider.id,
                        order = orderMap[provider.id] ?: provider.order,
                        titleRes = provider.sectionTitleRes,
                        results = results,
                    )
                }
                emit(sectionMap.values.sortedBy { it.order })
            }
        }
    }

    private fun filterProviders(spec: SearchQuerySpec): List<SearchProvider> = when (spec.scope) {
        SearchScope.ALL -> providers.filter { provider ->
            provider.id == SearchProviderIds.APPS || provider.id !in spec.disabledProviders
        }
        SearchScope.APPS -> providers.filter { it.id == SearchProviderIds.APPS }
        SearchScope.FILES -> providers.filter { it.id == SearchProviderIds.FILES }
        SearchScope.WEB -> providers.filter { it.id == SearchProviderIds.WEB }
        SearchScope.CONTACTS -> providers.filter { it.id == SearchProviderIds.CONTACTS }
        SearchScope.SETTINGS -> providers.filter { it.id == SearchProviderIds.SETTINGS }
    }

    private fun buildOrderMap(providerOrder: List<String>): Map<String, Int> {
        val map = HashMap<String, Int>(providerOrder.size)
        providerOrder.forEachIndexed { index, id -> map[id] = index }
        return map
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 80L
    }
}
