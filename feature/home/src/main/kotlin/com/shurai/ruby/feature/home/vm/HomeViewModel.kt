// HomeViewModel: combines layout, installed apps, settings and at-a-glance state into a single UiState.
// HomeViewModel: yerleşim, kurulu uygulamalar, ayarlar ve bir bakışta bilgisini tek UiState'te birleştirir.
package com.shurai.ruby.feature.home.vm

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
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.home.platform.HomeAtAGlanceSource
import com.shurai.ruby.feature.home.platform.HomeSystemExtras
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Screen-space anchor rectangle in root pixels, kept UI-toolkit-neutral inside UiState. */
@Immutable
data class MenuAnchor(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Screen-space point in root pixels for the empty-space context menu. */
@Immutable
data class MenuPoint(val x: Float, val y: Float)

/** One shortcut row inside the app long-press menu. */
@Immutable
data class ShortcutRow(
    val shortcut: AppShortcut,
    val icon: ImageBitmap? = null,
)

/** Resolved item placed in a single-page home cell. */
@Immutable
sealed interface HomeGridSlot {
    val placedItemId: Long

    @Immutable
    data class App(
        override val placedItemId: Long,
        val entry: AppEntry,
    ) : HomeGridSlot

    @Immutable
    data class Folder(
        override val placedItemId: Long,
        val name: String,
        val apps: List<AppEntry>,
    ) : HomeGridSlot
}

@Immutable
data class AppMenuState(
    val placedItemId: Long,
    val entry: AppEntry,
    val isDock: Boolean,
    val anchor: MenuAnchor,
    val shortcuts: List<ShortcutRow> = emptyList(),
    val isSystemApp: Boolean = false,
)

@Immutable
data class OpenFolderState(
    val placedItemId: Long,
    val name: String,
    val apps: List<AppEntry>,
)

@Immutable
data class HomeUiState(
    val atAGlance: AtAGlanceInfo = AtAGlanceInfo(),
    val glanceEnabled: Boolean = true,
    val gridColumns: Int = 4,
    val themedIcons: Boolean = true,
    val dockItems: List<HomeGridSlot.App> = emptyList(),
    val gridSlots: Map<Pair<Int, Int>, HomeGridSlot> = emptyMap(),
    val voiceSearchAvailable: Boolean = false,
    val showDefaultHomePrompt: Boolean = false,
    val appMenu: AppMenuState? = null,
    val emptyMenuPoint: MenuPoint? = null,
    val openFolder: OpenFolderState? = null,
) {
    val hasOverlay: Boolean
        get() = appMenu != null || emptyMenuPoint != null || openFolder != null
}

sealed interface HomeEvent {
    data class LaunchApp(val key: AppKey, val sourceBounds: Rect? = null) : HomeEvent
    data class OpenFolder(val folder: HomeGridSlot.Folder) : HomeEvent
    data object DismissFolder : HomeEvent
    data class OpenAppMenu(
        val placedItemId: Long,
        val entry: AppEntry,
        val isDock: Boolean,
        val anchor: MenuAnchor,
    ) : HomeEvent
    data object DismissAppMenu : HomeEvent
    data class LaunchShortcut(val shortcut: AppShortcut) : HomeEvent
    data class OpenAppInfo(val key: AppKey) : HomeEvent
    data class RemoveFromHome(val placedItemId: Long) : HomeEvent
    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : HomeEvent
    data class OpenEmptyMenu(val point: MenuPoint) : HomeEvent
    data object DismissEmptyMenu : HomeEvent
    data object OpenCalendar : HomeEvent
    data object OpenAlarms : HomeEvent
    data object LaunchVoiceSearch : HomeEvent
    data object ExpandNotifications : HomeEvent
    data object DismissDefaultHomePrompt : HomeEvent
    data object RefreshSystemState : HomeEvent
    data object ResetOverlays : HomeEvent
}

private data class HomeOverlayState(
    val appMenu: AppMenuState? = null,
    val emptyMenuPoint: MenuPoint? = null,
    val openFolderId: Long? = null,
)

private data class HomeSystemFlags(
    val voiceIntent: Intent? = null,
    val isDefaultHome: Boolean = true,
)

class HomeViewModel(
    private val homeRepository: HomeRepository,
    appsRepository: AppsRepository,
    private val settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val systemActions: SystemActions,
    private val atAGlanceSource: HomeAtAGlanceSource,
    private val extras: HomeSystemExtras,
) : ViewModel() {

    private val overlays = MutableStateFlow(HomeOverlayState())
    private val systemFlags = MutableStateFlow(HomeSystemFlags())
    private var menuLoadJob: Job? = null

    private val dataState = combine(
        homeRepository.layout,
        appsRepository.allApps,
        settingsRepository.settings,
    ) { layout, allApps, settings ->
        Triple(layout, allApps, settings)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dataState,
        atAGlanceSource.info,
        overlays,
        systemFlags,
    ) { (layout, allApps, settings), atAGlance, overlay, flags ->
        buildUiState(layout, allApps, settings, atAGlance, overlay, flags)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        refreshSystemState()
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.LaunchApp -> {
                overlays.value = HomeOverlayState()
                viewModelScope.launch { appLauncher.launch(event.key, event.sourceBounds) }
            }

            is HomeEvent.OpenFolder -> {
                overlays.value = HomeOverlayState(openFolderId = event.folder.placedItemId)
            }

            HomeEvent.DismissFolder -> {
                overlays.value = overlays.value.copy(openFolderId = null)
            }

            is HomeEvent.OpenAppMenu -> openAppMenu(event)

            HomeEvent.DismissAppMenu -> {
                menuLoadJob?.cancel()
                overlays.value = overlays.value.copy(appMenu = null)
            }

            is HomeEvent.LaunchShortcut -> {
                overlays.value = HomeOverlayState()
                viewModelScope.launch { shortcutsSource.start(event.shortcut) }
            }

            is HomeEvent.OpenAppInfo -> {
                overlays.value = HomeOverlayState()
                viewModelScope.launch { appLauncher.openAppInfo(event.key) }
            }

            is HomeEvent.RemoveFromHome -> {
                overlays.value = HomeOverlayState()
                viewModelScope.launch { homeRepository.remove(event.placedItemId) }
            }

            is HomeEvent.UninstallOrDisable -> {
                overlays.value = HomeOverlayState()
                viewModelScope.launch {
                    if (event.isSystemApp) {
                        // System apps cannot be uninstalled; send the user to App info to disable.
                        // Sistem uygulamaları kaldırılamaz; devre dışı bırakmak için Uygulama bilgisine git.
                        appLauncher.openAppInfo(event.key)
                    } else {
                        appLauncher.uninstall(event.key)
                    }
                }
            }

            is HomeEvent.OpenEmptyMenu -> {
                menuLoadJob?.cancel()
                overlays.value = HomeOverlayState(emptyMenuPoint = event.point)
            }

            HomeEvent.DismissEmptyMenu -> {
                overlays.value = overlays.value.copy(emptyMenuPoint = null)
            }

            HomeEvent.OpenCalendar -> viewModelScope.launch { extras.openCalendar() }
            HomeEvent.OpenAlarms -> viewModelScope.launch { extras.openAlarms() }
            HomeEvent.LaunchVoiceSearch -> {
                val intent = systemFlags.value.voiceIntent ?: return
                viewModelScope.launch { extras.launchVoiceSearch(intent) }
            }

            HomeEvent.ExpandNotifications -> viewModelScope.launch { systemActions.expandNotifications() }

            HomeEvent.DismissDefaultHomePrompt -> {
                viewModelScope.launch { settingsRepository.setDefaultHomePromptDismissed(true) }
            }

            HomeEvent.RefreshSystemState -> refreshSystemState()

            HomeEvent.ResetOverlays -> {
                menuLoadJob?.cancel()
                overlays.value = HomeOverlayState()
            }
        }
    }

    private fun openAppMenu(event: HomeEvent.OpenAppMenu) {
        menuLoadJob?.cancel()
        val initial = AppMenuState(
            placedItemId = event.placedItemId,
            entry = event.entry,
            isDock = event.isDock,
            anchor = event.anchor,
        )
        overlays.value = HomeOverlayState(appMenu = initial)
        menuLoadJob = viewModelScope.launch {
            val isSystem = extras.isSystemApp(event.entry.key)
            val shortcuts = shortcutsSource.shortcutsFor(event.entry.key)
            val icons = extras.loadShortcutIcons(event.entry.key, shortcuts.map { it.id })
            val rows = shortcuts.map { ShortcutRow(it, icons[it.id]) }
            val current = overlays.value.appMenu
            if (current != null && current.placedItemId == event.placedItemId && current.entry.key == event.entry.key) {
                overlays.value = overlays.value.copy(
                    appMenu = current.copy(shortcuts = rows, isSystemApp = isSystem),
                )
            }
        }
    }

    private fun refreshSystemState() {
        viewModelScope.launch {
            val voiceIntent = extras.resolveVoiceSearchIntent()
            val isDefault = systemActions.isDefaultHome()
            systemFlags.value = HomeSystemFlags(voiceIntent = voiceIntent, isDefaultHome = isDefault)
        }
    }

    private fun buildUiState(
        layout: HomeLayout,
        allApps: List<AppEntry>,
        settings: Settings,
        atAGlance: AtAGlanceInfo,
        overlay: HomeOverlayState,
        flags: HomeSystemFlags,
    ): HomeUiState {
        val appByKey = allApps.associateBy { it.key }

        val dockItems = layout.dock
            .sortedBy { it.cell.x }
            .take(MAX_DOCK_ITEMS)
            .mapNotNull { placed ->
                val app = placed.item as? HomeItem.App ?: return@mapNotNull null
                val entry = appByKey[app.key] ?: return@mapNotNull null
                HomeGridSlot.App(placedItemId = app.id, entry = entry)
            }

        // Design rule: an app sitting in the dock is never repeated in the home grid.
        // Tasarım kuralı: dock'taki bir uygulama ana ekran ızgarasında tekrar gösterilmez.
        val dockKeys = dockItems.mapTo(HashSet()) { it.entry.key }

        val gridSlots = LinkedHashMap<Pair<Int, Int>, HomeGridSlot>()
        for (placed in layout.page(0)) {
            if (placed.cell.x !in 0 until settings.gridColumns || placed.cell.y !in 0 until HomeGrid.ROWS) {
                continue
            }
            when (val item = placed.item) {
                is HomeItem.App -> {
                    if (item.key in dockKeys) continue
                    val entry = appByKey[item.key] ?: continue
                    gridSlots[placed.cell.x to placed.cell.y] = HomeGridSlot.App(item.id, entry)
                }

                is HomeItem.Folder -> {
                    val folderApps = item.apps.mapNotNull { appByKey[it] }
                    if (folderApps.isEmpty()) continue
                    gridSlots[placed.cell.x to placed.cell.y] = HomeGridSlot.Folder(
                        placedItemId = item.id,
                        name = item.name,
                        apps = folderApps,
                    )
                }
            }
        }

        val openFolder = overlay.openFolderId?.let { id ->
            gridSlots.values
                .filterIsInstance<HomeGridSlot.Folder>()
                .firstOrNull { it.placedItemId == id }
                ?.let { OpenFolderState(it.placedItemId, it.name, it.apps) }
        }

        return HomeUiState(
            atAGlance = atAGlance,
            glanceEnabled = settings.glanceEnabled,
            gridColumns = settings.gridColumns,
            themedIcons = settings.themedIcons,
            dockItems = dockItems,
            gridSlots = gridSlots,
            voiceSearchAvailable = flags.voiceIntent != null,
            // No card on the home screen: RUBY is tried like an app, and Settings already has
            // a "Default home" row for when the user wants it.
            // Ana ekranda kart yok: RUBY uygulama gibi deneniyor; isteyen için Ayarlar'da zaten
            // "Varsayılan ana ekran" satırı var.
            showDefaultHomePrompt = false,
            appMenu = overlay.appMenu,
            emptyMenuPoint = overlay.emptyMenuPoint,
            openFolder = openFolder,
        )
    }

    private companion object {
        const val MAX_DOCK_ITEMS = 5
    }
}
