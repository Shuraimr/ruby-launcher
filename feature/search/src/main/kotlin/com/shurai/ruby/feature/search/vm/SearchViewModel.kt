// SearchViewModel: debounces typing (100 ms), combines all SearchProviders in parallel and launches results.
// SearchViewModel: yazmayı 100 ms geciktirir, tüm SearchProvider'ları paralel birleştirir ve sonuçları açar.
package com.shurai.ruby.feature.search.vm

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SearchSection(
    val providerId: String,
    val order: Int,
    @get:StringRes val titleRes: Int,
    val results: List<SearchResult>,
)

@Immutable
data class SearchUiState(
    val sections: List<SearchSection> = emptyList(),
    val themedIcons: Boolean = true,
)

sealed interface SearchEvent {
    data class QueryChanged(val value: String) : SearchEvent
    data object ClearQuery : SearchEvent
    data object SubmitPrimary : SearchEvent
    data class LaunchApp(val key: AppKey) : SearchEvent
    data class SearchWeb(val query: String) : SearchEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    providers: List<SearchProvider>,
    settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val systemActions: SystemActions,
) : ViewModel() {

    private val orderedProviders = providers.sortedBy { it.order }

    /**
     * Kept in Compose snapshot state so TextField typing never waits on a Flow round-trip.
     * TextField yazımının Flow gidiş-dönüşünü beklememesi için Compose snapshot durumunda tutulur.
     */
    var query by mutableStateOf("")
        private set

    private val sectionsFlow = snapshotFlow { query }
        .debounce { text -> if (text.isBlank()) 0L else DEBOUNCE_MS }
        .distinctUntilChanged()
        .flatMapLatest { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || orderedProviders.isEmpty()) {
                flowOf(emptyList())
            } else {
                val perProvider = orderedProviders.map { provider ->
                    provider.search(trimmed).map { results ->
                        SearchSection(
                            providerId = provider.id,
                            order = provider.order,
                            titleRes = provider.sectionTitleRes,
                            results = results,
                        )
                    }
                }
                combine(perProvider) { array ->
                    array.filter { it.results.isNotEmpty() }.sortedBy { it.order }
                }
            }
        }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<SearchUiState> = combine(
        sectionsFlow,
        settingsRepository.settings.map { it.themedIcons }.distinctUntilChanged(),
    ) { sections, themedIcons ->
        SearchUiState(sections = sections, themedIcons = themedIcons)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun onEvent(event: SearchEvent): Boolean = when (event) {
        is SearchEvent.QueryChanged -> {
            query = event.value
            false
        }

        SearchEvent.ClearQuery -> {
            query = ""
            false
        }

        SearchEvent.SubmitPrimary -> launchPrimaryResult()

        is SearchEvent.LaunchApp -> {
            query = ""
            viewModelScope.launch { appLauncher.launch(event.key) }
            true
        }

        is SearchEvent.SearchWeb -> {
            val trimmed = event.query.trim()
            if (trimmed.isEmpty()) {
                false
            } else {
                query = ""
                viewModelScope.launch { systemActions.webSearch(trimmed) }
                true
            }
        }
    }

    private fun launchPrimaryResult(): Boolean {
        val firstApp = uiState.value.sections
            .asSequence()
            .flatMap { it.results.asSequence() }
            .filterIsInstance<SearchResult.App>()
            .firstOrNull()
        if (firstApp != null) {
            query = ""
            viewModelScope.launch { appLauncher.launch(firstApp.entry.key) }
            return true
        }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            query = ""
            viewModelScope.launch { systemActions.webSearch(trimmed) }
            return true
        }
        return false
    }

    private companion object {
        const val DEBOUNCE_MS = 100L
    }
}
