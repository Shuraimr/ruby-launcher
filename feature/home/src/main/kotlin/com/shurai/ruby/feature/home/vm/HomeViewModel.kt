// HomeViewModel: combines layout, installed apps, settings, at-a-glance and live widget sources into UiState.
// Widget sources are subscribed ONLY while that widget sits on the home screen or the widget picker is open.
//
// HomeViewModel: yerleşim, kurulu uygulamalar, ayarlar, bir bakışta ve canlı widget kaynaklarını UiState'te birleştirir.
// Widget kaynakları YALNIZ o widget ana ekrandayken ya da widget seçici açıkken dinlenir.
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
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.platform.AppLauncher
import com.shurai.ruby.core.platform.LockActionBridge
import com.shurai.ruby.core.platform.ShortcutsSource
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.core.platform.widget.BatteryWidgetSource
import com.shurai.ruby.core.platform.widget.CalendarWidgetSource
import com.shurai.ruby.core.platform.widget.ClockWidgetSource
import com.shurai.ruby.core.platform.widget.ContactsWidgetSource
import com.shurai.ruby.core.platform.widget.MusicWidgetSource
import com.shurai.ruby.core.platform.widget.NotificationBridge
import com.shurai.ruby.core.platform.widget.QuickWidgetSource
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.home.platform.HomeAtAGlanceSource
import com.shurai.ruby.feature.home.platform.HomeSystemExtras
import com.shurai.ruby.feature.home.widget.AgendaAction
import com.shurai.ruby.feature.home.widget.AgendaWidgetState
import com.shurai.ruby.feature.home.widget.BatteryAction
import com.shurai.ruby.feature.home.widget.BatteryWidgetState
import com.shurai.ruby.feature.home.widget.ClockAction
import com.shurai.ruby.feature.home.widget.ClockWidgetState
import com.shurai.ruby.feature.home.widget.ContactsAction
import com.shurai.ruby.feature.home.widget.ContactsWidgetState
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicAction
import com.shurai.ruby.feature.home.widget.MusicWidgetState
import com.shurai.ruby.feature.home.widget.QuickAction
import com.shurai.ruby.feature.home.widget.QuickWidgetState
import com.shurai.ruby.feature.home.widget.toUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

/** Resolved item placed in a single-page home grid (1×1 app/folder or multi-cell widget). */
@Immutable
sealed interface HomeGridSlot {
    val placedItemId: Long
    val x: Int
    val y: Int
    val spanX: Int get() = 1
    val spanY: Int get() = 1

    @Immutable
    data class App(
        override val placedItemId: Long,
        val entry: AppEntry,
        override val x: Int = 0,
        override val y: Int = 0,
    ) : HomeGridSlot

    @Immutable
    data class Folder(
        override val placedItemId: Long,
        val name: String,
        val apps: List<AppEntry>,
        override val x: Int = 0,
        override val y: Int = 0,
    ) : HomeGridSlot

    @Immutable
    data class Widget(
        override val placedItemId: Long,
        val kind: WidgetKind,
        override val x: Int,
        override val y: Int,
        override val spanX: Int = kind.spanX,
        override val spanY: Int = kind.spanY,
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
data class WidgetMenuState(
    val placedItemId: Long,
    val kind: WidgetKind,
    val anchor: MenuAnchor,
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
    val gridRows: Int = HomeGrid.ROWS,
    val themedIcons: Boolean = true,
    val iconShape: IconShape = IconShape.CIRCLE,
    val iconSize: IconSize = IconSize.MEDIUM,
    val showLabels: Boolean = true,
    val layoutLocked: Boolean = false,
    val swipeUp: SwipeUpAction = SwipeUpAction.DRAWER,
    val swipeDown: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTap: DoubleTapAction = DoubleTapAction.NONE,
    val badgedPackages: Set<String> = emptySet(),
    val dockItems: List<HomeGridSlot.App> = emptyList(),
    val gridItems: List<HomeGridSlot> = emptyList(),
    val voiceSearchAvailable: Boolean = false,
    val showDefaultHomePrompt: Boolean = false,
    val appMenu: AppMenuState? = null,
    val widgetMenu: WidgetMenuState? = null,
    val emptyMenuPoint: MenuPoint? = null,
    val openFolder: OpenFolderState? = null,
    val widgetPickerOpen: Boolean = false,
    val noSpaceBannerVisible: Boolean = false,
    val newlyAddedWidgetId: Long? = null,
    val removingWidgetIds: Set<Long> = emptySet(),
) {
    val hasOverlay: Boolean
        get() = appMenu != null ||
            widgetMenu != null ||
            emptyMenuPoint != null ||
            openFolder != null ||
            widgetPickerOpen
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
    data class OpenWidgetMenu(
        val placedItemId: Long,
        val kind: WidgetKind,
        val anchor: MenuAnchor,
    ) : HomeEvent
    data object DismissWidgetMenu : HomeEvent
    data class ResizeWidget(val placedItemId: Long, val targetKind: WidgetKind) : HomeEvent
    data class RemoveWidget(val placedItemId: Long, val animate: Boolean) : HomeEvent
    data class LaunchShortcut(val shortcut: AppShortcut) : HomeEvent
    data class OpenAppInfo(val key: AppKey) : HomeEvent
    data class RemoveFromHome(val placedItemId: Long) : HomeEvent
    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : HomeEvent
    data class OpenEmptyMenu(val point: MenuPoint) : HomeEvent
    data object DismissEmptyMenu : HomeEvent
    data object OpenWidgetPicker : HomeEvent
    data object DismissWidgetPicker : HomeEvent
    data class AddWidget(val kind: WidgetKind) : HomeEvent
    data object OpenCalendar : HomeEvent
    data object OpenAlarms : HomeEvent
    data object LaunchVoiceSearch : HomeEvent
    data object ExpandNotifications : HomeEvent
    data object ExpandQuickSettings : HomeEvent
    data object LockScreen : HomeEvent
    data object DismissDefaultHomePrompt : HomeEvent
    data object RefreshSystemState : HomeEvent
    data object ResetOverlays : HomeEvent
    data object CalendarPermissionResult : HomeEvent
    data object ContactsPermissionResult : HomeEvent
    data class Music(val action: MusicAction) : HomeEvent
    data class Agenda(val action: AgendaAction) : HomeEvent
    data class Clock(val action: ClockAction) : HomeEvent
    data class Battery(val action: BatteryAction) : HomeEvent
    data class Quick(val action: QuickAction) : HomeEvent
    data class Contacts(val action: ContactsAction) : HomeEvent
}

private data class HomeOverlayState(
    val appMenu: AppMenuState? = null,
    val widgetMenu: WidgetMenuState? = null,
    val emptyMenuPoint: MenuPoint? = null,
    val openFolderId: Long? = null,
    val widgetPickerOpen: Boolean = false,
    val noSpaceBannerVisible: Boolean = false,
    val newlyAddedWidgetId: Long? = null,
    val removingWidgetIds: Set<Long> = emptySet(),
)

private data class HomeSystemFlags(
    val voiceIntent: Intent? = null,
    val isDefaultHome: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val homeRepository: HomeRepository,
    appsRepository: AppsRepository,
    private val settingsRepository: SettingsRepository,
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val systemActions: SystemActions,
    private val lockActionBridge: LockActionBridge,
    notificationBridge: NotificationBridge,
    private val atAGlanceSource: HomeAtAGlanceSource,
    private val extras: HomeSystemExtras,
    private val musicSource: MusicWidgetSource,
    private val calendarSource: CalendarWidgetSource,
    private val clockSource: ClockWidgetSource,
    private val batterySource: BatteryWidgetSource,
    private val quickSource: QuickWidgetSource,
    private val contactsSource: ContactsWidgetSource,
) : ViewModel() {

    private val overlays = MutableStateFlow(HomeOverlayState())
    private val systemFlags = MutableStateFlow(HomeSystemFlags())
    private var menuLoadJob: Job? = null
    private var noSpaceDismissJob: Job? = null
    private var knownWidgetIds: Set<Long>? = null
    private var expectAddedWidget: Boolean = false

    private data class HomeDataBundle(
        val layout: HomeLayout,
        val allApps: List<AppEntry>,
        val settings: Settings,
        val activeNotificationPackages: Set<String>,
    )

    private val dataState = combine(
        homeRepository.layout,
        appsRepository.allApps,
        settingsRepository.settings,
        notificationBridge.activePackages,
    ) { layout, allApps, settings, notifPackages ->
        HomeDataBundle(layout, allApps, settings, notifPackages)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dataState,
        atAGlanceSource.info,
        overlays,
        systemFlags,
    ) { bundle, atAGlance, overlay, flags ->
        buildUiState(
            layout = bundle.layout,
            allApps = bundle.allApps,
            settings = bundle.settings,
            activeNotificationPackages = bundle.activeNotificationPackages,
            atAGlance = atAGlance,
            overlay = overlay,
            flags = flags,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    private val activeKinds: Flow<Set<WidgetKind>> = combine(
        homeRepository.layout,
        overlays.map { it.widgetPickerOpen }.distinctUntilChanged(),
    ) { layout, pickerOpen ->
        if (pickerOpen) {
            WidgetKind.entries.toSet()
        } else {
            layout.page(0)
                .mapNotNull { (it.item as? HomeItem.Widget)?.kind }
                .toSet()
        }
    }.distinctUntilChanged()

    private val musicUiState: Flow<MusicWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.MUSIC in it || WidgetKind.MUSIC_COMPACT in it },
        source = musicSource.state,
        idleValue = MusicWidgetState(),
        mapper = { it.toUiState() },
    )

    private val agendaUiState: Flow<AgendaWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.AGENDA in it },
        source = calendarSource.state,
        idleValue = AgendaWidgetState(),
        mapper = { it.toUiState() },
    )

    private val clockUiState: Flow<ClockWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.CLOCK in it },
        source = clockSource.state,
        idleValue = ClockWidgetState(),
        mapper = { it.toUiState() },
    )

    private val batteryUiState: Flow<BatteryWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.BATTERY in it },
        source = batterySource.state,
        idleValue = BatteryWidgetState(),
        mapper = { it.toUiState() },
    )

    private val quickUiState: Flow<QuickWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.QUICK in it },
        source = quickSource.state,
        idleValue = QuickWidgetState(),
        mapper = { it.toUiState() },
    )

    private val contactsUiState: Flow<ContactsWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.CONTACTS in it },
        source = contactsSource.state,
        idleValue = ContactsWidgetState(),
        mapper = { it.toUiState() },
    )

    val widgetsState: StateFlow<HomeWidgetsUiState> = combine(
        combine(musicUiState, agendaUiState, clockUiState) { m, a, c -> Triple(m, a, c) },
        combine(batteryUiState, quickUiState, contactsUiState) { b, q, ct -> Triple(b, q, ct) },
    ) { (music, agenda, clock), (battery, quick, contacts) ->
        HomeWidgetsUiState(
            music = music,
            agenda = agenda,
            clock = clock,
            battery = battery,
            quick = quick,
            contacts = contacts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeWidgetsUiState(),
    )

    init {
        refreshSystemState()
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.LaunchApp -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch { appLauncher.launch(event.key, event.sourceBounds) }
            }

            is HomeEvent.OpenFolder -> {
                overlays.value = clearTransientOverlays().copy(openFolderId = event.folder.placedItemId)
            }

            HomeEvent.DismissFolder -> {
                overlays.value = overlays.value.copy(openFolderId = null)
            }

            is HomeEvent.OpenAppMenu -> openAppMenu(event)

            HomeEvent.DismissAppMenu -> {
                menuLoadJob?.cancel()
                overlays.value = overlays.value.copy(appMenu = null)
            }

            is HomeEvent.OpenWidgetMenu -> {
                if (uiState.value.layoutLocked) return
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(
                    widgetMenu = WidgetMenuState(
                        placedItemId = event.placedItemId,
                        kind = event.kind,
                        anchor = event.anchor,
                    ),
                )
            }

            HomeEvent.DismissWidgetMenu -> {
                overlays.value = overlays.value.copy(widgetMenu = null)
            }

            is HomeEvent.ResizeWidget -> {
                overlays.value = overlays.value.copy(widgetMenu = null)
                viewModelScope.launch {
                    val ok = homeRepository.resizeWidget(event.placedItemId, event.targetKind)
                    if (!ok) showNoSpaceBanner()
                }
            }

            is HomeEvent.RemoveWidget -> {
                overlays.value = overlays.value.copy(widgetMenu = null)
                viewModelScope.launch {
                    if (event.animate) {
                        overlays.value = overlays.value.copy(
                            removingWidgetIds = overlays.value.removingWidgetIds + event.placedItemId,
                        )
                        delay(WIDGET_ANIM_MS)
                    }
                    homeRepository.removeItem(event.placedItemId)
                    overlays.value = overlays.value.copy(
                        removingWidgetIds = overlays.value.removingWidgetIds - event.placedItemId,
                    )
                }
            }

            is HomeEvent.LaunchShortcut -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch { shortcutsSource.start(event.shortcut) }
            }

            is HomeEvent.OpenAppInfo -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch { appLauncher.openAppInfo(event.key) }
            }

            is HomeEvent.RemoveFromHome -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch { homeRepository.removeItem(event.placedItemId) }
            }

            is HomeEvent.UninstallOrDisable -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch {
                    if (event.isSystemApp) {
                        appLauncher.openAppInfo(event.key)
                    } else {
                        appLauncher.uninstall(event.key)
                    }
                }
            }

            is HomeEvent.OpenEmptyMenu -> {
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(emptyMenuPoint = event.point)
            }

            HomeEvent.DismissEmptyMenu -> {
                overlays.value = overlays.value.copy(emptyMenuPoint = null)
            }

            HomeEvent.OpenWidgetPicker -> {
                overlays.value = clearTransientOverlays().copy(
                    widgetPickerOpen = true,
                    noSpaceBannerVisible = false,
                )
            }

            HomeEvent.DismissWidgetPicker -> {
                overlays.value = overlays.value.copy(
                    widgetPickerOpen = false,
                    noSpaceBannerVisible = false,
                )
            }

            is HomeEvent.AddWidget -> {
                viewModelScope.launch {
                    expectAddedWidget = true
                    val added = homeRepository.addWidget(event.kind, page = 0)
                    if (added) {
                        overlays.value = overlays.value.copy(
                            widgetPickerOpen = false,
                            noSpaceBannerVisible = false,
                        )
                    } else {
                        expectAddedWidget = false
                        showNoSpaceBanner()
                    }
                }
            }

            HomeEvent.OpenCalendar -> viewModelScope.launch { extras.openCalendar() }
            HomeEvent.OpenAlarms -> viewModelScope.launch { extras.openAlarms() }
            HomeEvent.LaunchVoiceSearch -> {
                val intent = systemFlags.value.voiceIntent ?: return
                viewModelScope.launch { extras.launchVoiceSearch(intent) }
            }

            HomeEvent.ExpandNotifications -> viewModelScope.launch { systemActions.expandNotifications() }
            HomeEvent.ExpandQuickSettings -> viewModelScope.launch { systemActions.expandQuickSettings() }
            HomeEvent.LockScreen -> {
                // Service runs in-process and only invokes GLOBAL_ACTION_LOCK_SCREEN; silent no-op if disabled.
                // Servis aynı süreçte çalışır ve yalnız GLOBAL_ACTION_LOCK_SCREEN çağırır; kapalıysa sessizce geçer.
                lockActionBridge.lockScreen()
            }

            HomeEvent.DismissDefaultHomePrompt -> {
                viewModelScope.launch { settingsRepository.setDefaultHomePromptDismissed(true) }
            }

            HomeEvent.RefreshSystemState -> {
                refreshSystemState()
                musicSource.refresh()
                calendarSource.refresh()
                batterySource.refresh()
                quickSource.refresh()
                contactsSource.refresh()
            }

            HomeEvent.ResetOverlays -> {
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays()
            }

            HomeEvent.CalendarPermissionResult -> calendarSource.refresh()
            HomeEvent.ContactsPermissionResult -> contactsSource.refresh()

            is HomeEvent.Music -> handleMusicAction(event.action)
            is HomeEvent.Agenda -> handleAgendaAction(event.action)
            is HomeEvent.Clock -> handleClockAction(event.action)
            is HomeEvent.Battery -> handleBatteryAction(event.action)
            is HomeEvent.Quick -> handleQuickAction(event.action)
            is HomeEvent.Contacts -> handleContactsAction(event.action)
        }
    }

    private fun handleMusicAction(action: MusicAction) {
        viewModelScope.launch {
            when (action) {
                MusicAction.PlayPause -> musicSource.playPause()
                MusicAction.Next -> musicSource.next()
                MusicAction.Previous -> musicSource.previous()
                MusicAction.ToggleShuffle -> musicSource.toggleShuffle()
                MusicAction.ToggleLike -> musicSource.toggleLike()
                MusicAction.OpenSourceApp -> musicSource.openSourceApp()
                MusicAction.OpenOutputSwitcher -> musicSource.openOutputSwitcher()
                MusicAction.RequestPermission -> musicSource.openPermissionSettings()
            }
        }
    }

    private fun handleAgendaAction(action: AgendaAction) {
        viewModelScope.launch {
            when (action) {
                AgendaAction.RequestPermission -> Unit // Handled by Compose permission launcher.
                is AgendaAction.OpenDay -> calendarSource.openDay(action.dayStartMillis)
                is AgendaAction.OpenEvent -> calendarSource.openEvent(action.eventId)
                is AgendaAction.JoinMeeting -> calendarSource.openMeetingUrl(action.url)
            }
        }
    }

    private fun handleClockAction(action: ClockAction) {
        viewModelScope.launch {
            when (action) {
                ClockAction.OpenAlarms -> clockSource.openAlarms()
            }
        }
    }

    private fun handleBatteryAction(action: BatteryAction) {
        viewModelScope.launch {
            when (action) {
                BatteryAction.OpenBatterySettings -> batterySource.openBatterySettings()
            }
        }
    }

    private fun handleQuickAction(action: QuickAction) {
        viewModelScope.launch {
            when (action) {
                QuickAction.ToggleTorch -> quickSource.toggleTorch()
                QuickAction.OpenWifiPanel -> quickSource.openWifiPanel()
                QuickAction.OpenBluetoothSettings -> quickSource.openBluetoothSettings()
                QuickAction.ToggleDnd -> quickSource.toggleDnd()
            }
        }
    }

    private fun handleContactsAction(action: ContactsAction) {
        viewModelScope.launch {
            when (action) {
                ContactsAction.RequestPermission -> Unit // Handled by Compose permission launcher.
                is ContactsAction.Dial -> contactsSource.dial(action.phoneNumber)
                is ContactsAction.Sms -> contactsSource.sms(action.phoneNumber)
                is ContactsAction.OpenContact -> contactsSource.openContact(action.id, action.lookupKey)
                ContactsAction.OpenContactsApp -> contactsSource.openContactsApp()
            }
        }
    }

    private fun showNoSpaceBanner() {
        noSpaceDismissJob?.cancel()
        overlays.value = overlays.value.copy(noSpaceBannerVisible = true)
        noSpaceDismissJob = viewModelScope.launch {
            delay(NO_SPACE_BANNER_MS)
            overlays.value = overlays.value.copy(noSpaceBannerVisible = false)
        }
    }

    private fun clearTransientOverlays(): HomeOverlayState = HomeOverlayState(
        removingWidgetIds = overlays.value.removingWidgetIds,
    )

    private fun <S, U> observeWhenNeeded(
        needed: Flow<Boolean>,
        source: StateFlow<S>,
        idleValue: U,
        mapper: (S) -> U,
    ): Flow<U> = needed
        .distinctUntilChanged()
        .flatMapLatest { active ->
            if (active) {
                source.map(mapper).flowOn(Dispatchers.Default)
            } else {
                flowOf(idleValue)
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
        overlays.value = clearTransientOverlays().copy(appMenu = initial)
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
        activeNotificationPackages: Set<String>,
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
                HomeGridSlot.App(placedItemId = app.id, entry = entry, x = placed.cell.x, y = 0)
            }

        // Design rule: an app sitting in the dock is never repeated in the home grid.
        // Tasarım kuralı: dock'taki bir uygulama ana ekran ızgarasında tekrar gösterilmez.
        val dockKeys = dockItems.mapTo(HashSet()) { it.entry.key }

        val gridItems = ArrayList<HomeGridSlot>()
        var hasClockWidget = false
        val currentWidgetIds = HashSet<Long>()

        for (placed in layout.page(0)) {
            val x = placed.cell.x
            val y = placed.cell.y
            val sx = placed.item.spanX.coerceAtLeast(1)
            val sy = placed.item.spanY.coerceAtLeast(1)
            if (x < 0 || y < 0 || x + sx > settings.gridColumns || y + sy > settings.gridRows) {
                continue
            }
            when (val item = placed.item) {
                is HomeItem.App -> {
                    if (item.key in dockKeys) continue
                    val entry = appByKey[item.key] ?: continue
                    gridItems += HomeGridSlot.App(item.id, entry, x, y)
                }

                is HomeItem.Folder -> {
                    val folderApps = item.apps.mapNotNull { appByKey[it] }
                    if (folderApps.isEmpty()) continue
                    gridItems += HomeGridSlot.Folder(
                        placedItemId = item.id,
                        name = item.name,
                        apps = folderApps,
                        x = x,
                        y = y,
                    )
                }

                is HomeItem.Widget -> {
                    currentWidgetIds += item.id
                    if (item.kind == WidgetKind.CLOCK) hasClockWidget = true
                    gridItems += HomeGridSlot.Widget(
                        placedItemId = item.id,
                        kind = item.kind,
                        x = x,
                        y = y,
                        spanX = sx,
                        spanY = sy,
                    )
                }
            }
        }

        val previousWidgetIds = knownWidgetIds
        val newlyAddedId = if (expectAddedWidget && previousWidgetIds != null) {
            expectAddedWidget = false
            (currentWidgetIds - previousWidgetIds).firstOrNull()
        } else {
            overlay.newlyAddedWidgetId
        }
        knownWidgetIds = currentWidgetIds

        val openFolder = overlay.openFolderId?.let { id ->
            gridItems
                .filterIsInstance<HomeGridSlot.Folder>()
                .firstOrNull { it.placedItemId == id }
                ?.let { OpenFolderState(it.placedItemId, it.name, it.apps) }
        }

        return HomeUiState(
            atAGlance = atAGlance,
            // Hide at-a-glance when the Clock widget is on the home screen to avoid repeating date/alarm.
            // Saat widget'ı ana ekrandayken tarih/alarm tekrarını önlemek için bir bakışta başlığını gizle.
            glanceEnabled = settings.glanceEnabled && !hasClockWidget,
            gridColumns = settings.gridColumns,
            gridRows = settings.gridRows,
            themedIcons = settings.themedIcons,
            iconShape = settings.iconShape,
            iconSize = settings.iconSize,
            showLabels = settings.labels == IconLabels.SHOW,
            layoutLocked = settings.layoutLocked,
            swipeUp = settings.swipeUp,
            swipeDown = settings.swipeDown,
            doubleTap = settings.doubleTap,
            badgedPackages = if (settings.notificationDots) activeNotificationPackages else emptySet(),
            dockItems = dockItems,
            gridItems = gridItems,
            voiceSearchAvailable = flags.voiceIntent != null,
            showDefaultHomePrompt = false,
            appMenu = overlay.appMenu,
            widgetMenu = overlay.widgetMenu,
            emptyMenuPoint = overlay.emptyMenuPoint,
            openFolder = openFolder,
            widgetPickerOpen = overlay.widgetPickerOpen,
            noSpaceBannerVisible = overlay.noSpaceBannerVisible,
            newlyAddedWidgetId = newlyAddedId,
            removingWidgetIds = overlay.removingWidgetIds,
        )
    }

    private companion object {
        const val MAX_DOCK_ITEMS = 5
        const val WIDGET_ANIM_MS = 200L
        const val NO_SPACE_BANNER_MS = 2_800L
    }
}
