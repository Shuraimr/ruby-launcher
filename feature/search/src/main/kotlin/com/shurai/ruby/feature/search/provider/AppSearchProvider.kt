// In-memory Turkish-aware app search provider with tiered ranking (exact > prefix > word-start > initials > contains).
// Bellek içi Türkçe duyarlı uygulama arama sağlayıcısı; kademeli puanlama (tam > baş > kelime başı > baş harf > içerir).
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppMatcher
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class AppSearchProvider(
    private val apps: Flow<List<AppEntry>>,
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_apps

    override fun search(query: String): Flow<List<SearchResult>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return apps.map { entries ->
            entries.mapNotNull { entry ->
                val points = AppMatcher.score(entry.label, trimmed)
                if (points > 0) SearchResult.App(entry = entry, score = points) else null
            }.sortedWith(
                compareByDescending<SearchResult.App> { it.score }
                    .thenBy { it.entry.label.length }
                    .thenBy { it.entry.label.lowercase() },
            )
        }
    }

    companion object {
        const val ID = SearchProviderIds.APPS
        const val ORDER = 0

        const val SCORE_EXACT = AppMatcher.SCORE_EXACT
        const val SCORE_PREFIX = AppMatcher.SCORE_PREFIX
        const val SCORE_WORD_START = AppMatcher.SCORE_WORD_START
        const val SCORE_INITIALS = AppMatcher.SCORE_INITIALS
        const val SCORE_CONTAINS = AppMatcher.SCORE_CONTAINS

        /**
         * Scores [label] against [query] using Turkish folding, word-start, and initials matching.
         * [label]'ı [query]'ye karşı Türkçe katlama, kelime başı ve baş harf eşleşmesiyle puanlar.
         */
        fun score(label: String, query: String): Int = AppMatcher.score(label, query)
    }
}
