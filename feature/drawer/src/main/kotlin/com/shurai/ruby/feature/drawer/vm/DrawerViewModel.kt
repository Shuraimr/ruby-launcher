// DrawerViewModel: builds drawer UI state (frequent apps, new-app markers, sort modes, hidden apps,
// Turkish A-Z scrubber index) and handles all drawer user actions.
// DrawerViewModel: çekmece arayüz durumunu (sık kullanılanlar, yeni uygulama işaretleri, sıralama kipleri,
// gizli uygulamalar, Türkçe A-Z kaydırıcı dizini) kurar ve tüm çekmece eylemlerini yönetir.
package com.shurai.ruby.feature.drawer.vm

import android.content.Intent
import android.graphics.Rect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppMatcher
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.core.platform.widget.NotificationBridge
import com.shurai.ruby.feature.drawer.data.UsageCounter
import com.shurai.ruby.feature.drawer.data.UsageSnapshot
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.platform.AppSystemExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

enum class DrawerTab { PERSONAL, WORK }

@Immutable
data class DrawerMenuAnchor(val left: Float, val top: Float, val right: Float, val bottom: Float)

@Immutable
data class DrawerShortcutRow(
    val shortcut: AppShortcut,
    val icon: ImageBitmap? = null,
)

@Immutable
data class DrawerAppMenuState(
    val entry: AppEntry,
    val anchor: DrawerMenuAnchor,
    val shortcuts: List<DrawerShortcutRow> = emptyList(),
    val isSystemApp: Boolean = false,
)

@Immutable
data class DrawerLetter(
    val label: String,
    val firstItemIndex: Int,
)

@Immutable
data class DrawerUiState(
    val apps: List<AppEntry> = emptyList(),
    val frequentApps: List<AppEntry> = emptyList(),
    val newAppIds: Set<String> = emptySet(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val hiddenSheetOpen: Boolean = false,
    val sort: DrawerSort = DrawerSort.AZ,
    val letters: List<DrawerLetter> = emptyList(),
    val itemLetters: List<String> = emptyList(),
    val hasWorkProfile: Boolean = false,
    val selectedTab: DrawerTab = DrawerTab.PERSONAL,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val iconStyle: IconStyle = IconStyle.DEPTH,
    val iconShape: IconShape = IconShape.ROUNDED,
    val iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    val iconSize: IconSize = IconSize.MEDIUM,
    val showLabels: Boolean = true,
    val badgedPackages: Set<String> = emptySet(),
    val canAddToHome: Boolean = true,
    val voiceSearchAvailable: Boolean = false,
    val appMenu: DrawerAppMenuState? = null,
    val filterQuery: String = "",
    val isFilterActive: Boolean = false,
)

sealed interface DrawerEvent {
    data class SelectTab(val tab: DrawerTab) : DrawerEvent
    data object CycleSort : DrawerEvent
    data object CycleColumns : DrawerEvent
    data object OpenHiddenSheet : DrawerEvent
    data object DismissHiddenSheet : DrawerEvent
    data class UnhideApp(val appId: String) : DrawerEvent
    data class LaunchApp(val key: AppKey, val sourceBounds: Rect? = null) : DrawerEvent
    data class OpenAppMenu(val entry: AppEntry, val anchor: DrawerMenuAnchor) : DrawerEvent
    data object DismissAppMenu : DrawerEvent
    data class LaunchShortcut(val shortcut: AppShortcut) : DrawerEvent
    data class OpenAppInfo(val key: AppKey) : DrawerEvent
    data class AddToHome(val key: AppKey) : DrawerEvent
    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : DrawerEvent
    data object LaunchVoiceSearch : DrawerEvent
    data object ActivateFilter : DrawerEvent
    data class FilterQueryChanged(val value: String) : DrawerEvent
    data object ClearFilter : DrawerEvent
    data object LaunchFirstFilteredApp : DrawerEvent
    data object ResetOverlays : DrawerEvent
}

class DrawerViewModel(
    appsRepository: AppsRepository,
    private val homeRepository: HomeRepository,
    private val settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    notificationBridge: NotificationBridge,
    private val extras: AppSystemExtras,
    private val usageCounter: UsageCounter,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(DrawerTab.PERSONAL)
    private val appMenu = MutableStateFlow<DrawerAppMenuState?>(null)
    private val hiddenSheetOpen = MutableStateFlow(false)
    /**
     * Filter text lives in Compose snapshot state, not a StateFlow: the field must read back the exact
     * value it just wrote in the same frame. A Flow round-trip (combine -> stateIn -> collect) lags a
     * frame, so the field briefly sees a stale value, drops the IME composing region and fast typing
     * scrambles letters ("uygulama" -> "uy glau").
     * Filtre metni StateFlow'da değil Compose snapshot durumunda: alan, yazdığı değeri aynı karede geri
     * okumalı. Flow gidiş-dönüşü bir kare gecikir; alan kısa süre eski değeri görür, klavyenin composing
     * bölgesi düşer ve hızlı yazımda harfler karışır ("uygulama" -> "uy glau").
     */
    var filterQuery by mutableStateOf("")
        private set
    private val isFilterActive = MutableStateFlow(false)
    private val voiceIntent = MutableStateFlow<Intent?>(null)
    private val installTimes = MutableStateFlow<Map<String, Long>>(emptyMap())
    private var menuLoadJob: Job? = null

    private data class RepoState(
        val allApps: List<AppEntry>,
        val layout: HomeLayout,
        val settings: Settings,
        val activeNotificationPackages: Set<String>,
    )

    private data class DataState(
        val usage: UsageSnapshot,
        val installTimes: Map<String, Long>,
        val voiceIntent: Intent?,
    )

    private data class LocalUiState(
        val tab: DrawerTab,
        val appMenu: DrawerAppMenuState?,
        val hiddenSheetOpen: Boolean,
        val filterQuery: String,
        val isFilterActive: Boolean,
    )

    private val repoState = combine(
        appsRepository.allApps,
        homeRepository.layout,
        settingsRepository.settings,
        notificationBridge.activePackages,
    ) { allApps, layout, settings, activePackages ->
        RepoState(allApps, layout, settings, activePackages)
    }

    private val dataState = combine(
        usageCounter.snapshot,
        installTimes,
        voiceIntent,
    ) { usage, installs, voice ->
        DataState(usage, installs, voice)
    }

    private val localUiState = combine(
        selectedTab,
        appMenu,
        hiddenSheetOpen,
        snapshotFlow { filterQuery }.distinctUntilChanged(),
        isFilterActive,
    ) { tab, menu, hiddenOpen, query, filterActive ->
        LocalUiState(tab, menu, hiddenOpen, query, filterActive)
    }

    val uiState: StateFlow<DrawerUiState> = combine(
        repoState,
        dataState,
        localUiState,
    ) { repo, data, local ->
        buildUiState(repo, data, local)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DrawerUiState(),
    )

    init {
        viewModelScope.launch {
            voiceIntent.value = extras.resolveVoiceSearchIntent()
        }
        viewModelScope.launch {
            usageCounter.load()
        }
        viewModelScope.launch {
            appsRepository.allApps
                .map { apps -> apps.map { it.key } }
                .distinctUntilChanged()
                .collect { keys ->
                    installTimes.value = extras.loadInstallTimes(keys)
                }
        }
    }

    fun onEvent(event: DrawerEvent) {
        when (event) {
            is DrawerEvent.SelectTab -> selectedTab.value = event.tab

            DrawerEvent.CycleSort -> {
                val entries = DrawerSort.entries
                val current = uiState.value.sort
                val next = entries[(current.ordinal + 1) % entries.size]
                viewModelScope.launch { settingsRepository.setDrawerSort(next) }
            }

            DrawerEvent.CycleColumns -> {
                val options = Settings.GRID_COLUMN_OPTIONS
                val current = uiState.value.gridColumns
                val currentIndex = options.indexOf(current).coerceAtLeast(0)
                val next = options[(currentIndex + 1) % options.size]
                viewModelScope.launch { settingsRepository.setGridColumns(next) }
            }

            DrawerEvent.OpenHiddenSheet -> {
                menuLoadJob?.cancel()
                appMenu.value = null
                hiddenSheetOpen.value = true
            }

            DrawerEvent.DismissHiddenSheet -> {
                hiddenSheetOpen.value = false
            }

            is DrawerEvent.UnhideApp -> {
                viewModelScope.launch { settingsRepository.setAppHidden(event.appId, hidden = false) }
            }

            is DrawerEvent.LaunchApp -> {
                appMenu.value = null
                viewModelScope.launch {
                    val launched = appLauncher.launch(event.key, event.sourceBounds)
                    if (launched) {
                        usageCounter.recordLaunch(event.key)
                    }
                }
            }

            is DrawerEvent.OpenAppMenu -> openAppMenu(event)

            DrawerEvent.DismissAppMenu -> {
                menuLoadJob?.cancel()
                appMenu.value = null
            }

            is DrawerEvent.LaunchShortcut -> {
                appMenu.value = null
                viewModelScope.launch { shortcutsSource.start(event.shortcut) }
            }

            is DrawerEvent.OpenAppInfo -> {
                appMenu.value = null
                viewModelScope.launch { appLauncher.openAppInfo(event.key) }
            }

            is DrawerEvent.AddToHome -> {
                appMenu.value = null
                val current = uiState.value
                if (!current.canAddToHome) return
                viewModelScope.launch {
                    homeRepository.addToFirstFreeCell(event.key, current.gridColumns, current.gridRows)
                }
            }

            is DrawerEvent.UninstallOrDisable -> {
                appMenu.value = null
                viewModelScope.launch {
                    if (event.isSystemApp) {
                        appLauncher.openAppInfo(event.key)
                    } else {
                        appLauncher.uninstall(event.key)
                    }
                }
            }

            DrawerEvent.LaunchVoiceSearch -> {
                val intent = voiceIntent.value ?: return
                viewModelScope.launch { extras.launchVoiceSearch(intent) }
            }

            DrawerEvent.ActivateFilter -> {
                isFilterActive.value = true
            }

            is DrawerEvent.FilterQueryChanged -> {
                isFilterActive.value = true
                filterQuery = event.value
            }

            DrawerEvent.ClearFilter -> {
                filterQuery = ""
                isFilterActive.value = false
            }

            DrawerEvent.LaunchFirstFilteredApp -> {
                val first = uiState.value.apps.firstOrNull() ?: return
                appMenu.value = null
                filterQuery = ""
                isFilterActive.value = false
                viewModelScope.launch {
                    val launched = appLauncher.launch(first.key, null)
                    if (launched) usageCounter.recordLaunch(first.key)
                }
            }

            DrawerEvent.ResetOverlays -> {
                menuLoadJob?.cancel()
                appMenu.value = null
                hiddenSheetOpen.value = false
                filterQuery = ""
                isFilterActive.value = false
            }
        }
    }

    private fun openAppMenu(event: DrawerEvent.OpenAppMenu) {
        menuLoadJob?.cancel()
        appMenu.value = DrawerAppMenuState(entry = event.entry, anchor = event.anchor)
        menuLoadJob = viewModelScope.launch {
            val isSystem = extras.isSystemApp(event.entry.key)
            val shortcuts = shortcutsSource.shortcutsFor(event.entry.key)
            val icons = extras.loadShortcutIcons(event.entry.key, shortcuts.map { it.id })
                .mapValues { it.value.asImageBitmap() }
            val rows = shortcuts.map { DrawerShortcutRow(it, icons[it.id]) }
            val current = appMenu.value
            if (current != null && current.entry.key == event.entry.key) {
                appMenu.value = current.copy(shortcuts = rows, isSystemApp = isSystem)
            }
        }
    }

    private fun buildUiState(
        repo: RepoState,
        data: DataState,
        local: LocalUiState,
    ): DrawerUiState {
        val hiddenIds = repo.settings.hiddenApps
        val visibleApps = if (hiddenIds.isEmpty()) {
            repo.allApps
        } else {
            repo.allApps.filterNot { it.key.id in hiddenIds }
        }
        val hiddenApps = if (hiddenIds.isEmpty()) {
            emptyList()
        } else {
            repo.allApps.filter { it.key.id in hiddenIds }
        }

        val hasWorkProfile = visibleApps.any { it.isWork }
        val activeTab = if (hasWorkProfile) local.tab else DrawerTab.PERSONAL
        val filtered = if (!hasWorkProfile) {
            visibleApps
        } else {
            when (activeTab) {
                DrawerTab.PERSONAL -> visibleApps.filterNot { it.isWork }
                DrawerTab.WORK -> visibleApps.filter { it.isWork }
            }
        }

        // Turkish collation keeps Ç, Ğ, İ, Ö, Ş, Ü in their natural Turkish alphabet positions.
        // Türkçe sıralama Ç, Ğ, İ, Ö, Ş, Ü harflerini doğal Türkçe alfabe yerinde tutar.
        val collator = Collator.getInstance(TR_LOCALE).apply { strength = Collator.PRIMARY }
        fun alphaCompare(a: AppEntry, b: AppEntry): Int {
            val primary = collator.compare(a.label, b.label)
            return if (primary != 0) primary else a.key.id.compareTo(b.key.id)
        }

        val trimmedQuery = local.filterQuery.trim()
        val isFiltering = trimmedQuery.isNotEmpty()
        val sort = repo.settings.drawerSort
        val sorted = if (isFiltering) {
            filtered.mapNotNull { entry ->
                val score = AppMatcher.score(entry.label, trimmedQuery)
                if (score > 0) entry to score else null
            }.sortedWith(
                compareByDescending<Pair<AppEntry, Int>> { it.second }
                    .thenBy { it.first.label.length }
                    .thenComparator { a, b -> alphaCompare(a.first, b.first) },
            ).map { it.first }
        } else {
            when (sort) {
                DrawerSort.AZ -> filtered.sortedWith { a, b -> alphaCompare(a, b) }

                DrawerSort.FREQUENT -> filtered.sortedWith { a, b ->
                    val byCount = data.usage.count(b.key).compareTo(data.usage.count(a.key))
                    if (byCount != 0) return@sortedWith byCount
                    val byLast = data.usage.lastLaunchedAt(b.key).compareTo(data.usage.lastLaunchedAt(a.key))
                    if (byLast != 0) return@sortedWith byLast
                    alphaCompare(a, b)
                }

                DrawerSort.RECENT -> filtered.sortedWith { a, b ->
                    val byInstall = (data.installTimes[b.key.id] ?: 0L).compareTo(data.installTimes[a.key.id] ?: 0L)
                    if (byInstall != 0) byInstall else alphaCompare(a, b)
                }
            }
        }

        // Alphabet scrubber only applies to unfiltered A-Z order.
        // Harf kaydırıcı yalnızca süzülmemiş A-Z sırasında geçerlidir.
        val itemLetters: List<String>
        val letters: List<DrawerLetter>
        if (!isFiltering && sort == DrawerSort.AZ) {
            val itemLetterList = ArrayList<String>(sorted.size)
            val letterList = ArrayList<DrawerLetter>()
            val seen = HashSet<String>()
            sorted.forEachIndexed { index, entry ->
                val letter = sectionLetter(entry.label)
                itemLetterList.add(letter)
                if (seen.add(letter)) {
                    letterList.add(DrawerLetter(label = letter, firstItemIndex = index))
                }
            }
            itemLetters = itemLetterList
            letters = letterList
        } else {
            itemLetters = emptyList()
            letters = emptyList()
        }

        val frequentApps = if (!isFiltering && repo.settings.drawerFrequent) {
            data.usage.topFrequent(filtered, limit = FREQUENT_LIMIT)
        } else {
            emptyList()
        }

        // Newly installed (< 3 days) and never launched apps get a 10 dp vurgu dot.
        // Yeni kurulan (< 3 gün) ve hiç açılmamış uygulamalar 10 dp vurgu nokta alır.
        val nowMillis = System.currentTimeMillis()
        val newAppIds = HashSet<String>()
        for (entry in filtered) {
            val installTime = data.installTimes[entry.key.id] ?: continue
            val age = nowMillis - installTime
            if (age in 0L until NEW_APP_WINDOW_MS && !data.usage.hasBeenLaunched(entry.key)) {
                newAppIds.add(entry.key.id)
            }
        }

        // Single-page home: "Add to home" is offered only when unlocked and page 0 has at least one free cell.
        // Tek sayfa ana ekran: "Ana ekrana ekle" yalnız düzen kilitli değilse ve sayfa 0'da boş yer varsa görünür.
        val gridRows = repo.settings.gridRows
        val occupiedOnPageZero = repo.layout.page(0)
            .count { it.cell.x in 0 until repo.settings.gridColumns && it.cell.y in 0 until gridRows }
        val canAddToHome = !repo.settings.layoutLocked &&
            occupiedOnPageZero < repo.settings.gridColumns * gridRows

        return DrawerUiState(
            apps = sorted,
            frequentApps = frequentApps,
            newAppIds = newAppIds,
            hiddenApps = hiddenApps,
            hiddenSheetOpen = local.hiddenSheetOpen,
            sort = sort,
            letters = letters,
            itemLetters = itemLetters,
            hasWorkProfile = hasWorkProfile,
            selectedTab = activeTab,
            gridColumns = repo.settings.gridColumns,
            gridRows = gridRows,
            iconStyle = repo.settings.iconStyle,
            iconShape = repo.settings.iconShape,
            iconCornerPercent = repo.settings.iconCornerPercent,
            iconSize = repo.settings.iconSize,
            showLabels = repo.settings.labels != IconLabels.HIDE,
            badgedPackages = if (repo.settings.notificationDots) repo.activeNotificationPackages else emptySet(),
            canAddToHome = canAddToHome,
            voiceSearchAvailable = data.voiceIntent != null,
            appMenu = local.appMenu,
            filterQuery = local.filterQuery,
            isFilterActive = local.isFilterActive,
        )
    }

    private fun sectionLetter(label: String): String {
        val first = label.trim().firstOrNull() ?: return NON_LETTER_BUCKET
        return if (first.isLetter()) {
            first.toString().uppercase(TR_LOCALE)
        } else {
            NON_LETTER_BUCKET
        }
    }

    private companion object {
        val TR_LOCALE: Locale = Locale.forLanguageTag("tr")
        const val NON_LETTER_BUCKET = "#"
        const val FREQUENT_LIMIT = 4
        const val NEW_APP_WINDOW_MS = 3L * 24L * 60L * 60L * 1000L
    }
}
