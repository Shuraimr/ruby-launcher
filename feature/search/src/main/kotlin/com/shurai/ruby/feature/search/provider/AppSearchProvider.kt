// In-memory Turkish-aware app search provider with tiered ranking (exact > prefix > word-start > contains).
// Bellek içi Türkçe duyarlı uygulama arama sağlayıcısı; kademeli puanlama (tam > baş > kelime başı > içerir).
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.AppEntry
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
        val normQuery = TurkishNormalizer.normalize(query.trim())
        if (normQuery.isEmpty()) return flowOf(emptyList())
        return apps.map { entries ->
            entries.mapNotNull { entry ->
                val points = scoreNormalized(TurkishNormalizer.normalize(entry.label), normQuery)
                if (points > 0) SearchResult.App(entry = entry, score = points) else null
            }.sortedWith(
                compareByDescending<SearchResult.App> { it.score }
                    .thenBy { it.entry.label.length }
                    .thenBy { it.entry.label.lowercase() },
            )
        }
    }

    companion object {
        const val ID = "apps"
        const val ORDER = 0

        const val SCORE_EXACT = 400
        const val SCORE_PREFIX = 300
        const val SCORE_WORD_START = 200
        const val SCORE_CONTAINS = 100

        private val WORD_SPLIT = Regex("[^a-z0-9]+")

        /**
         * Scores [label] against [query] using Turkish folding. Higher score = stronger match; 0 = no match.
         * [label]'ı [query]'ye karşı Türkçe katlamayla puanlar. Yüksek puan = daha güçlü eşleşme; 0 = eşleşme yok.
         */
        fun score(label: String, query: String): Int {
            val normQuery = TurkishNormalizer.normalize(query.trim())
            if (normQuery.isEmpty()) return 0
            return scoreNormalized(TurkishNormalizer.normalize(label), normQuery)
        }

        private fun scoreNormalized(normLabel: String, normQuery: String): Int {
            if (normLabel.isEmpty()) return 0
            return when {
                normLabel == normQuery -> SCORE_EXACT
                normLabel.startsWith(normQuery) -> SCORE_PREFIX
                matchesWordStart(normLabel, normQuery) -> SCORE_WORD_START
                normLabel.contains(normQuery) -> SCORE_CONTAINS
                else -> 0
            }
        }

        private fun matchesWordStart(normLabel: String, normQuery: String): Boolean =
            normLabel.split(WORD_SPLIT).any { word -> word.isNotEmpty() && word.startsWith(normQuery) }
    }
}
