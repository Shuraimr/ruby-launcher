// SearchProvider contract and unified SearchResult hierarchy.
// Adding a new source (contacts, settings, plugins) requires one SearchProvider class + one Koin binding.
// SearchProvider sözleşmesi ve birleşik SearchResult hiyerarşisi.
// Yeni bir kaynak (kişiler, ayarlar, eklentiler) eklemek tek SearchProvider sınıfı + tek Koin satırı ister.
package com.shurai.ruby.feature.search.provider

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.shurai.ruby.core.model.AppEntry
import kotlinx.coroutines.flow.Flow

interface SearchProvider {
    val id: String

    /** Lower order sits closer to the search bar (thumb zone); web uses Int.MAX_VALUE to stay on top. */
    val order: Int

    /** Uppercase section header string resource rendered above this provider's results. */
    @get:StringRes
    val sectionTitleRes: Int

    fun search(query: String): Flow<List<SearchResult>>
}

@Immutable
sealed interface SearchResult {
    val id: String
    val score: Int

    @Immutable
    data class App(
        val entry: AppEntry,
        override val score: Int,
    ) : SearchResult {
        override val id: String get() = "app:${entry.key.id}"
    }

    @Immutable
    data class Web(
        val query: String,
        override val score: Int = 0,
    ) : SearchResult {
        override val id: String get() = "web:$query"
    }
}
