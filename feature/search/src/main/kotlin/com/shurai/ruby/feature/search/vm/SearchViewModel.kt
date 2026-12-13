// SearchViewModel: drives independent per-provider search, scope chips, top-match shortcuts,
// recent searches, frequent apps, recent files, and all search result actions.
//
// SearchViewModel: bağımsız sağlayıcı aramasını, kapsam çiplerini, en iyi eşleşme kısayollarını,
// son aramaları, sık açılan uygulamaları, son dosyaları ve tüm sonuç eylemlerini yönetir.
package com.shurai.ruby.feature.search.vm

import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.RecentSearchesRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.data.UsageCounter
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.AppSystemExtras
import com.shurai.ruby.core.platform.FilePermissionState
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.feature.search.platform.SearchActions
import com.shurai.ruby.feature.search.provider.ContactsSearchProvider
import com.shurai.ruby.feature.search.provider.FileCategory
import com.shurai.ruby.feature.search.provider.FileSearchProvider
import com.shurai.ruby.feature.search.provider.SearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import com.shurai.ruby.feature.search.provider.ShortcutsSearchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One shortcut pill inside the Best Match card. / En iyi eşleşme kartındaki kısayol öğesi. */
@Immutable
data class TopMatchShortcut(
    val shortcut: AppShortcut,
    val icon: ImageBitmap? = null,
)

/** Promoted best app match in "All" scope with up to 4 quick shortcuts. / "Tümü" kapsamında en iyi uygulama eşleşmesi + en çok 4 kısayolu. */
@Immutable
data class TopAppMatch(
    val app: SearchResult.App,
    val shortcuts: List<TopMatchShortcut> = emptyList(),
)

@Immutable
data class SearchUiState(
    val query: String = "",
    val scope: SearchScope = SearchScope.ALL,
    val fileCategory: FileCategory? = null,
    val topMatch: TopAppMatch? = null,
    val sections: List<SearchSection> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val frequentApps: List<AppEntry> = emptyList(),
    val recentFiles: List<SearchResult.FileItem> = emptyList(),
    val iconStyle: IconStyle = IconStyle.DEPTH,
    val iconShape: IconShape = IconShape.ROUNDED,
    val iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    val autoKeyboard: Boolean = true,
    val enterOpensTop: Boolean = true,
    val liveMotion: Boolean = true,
    val showRecentFiles: Boolean = true,
    val saveHistory: Boolean = true,
    val voiceSearchAvailable: Boolean = false,
    val copiedCalculatorId: String? = null,
    val contactsPermissionDenied: Boolean = false,
    val filesPermissionDenied: Boolean = false,
    val filePermission: FilePermissionState = FilePermissionState(),
)

sealed interface SearchEvent {
    data class QueryChanged(val value: String) : SearchEvent
    data object ClearQuery : SearchEvent
    data class SelectScope(val scope: SearchScope) : SearchEvent
    data class SelectFileCategory(val category: FileCategory?) : SearchEvent
    data class ApplyRecentSearch(val query: String) : SearchEvent
    data class RemoveRecentSearch(val query: String) : SearchEvent
    data object SubmitPrimary : SearchEvent
    data class CopyCalculator(val result: SearchResult.Calculator) : SearchEvent
    data class LaunchApp(val key: AppKey) : SearchEvent
    data class LaunchAppShortcut(val shortcut: AppShortcut) : SearchEvent
    data class LaunchShortcut(val shortcut: SearchResult.Shortcut) : SearchEvent
    data class OpenFile(val file: SearchResult.FileItem) : SearchEvent
    data class ShareFile(val file: SearchResult.FileItem) : SearchEvent
    data class FilesPermissionResult(val granted: Boolean) : SearchEvent
    data object OpenAllFilesAccess : SearchEvent
    data class OpenContact(val lookupUri: String) : SearchEvent
    data class DialContact(val phoneNumber: String) : SearchEvent
    data class SmsContact(val phoneNumber: String) : SearchEvent
    data class ContactsPermissionResult(val granted: Boolean) : SearchEvent
    data object RefreshPermissions : SearchEvent
    data object OpenOwnAppSettings : SearchEvent
    data class OpenSetting(val action: String) : SearchEvent
    data class SearchWeb(val query: String) : SearchEvent
    data class SearchPlayStore(val query: String) : SearchEvent
    data object LaunchVoiceSearch : SearchEvent
    data class SetInitialQuery(val query: String) : SearchEvent
    data object ResetSession : SearchEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    providers: List<SearchProvider>,
    settingsRepository: SettingsRepository,
    appsRepository: AppsRepository,
    private val recentSearchesRepository: RecentSearchesRepository,
    private val usageCounter: UsageCounter,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val systemActions: SystemActions,
    private val extras: AppSystemExtras,
    private val searchActions: SearchActions,
    private val shortcutsSearchProvider: ShortcutsSearchProvider,
    private val contactsSearchProvider: ContactsSearchProvider,
    private val fileSearchProvider: FileSearchProvider,
) : ViewModel() {

    private val aggregator = SearchAggregator(providers)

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

    private val selectedScope = MutableStateFlow(SearchScope.ALL)
    private val selectedFileCategory = MutableStateFlow<FileCategory?>(null)
    private val copiedCalculatorId = MutableStateFlow<String?>(null)
    private val contactsPermissionDenied = MutableStateFlow(false)
    private val filesPermissionDenied = MutableStateFlow(false)
    private val permissionRevision = MutableStateFlow(0)
    private val filePermissionState = MutableStateFlow(fileSearchProvider.permissionState())
    private val recentFiles = MutableStateFlow<List<SearchResult.FileItem>>(emptyList())
    private val voiceIntent = MutableStateFlow<Intent?>(null)
    private val topMatchShortcuts = MutableStateFlow<Pair<AppKey, List<TopMatchShortcut>>?>(null)

    private var lastKnownContactsPermission: Boolean = contactsSearchProvider.hasPermission()
    private var lastKnownFilePermission: FilePermissionState = fileSearchProvider.permissionState()
    private var copyFeedbackJob: Job? = null
    private var topMatchShortcutsJob: Job? = null
    private var lastTopMatchKey: AppKey? = null

    private val rawQueryFlow = snapshotFlow { query }.distinctUntilChanged()

    private val querySpecFlow = combine(
        rawQueryFlow,
        selectedScope,
        selectedFileCategory,
        settingsRepository.settings.map { it.disabledSearchProviders to it.searchProviderOrder }.distinctUntilChanged(),
        permissionRevision,
    ) { raw, scope, fileCategory, (disabled, order), rev ->
        SearchQuerySpec(
            query = raw,
            scope = scope,
            fileCategory = fileCategory,
            disabledProviders = disabled,
            providerOrder = order,
            revision = rev,
        )
    }

    private val sectionsFlow = aggregator.aggregate(querySpecFlow)
        .flowOn(Dispatchers.Default)

    private val frequentAppsFlow = combine(
        appsRepository.visibleApps,
        usageCounter.snapshot,
    ) { apps, snapshot ->
        val frequent = snapshot.topFrequent(apps, limit = FREQUENT_LIMIT)
        if (frequent.isNotEmpty()) frequent else apps.take(FREQUENT_LIMIT)
    }.flowOn(Dispatchers.Default)

    private data class EmptyQueryBundle(
        val recentSearches: List<String>,
        val frequentApps: List<AppEntry>,
        val recentFiles: List<SearchResult.FileItem>,
        val voiceAvailable: Boolean,
    )

    private data class StatusBundle(
        val copiedCalcId: String?,
        val contactsDenied: Boolean,
        val filesDenied: Boolean,
        val filePerm: FilePermissionState,
        val topShortcuts: Pair<AppKey, List<TopMatchShortcut>>?,
    )

    private val emptyQueryBundle = combine(
        recentSearchesRepository.recentSearches,
        frequentAppsFlow,
        recentFiles,
        voiceIntent.map { it != null }.distinctUntilChanged(),
    ) { recents, frequent, files, voiceAvailable ->
        EmptyQueryBundle(recents, frequent, files, voiceAvailable)
    }

    private val statusBundle = combine(
        copiedCalculatorId,
        contactsPermissionDenied,
        filesPermissionDenied,
        filePermissionState,
        topMatchShortcuts,
    ) { copied, contactsDenied, filesDenied, filePerm, topShortcuts ->
        StatusBundle(copied, contactsDenied, filesDenied, filePerm, topShortcuts)
    }

    val uiState: StateFlow<SearchUiState> = combine(
        querySpecFlow,
        sectionsFlow,
        settingsState,
        emptyQueryBundle,
        statusBundle,
    ) { spec, rawSections, settings, emptyBundle, status ->
        val trimmed = spec.query.trim()
        var topMatch: TopAppMatch? = null
        var displaySections = rawSections

        // In "All" scope with a non-empty query, promote the top app result to the large Best Match card
        // with up to 4 quick shortcuts, and keep remaining apps in the Apps section.
        // "Tümü" kapsamında sorgu varken en iyi uygulama eşleşmesini en çok 4 kısayoluyla büyük karta çıkar;
        // kalan uygulamalar Uygulamalar bölümünde kalır.
        if (spec.scope == SearchScope.ALL && trimmed.isNotEmpty()) {
            val appsSection = rawSections.firstOrNull { it.providerId == SearchProviderIds.APPS }
            val appResults = appsSection?.results?.filterIsInstance<SearchResult.App>().orEmpty()
            val best = appResults.firstOrNull()
            if (best != null) {
                val shortcuts = if (status.topShortcuts?.first == best.entry.key) {
                    status.topShortcuts.second
                } else {
                    emptyList()
                }
                topMatch = TopAppMatch(app = best, shortcuts = shortcuts)
                scheduleTopMatchShortcuts(best.entry.key)
                val remainingApps = appResults.drop(1)
                displaySections = rawSections.mapNotNull { section ->
                    if (section.providerId != SearchProviderIds.APPS) {
                        section
                    } else if (remainingApps.isEmpty()) {
                        null
                    } else {
                        section.copy(results = remainingApps)
                    }
                }
            } else {
                clearTopMatchShortcuts()
            }
        } else {
            clearTopMatchShortcuts()
        }

        SearchUiState(
            query = spec.query,
            scope = spec.scope,
            fileCategory = spec.fileCategory,
            topMatch = topMatch,
            sections = displaySections,
            recentSearches = if (settings.searchSaveHistory) emptyBundle.recentSearches.take(RECENT_CHIPS_LIMIT) else emptyList(),
            frequentApps = emptyBundle.frequentApps,
            recentFiles = if (settings.searchShowRecentFiles && status.filePerm.hasAnyFileAccess) {
                emptyBundle.recentFiles
            } else {
                emptyList()
            },
            iconStyle = settings.iconStyle,
            iconShape = settings.iconShape,
            iconCornerPercent = settings.iconCornerPercent,
            webSearchEngine = settings.webSearchEngine,
            autoKeyboard = settings.searchAutoKeyboard,
            enterOpensTop = settings.searchEnterOpensTop,
            liveMotion = settings.searchLiveMotion,
            showRecentFiles = settings.searchShowRecentFiles,
            saveHistory = settings.searchSaveHistory,
            voiceSearchAvailable = emptyBundle.voiceAvailable,
            copiedCalculatorId = status.copiedCalcId,
            contactsPermissionDenied = status.contactsDenied,
            filesPermissionDenied = status.filesDenied,
            filePermission = status.filePerm,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    init {
        viewModelScope.launch { usageCounter.load() }
        viewModelScope.launch { voiceIntent.value = extras.resolveVoiceSearchIntent() }
        refreshRecentFiles()
    }

    fun requiredMediaPermissions(): Array<String> = systemActions.requiredMediaPermissions()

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

        is SearchEvent.SelectScope -> {
            selectedScope.value = event.scope
            if (event.scope != SearchScope.FILES) {
                selectedFileCategory.value = null
            }
            false
        }

        is SearchEvent.SelectFileCategory -> {
            selectedFileCategory.value = if (selectedFileCategory.value == event.category) null else event.category
            false
        }

        is SearchEvent.ApplyRecentSearch -> {
            query = event.query
            false
        }

        is SearchEvent.RemoveRecentSearch -> {
            viewModelScope.launch { recentSearchesRepository.remove(event.query) }
            false
        }

        SearchEvent.SubmitPrimary -> launchPrimaryResult()

        is SearchEvent.CopyCalculator -> {
            copyCalculatorResult(event.result)
            false
        }

        is SearchEvent.LaunchApp -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch {
                val launched = appLauncher.launch(event.key)
                if (launched) usageCounter.recordLaunch(event.key)
            }
            true
        }

        is SearchEvent.LaunchAppShortcut -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { shortcutsSource.start(event.shortcut) }
            true
        }

        is SearchEvent.LaunchShortcut -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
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

        is SearchEvent.OpenFile -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { searchActions.openFile(event.file.contentUri, event.file.mimeType) }
            true
        }

        is SearchEvent.ShareFile -> {
            viewModelScope.launch { searchActions.shareFile(event.file.contentUri, event.file.mimeType) }
            false
        }

        is SearchEvent.FilesPermissionResult -> {
            val currentPerm = fileSearchProvider.permissionState()
            lastKnownFilePermission = currentPerm
            filePermissionState.value = currentPerm
            filesPermissionDenied.value = !event.granted && !currentPerm.hasAnyFileAccess
            if (currentPerm.hasAnyFileAccess) {
                permissionRevision.value++
                refreshRecentFiles()
            }
            false
        }

        SearchEvent.OpenAllFilesAccess -> {
            viewModelScope.launch { systemActions.openAllFilesAccessSettings() }
            false
        }

        is SearchEvent.OpenContact -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { searchActions.openContact(event.lookupUri) }
            true
        }

        is SearchEvent.DialContact -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { searchActions.dialPhone(event.phoneNumber) }
            true
        }

        is SearchEvent.SmsContact -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { searchActions.sendSms(event.phoneNumber) }
            true
        }

        is SearchEvent.ContactsPermissionResult -> {
            lastKnownContactsPermission = event.granted
            contactsPermissionDenied.value = !event.granted
            if (event.granted) permissionRevision.value++
            false
        }

        SearchEvent.RefreshPermissions -> {
            var changed = false
            val contactsGranted = contactsSearchProvider.hasPermission()
            if (contactsGranted != lastKnownContactsPermission) {
                lastKnownContactsPermission = contactsGranted
                if (contactsGranted) contactsPermissionDenied.value = false
                changed = true
            }
            val filePerm = fileSearchProvider.permissionState()
            if (filePerm != lastKnownFilePermission) {
                lastKnownFilePermission = filePerm
                filePermissionState.value = filePerm
                if (filePerm.hasAnyFileAccess) filesPermissionDenied.value = false
                changed = true
            }
            if (changed) permissionRevision.value++
            refreshRecentFiles()
            false
        }

        SearchEvent.OpenOwnAppSettings -> {
            viewModelScope.launch { searchActions.openOwnAppSettings() }
            false
        }

        is SearchEvent.OpenSetting -> {
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch { searchActions.openSettings(event.action) }
            true
        }

        is SearchEvent.SearchWeb -> launchWebSearch(event.query)

        is SearchEvent.SearchPlayStore -> {
            val trimmed = event.query.trim()
            if (trimmed.isEmpty()) {
                false
            } else {
                saveQuery(trimmed)
                resetAfterLaunch()
                viewModelScope.launch { searchActions.openPlayStore(trimmed) }
                true
            }
        }

        SearchEvent.LaunchVoiceSearch -> {
            val intent = voiceIntent.value ?: return false
            viewModelScope.launch { extras.launchVoiceSearch(intent) }
            true
        }

        is SearchEvent.SetInitialQuery -> {
            selectedScope.value = SearchScope.ALL
            selectedFileCategory.value = null
            query = event.query
            false
        }

        SearchEvent.ResetSession -> {
            resetAfterLaunch()
            false
        }
    }

    private fun launchPrimaryResult(): Boolean {
        if (!settingsState.value.searchEnterOpensTop) return false

        val state = uiState.value
        // 1. Best Match card (top app in All scope). / 1. En iyi eşleşme kartı.
        state.topMatch?.let { top ->
            saveCurrentQueryIfNeeded()
            resetAfterLaunch()
            viewModelScope.launch {
                val launched = appLauncher.launch(top.app.entry.key)
                if (launched) usageCounter.recordLaunch(top.app.entry.key)
            }
            return true
        }

        // 2. First actionable result in displayed order. / 2. Görünen sıradaki ilk açılabilir sonuç.
        val firstActionable = state.sections
            .asSequence()
            .flatMap { it.results.asSequence() }
            .firstOrNull {
                it !is SearchResult.ContactsPermissionPrompt && it !is SearchResult.FilesPermissionPrompt
            }

        if (firstActionable != null) {
            return when (firstActionable) {
                is SearchResult.Calculator -> {
                    copyCalculatorResult(firstActionable)
                    false
                }

                is SearchResult.App -> {
                    saveCurrentQueryIfNeeded()
                    resetAfterLaunch()
                    viewModelScope.launch {
                        val launched = appLauncher.launch(firstActionable.entry.key)
                        if (launched) usageCounter.recordLaunch(firstActionable.entry.key)
                    }
                    true
                }

                is SearchResult.Shortcut -> {
                    saveCurrentQueryIfNeeded()
                    resetAfterLaunch()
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

                is SearchResult.FileItem -> {
                    saveCurrentQueryIfNeeded()
                    resetAfterLaunch()
                    viewModelScope.launch { searchActions.openFile(firstActionable.contentUri, firstActionable.mimeType) }
                    true
                }

                is SearchResult.Contact -> {
                    saveCurrentQueryIfNeeded()
                    resetAfterLaunch()
                    viewModelScope.launch { searchActions.openContact(firstActionable.lookupUri) }
                    true
                }

                is SearchResult.Setting -> {
                    saveCurrentQueryIfNeeded()
                    resetAfterLaunch()
                    viewModelScope.launch { searchActions.openSettings(firstActionable.action) }
                    true
                }

                is SearchResult.Web -> launchWebSearch(firstActionable.query)

                is SearchResult.WebSuggestion -> launchWebSearch(firstActionable.suggestion)

                is SearchResult.PlayStore -> {
                    saveQuery(firstActionable.query)
                    resetAfterLaunch()
                    viewModelScope.launch { searchActions.openPlayStore(firstActionable.query) }
                    true
                }

                SearchResult.ContactsPermissionPrompt,
                SearchResult.FilesPermissionPrompt,
                -> false
            }
        }

        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && SearchProviderIds.WEB !in settingsState.value.disabledSearchProviders) {
            return launchWebSearch(trimmed)
        }
        return false
    }

    private fun launchWebSearch(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return false
        val url = settingsState.value.webSearchEngine.searchUrl(trimmed)
        saveQuery(trimmed)
        resetAfterLaunch()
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

    private fun saveCurrentQueryIfNeeded() {
        saveQuery(query)
    }

    private fun saveQuery(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !settingsState.value.searchSaveHistory) return
        viewModelScope.launch { recentSearchesRepository.add(trimmed) }
    }

    private fun resetAfterLaunch() {
        query = ""
        selectedScope.value = SearchScope.ALL
        selectedFileCategory.value = null
        copyFeedbackJob?.cancel()
        copiedCalculatorId.value = null
        clearTopMatchShortcuts()
    }

    private fun refreshRecentFiles() {
        viewModelScope.launch {
            recentFiles.value = fileSearchProvider.loadRecentFiles(FileSearchProvider.RECENT_LIMIT)
        }
    }

    private fun scheduleTopMatchShortcuts(key: AppKey) {
        if (lastTopMatchKey == key) return
        lastTopMatchKey = key
        topMatchShortcutsJob?.cancel()
        topMatchShortcutsJob = viewModelScope.launch {
            val shortcuts = shortcutsSource.shortcutsFor(key).take(TOP_MATCH_SHORTCUTS_LIMIT)
            val icons = extras.loadShortcutIcons(key, shortcuts.map { it.id })
                .mapValues { it.value.asImageBitmap() }
            if (lastTopMatchKey == key) {
                topMatchShortcuts.value = key to shortcuts.map { TopMatchShortcut(it, icons[it.id]) }
            }
        }
    }

    private fun clearTopMatchShortcuts() {
        if (lastTopMatchKey == null) return
        lastTopMatchKey = null
        topMatchShortcutsJob?.cancel()
        topMatchShortcuts.value = null
    }

    private companion object {
        const val COPY_CONFIRMATION_MS = 1_500L
        const val FREQUENT_LIMIT = 4
        const val RECENT_CHIPS_LIMIT = 6
        const val TOP_MATCH_SHORTCUTS_LIMIT = 4
    }
}
