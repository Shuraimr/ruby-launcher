// DrawerViewModel: sorts visible apps with Turkish collation, builds the alphabet scrubber index and handles drawer actions.
// DrawerViewModel: görünür uygulamaları Türkçe sırayla dizer, harf kaydırıcı dizinini kurar ve çekmece eylemlerini yönetir.
package com.shurai.ruby.feature.drawer.vm

import android.content.Intent
import android.graphics.Rect
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.feature.drawer.platform.DrawerSystemExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
    val letters: List<DrawerLetter> = emptyList(),
    val itemLetters: List<String> = emptyList(),
    val hasWorkProfile: Boolean = false,
    val selectedTab: DrawerTab = DrawerTab.PERSONAL,
    val gridColumns: Int = 4,
    val themedIcons: Boolean = true,
    val canAddToHome: Boolean = true,
    val voiceSearchAvailable: Boolean = false,
    val appMenu: DrawerAppMenuState? = null,
)

sealed interface DrawerEvent {
    data class SelectTab(val tab: DrawerTab) : DrawerEvent
    data class LaunchApp(val key: AppKey, val sourceBounds: Rect? = null) : DrawerEvent
    data class OpenAppMenu(val entry: AppEntry, val anchor: DrawerMenuAnchor) : DrawerEvent
    data object DismissAppMenu : DrawerEvent
    data class LaunchShortcut(val shortcut: AppShortcut) : DrawerEvent
    data class OpenAppInfo(val key: AppKey) : DrawerEvent
    data class AddToHome(val key: AppKey) : DrawerEvent
    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : DrawerEvent
    data object LaunchVoiceSearch : DrawerEvent
    data object ResetOverlays : DrawerEvent
}

class DrawerViewModel(
    appsRepository: AppsRepository,
    private val homeRepository: HomeRepository,
    settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val extras: DrawerSystemExtras,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(DrawerTab.PERSONAL)
    private val appMenu = MutableStateFlow<DrawerAppMenuState?>(null)
    private val voiceIntent = MutableStateFlow<Intent?>(null)
    private var menuLoadJob: Job? = null

    private val repoState = combine(
        appsRepository.visibleApps,
        homeRepository.layout,
        settingsRepository.settings,
    ) { apps, layout, settings ->
        Triple(apps, layout, settings)
    }

    val uiState: StateFlow<DrawerUiState> = combine(
        repoState,
        selectedTab,
        appMenu,
        voiceIntent,
    ) { (visibleApps, layout, settings), tab, menu, voice ->
        buildUiState(visibleApps, layout, settings, tab, menu, voice)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DrawerUiState(),
    )

    init {
        viewModelScope.launch {
            voiceIntent.value = extras.resolveVoiceSearchIntent()
        }
    }

    fun onEvent(event: DrawerEvent) {
        when (event) {
            is DrawerEvent.SelectTab -> selectedTab.value = event.tab

            is DrawerEvent.LaunchApp -> {
                appMenu.value = null
                viewModelScope.launch { appLauncher.launch(event.key, event.sourceBounds) }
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
                    homeRepository.addToFirstFreeCell(event.key, current.gridColumns)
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

            DrawerEvent.ResetOverlays -> {
                menuLoadJob?.cancel()
                appMenu.value = null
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
            val rows = shortcuts.map { DrawerShortcutRow(it, icons[it.id]) }
            val current = appMenu.value
            if (current != null && current.entry.key == event.entry.key) {
                appMenu.value = current.copy(shortcuts = rows, isSystemApp = isSystem)
            }
        }
    }

    private fun buildUiState(
        visibleApps: List<AppEntry>,
        layout: HomeLayout,
        settings: Settings,
        tab: DrawerTab,
        menu: DrawerAppMenuState?,
        voice: Intent?,
    ): DrawerUiState {
        val hasWorkProfile = visibleApps.any { it.isWork }
        val activeTab = if (hasWorkProfile) tab else DrawerTab.PERSONAL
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
        val sorted = filtered.sortedWith(
            Comparator { a, b ->
                val primary = collator.compare(a.label, b.label)
                if (primary != 0) primary else a.key.id.compareTo(b.key.id)
            },
        )

        val itemLetters = ArrayList<String>(sorted.size)
        val letters = ArrayList<DrawerLetter>()
        val seen = HashSet<String>()
        sorted.forEachIndexed { index, entry ->
            val letter = sectionLetter(entry.label)
            itemLetters.add(letter)
            if (seen.add(letter)) {
                letters.add(DrawerLetter(label = letter, firstItemIndex = index))
            }
        }

        // Single-page home: "Add to home" is only offered when page 0 has at least one free cell.
        // Tek sayfa ana ekran: "Ana ekrana ekle" yalnızca sayfa 0'da en az bir boş hücre varsa görünür.
        val occupiedOnPageZero = layout.page(0)
            .count { it.cell.x in 0 until settings.gridColumns && it.cell.y in 0 until HomeGrid.ROWS }
        val canAddToHome = occupiedOnPageZero < settings.gridColumns * HomeGrid.ROWS

        return DrawerUiState(
            apps = sorted,
            letters = letters,
            itemLetters = itemLetters,
            hasWorkProfile = hasWorkProfile,
            selectedTab = activeTab,
            gridColumns = settings.gridColumns,
            themedIcons = settings.themedIcons,
            canAddToHome = canAddToHome,
            voiceSearchAvailable = voice != null,
            appMenu = menu,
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
    }
}
