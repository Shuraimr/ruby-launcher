// Always-available web search fallback provider; stays at the top/end of the search sections.
// Her zaman hazır web araması yedek sağlayıcısı; arama bölümlerinin en sonunda/üstünde yer alır.
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class WebSearchProvider : SearchProvider {
    override val id: String = ID
    override val order: Int = Int.MAX_VALUE
    override val sectionTitleRes: Int = R.string.search_section_web

    override fun search(query: String): Flow<List<SearchResult>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return flowOf(listOf(SearchResult.Web(query = trimmed)))
    }

    companion object {
        const val ID = "web"
    }
}
