// SearchViewModel: debounces typing (100 ms), combines enabled SearchProviders in parallel and runs result actions.
// SearchViewModel: yazmayı 100 ms geciktirir, etkin SearchProvider'ları paralel birleştirir ve sonuç eylemlerini çalıştırır.
package com.shurai.ruby.feature.search.vm

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.feature.search.platform.SearchActions
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.ContactsSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import com.shurai.ruby.feature.search.provider.ShortcutsSearchProvider
import com.shurai.ruby.feature.search.provider.WebSearchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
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
    val iconShape: IconShape = IconShape.CIRCLE,
    val copiedCalculatorId: String? = null,
    val contactsPermissionDenied: Boolean = false,
)

sealed interface SearchEvent {
    data class QueryChanged(val value: String) : SearchEvent
    data object ClearQuery : SearchEvent
    data object SubmitPrimary : SearchEvent
    data class CopyCalculator(val result: SearchResult.Calculator) : SearchEvent
    data class LaunchApp(val key: AppKey) : SearchEvent
    data class LaunchShortcut(val shortcut: SearchResult.Shortcut) : SearchEvent
    data class OpenContact(val lookupUri: String) : SearchEvent
    data class DialContact(val phoneNumber: String) : SearchEvent
    data class SmsContact(val phoneNumber: String) : SearchEvent
    data class ContactsPermissionResult(val granted: Boolean) : SearchEvent
    data object RefreshContactsPermission : SearchEvent
    data object OpenOwnAppSettings : SearchEvent
    data class OpenSetting(val action: String) : SearchEvent
    data class SearchWeb(val query: String) : SearchEvent
    data class SearchPlayStore(val query: String) : SearchEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    providers: List<SearchProvider>,
    settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val systemActions: SystemActions,
    private val searchActions: SearchActions,
    private val shortcutsSearchProvider: ShortcutsSearchProvider,
    private val contactsSearchProvider: ContactsSearchProvider,
) : ViewModel() {

    private val orderedProviders = providers.sortedBy { it.order }

    /**
     * Kept in Compose snapshot state so TextField typing never waits on a Flow round-trip.
     * TextField yazımının Flow gidiş-dönüşünü beklememesi için Compose snapshot durumunda tutulur.
     */
    var query by mutableStateOf("")
        private set

    private val settingsState: StateFlow<Settings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = Settings(),
        )

    private val copiedCalculatorId = MutableStateFlow<String?>(null)
    private val contactsPermissionDenied = MutableStateFlow(false)
    private val contactsRevision = MutableStateFlow(0)
    private var lastKnownContactsPermission: Boolean = contactsSearchProvider.hasPermission()
    private var copyFeedbackJob: Job? = null

    private val queryFlow = snapshotFlow { query }
        .debounce { text -> if (text.isBlank()) 0L else DEBOUNCE_MS }
        .distinctUntilChanged()

    // Read directly from DataStore flow so disabled providers never fire before persisted settings load.
    // Kalıcı ayarlar yüklenmeden kapalı sağlayıcıların çalışmaması için doğrudan DataStore akışından okunur.
    private val disabledProvidersFlow = settingsRepository.settings
        .map { it.disabledSearchProviders }
        .distinctUntilChanged()

    private val sectionsFlow = combine(
        queryFlow,
        disabledProvidersFlow,
        contactsRevision,
    ) { raw, disabled, _ ->
        raw.trim() to disabled
    }.flatMapLatest { (trimmed, disabled) ->
        if (trimmed.isEmpty()) {
            flowOf(emptyList())
        } else {
            // Disabled providers never run; Apps cannot be disabled.
            // Kapalı sağlayıcı hiç çalışmaz; Uygulamalar kapatılamaz.
            val activeProviders = orderedProviders.filter { provider ->
                provider.id == AppSearchProvider.ID || provider.id !in disabled
            }
            if (activeProviders.isEmpty()) {
                flowOf(emptyList())
            } else {
                val perProvider = activeProviders.map { provider ->
                    provider.search(trimmed)
                        .catch { emit(emptyList()) }
                        .map { results ->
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
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SearchUiState> = combine(
        sectionsFlow,
        settingsState.map { it.themedIcons to it.iconShape }.distinctUntilChanged(),
        copiedCalculatorId,
        contactsPermissionDenied,
    ) { sections, (themedIcons, iconShape), copiedId, denied ->
        SearchUiState(
            sections = sections,
            themedIcons = themedIcons,
            iconShape = iconShape,
            copiedCalculatorId = copiedId,
            contactsPermissionDenied = denied,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun peekShortcutIcon(cacheKey: String): ImageBitmap? = shortcutsSearchProvider.peekIcon(cacheKey)

    suspend fun loadShortcutIcon(cacheKey: String): ImageBitmap? = shortcutsSearchProvider.loadIcon(cacheKey)

    fun peekContactPhoto(photoUri: String): ImageBitmap? = contactsSearchProvider.peekPhoto(photoUri)

    suspend fun loadContactPhoto(photoUri: String): ImageBitmap? = contactsSearchProvider.loadPhoto(photoUri)

    fun onEvent(event: SearchEvent): Boolean = when (event) {
        is SearchEvent.QueryChanged -> {
            query = event.value
            false
        }

        SearchEvent.ClearQuery -> {
            query = ""
            copyFeedbackJob?.cancel()
            copiedCalculatorId.value = null
            false
        }

        SearchEvent.SubmitPrimary -> launchPrimaryResult()

        is SearchEvent.CopyCalculator -> {
            copyCalculatorResult(event.result)
            false
        }

        is SearchEvent.LaunchApp -> {
            query = ""
            viewModelScope.launch { appLauncher.launch(event.key) }
            true
        }

        is SearchEvent.LaunchShortcut -> {
            query = ""
            viewModelScope.launch {
                shortcutsSource.start(
                    AppShortcut(
                        id = event.shortcut.shortcutId,
                        packageName = event.shortcut.packageName,
                        userSerial = event.shortcut.userSerial,
                        label = event.shortcut.label,
                    ),
                )
            }
            true
        }

        is SearchEvent.OpenContact -> {
            query = ""
            viewModelScope.launch { searchActions.openContact(event.lookupUri) }
            true
        }

        is SearchEvent.DialContact -> {
            query = ""
            viewModelScope.launch { searchActions.dialPhone(event.phoneNumber) }
            true
        }

        is SearchEvent.SmsContact -> {
            query = ""
            viewModelScope.launch { searchActions.sendSms(event.phoneNumber) }
            true
        }

        is SearchEvent.ContactsPermissionResult -> {
            lastKnownContactsPermission = event.granted
            contactsPermissionDenied.value = !event.granted
            if (event.granted) {
                contactsRevision.value++
            }
            false
        }

        SearchEvent.RefreshContactsPermission -> {
            val granted = contactsSearchProvider.hasPermission()
            if (granted != lastKnownContactsPermission) {
                lastKnownContactsPermission = granted
                if (granted) {
                    contactsPermissionDenied.value = false
                }
                contactsRevision.value++
            }
            false
        }

        SearchEvent.OpenOwnAppSettings -> {
            viewModelScope.launch { searchActions.openOwnAppSettings() }
            false
        }

        is SearchEvent.OpenSetting -> {
            query = ""
            viewModelScope.launch { searchActions.openSettings(event.action) }
            true
        }

        is SearchEvent.SearchWeb -> launchWebSearch(event.query)

        is SearchEvent.SearchPlayStore -> {
            val trimmed = event.query.trim()
            if (trimmed.isEmpty()) {
                false
            } else {
                query = ""
                viewModelScope.launch { searchActions.openPlayStore(trimmed) }
                true
            }
        }
    }

    private fun launchPrimaryResult(): Boolean {
        val firstActionable = uiState.value.sections
            .asSequence()
            .flatMap { it.results.asSequence() }
            .firstOrNull { it !is SearchResult.ContactsPermissionPrompt }

        if (firstActionable != null) {
            return when (firstActionable) {
                is SearchResult.Calculator -> {
                    copyCalculatorResult(firstActionable)
                    false
                }

                is SearchResult.App -> {
                    query = ""
                    viewModelScope.launch { appLauncher.launch(firstActionable.entry.key) }
                    true
                }

                is SearchResult.Shortcut -> {
                    query = ""
                    viewModelScope.launch {
                        shortcutsSource.start(
                            AppShortcut(
                                id = firstActionable.shortcutId,
                                packageName = firstActionable.packageName,
                                userSerial = firstActionable.userSerial,
                                label = firstActionable.label,
                            ),
                        )
                    }
                    true
                }

                is SearchResult.Contact -> {
                    query = ""
                    viewModelScope.launch { searchActions.openContact(firstActionable.lookupUri) }
                    true
                }

                is SearchResult.Setting -> {
                    query = ""
                    viewModelScope.launch { searchActions.openSettings(firstActionable.action) }
                    true
                }

                is SearchResult.Web -> launchWebSearch(firstActionable.query)

                is SearchResult.PlayStore -> {
                    query = ""
                    viewModelScope.launch { searchActions.openPlayStore(firstActionable.query) }
                    true
                }

                SearchResult.ContactsPermissionPrompt -> false
            }
        }

        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && WebSearchProvider.ID !in settingsState.value.disabledSearchProviders) {
            return launchWebSearch(trimmed)
        }
        return false
    }

    private fun launchWebSearch(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return false
        val url = settingsState.value.webSearchEngine.searchUrl(trimmed)
        query = ""
        viewModelScope.launch {
            if (!searchActions.openWebUrl(url)) {
                systemActions.webSearch(trimmed)
            }
        }
        return true
    }

    private fun copyCalculatorResult(result: SearchResult.Calculator) {
        copyFeedbackJob?.cancel()
        copyFeedbackJob = viewModelScope.launch {
            val copied = searchActions.copyToClipboard(result.expression, result.formattedValue)
            if (copied) {
                copiedCalculatorId.value = result.id
                delay(COPY_CONFIRMATION_MS)
                if (copiedCalculatorId.value == result.id) {
                    copiedCalculatorId.value = null
                }
            }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 100L
        const val COPY_CONFIRMATION_MS = 1_500L
    }
}
