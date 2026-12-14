// HomeViewModel: combines layout, installed apps, settings, at-a-glance and live widget sources into UiState.
// Widget sources are subscribed ONLY while that widget sits on the home screen or the widget picker is open.
//
// HomeViewModel: yerleşim, kurulu uygulamalar, ayarlar, bir bakışta ve canlı widget kaynaklarını UiState'te birleştirir.
// Widget kaynakları YALNIZ o widget ana ekrandayken ya da widget seçici açıkken dinlenir.
package com.shurai.ruby.feature.home.vm

import android.graphics.Rect
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.data.UsageCounter
import com.shurai.ruby.core.data.UsageSnapshot
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.NoteWidgetOptions
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.toOptionsMap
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
import com.shurai.ruby.core.platform.widget.PhotoWidgetSource
import com.shurai.ruby.core.platform.widget.QuickWidgetSource
import com.shurai.ruby.core.platform.widget.StorageWidgetSource
import com.shurai.ruby.core.platform.widget.TimerWidgetSource
import com.shurai.ruby.core.platform.widget.WeatherWidgetSource
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.home.platform.HomeAtAGlanceSource
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.designsystem.theme.WallpaperColorMatcher
import com.shurai.ruby.core.model.FocusTimerPhase
import com.shurai.ruby.core.platform.AppSystemExtras
import com.shurai.ruby.feature.home.widget.AgendaAction
import com.shurai.ruby.feature.home.widget.AgendaWidgetState
import com.shurai.ruby.feature.home.widget.BatteryAction
import com.shurai.ruby.feature.home.widget.BatteryWidgetState
import com.shurai.ruby.feature.home.widget.CalendarMonthWidgetState
import com.shurai.ruby.feature.home.widget.ClockAction
import com.shurai.ruby.feature.home.widget.ClockWidgetState
import com.shurai.ruby.feature.home.widget.ContactsAction
import com.shurai.ruby.feature.home.widget.ContactsWidgetState
import com.shurai.ruby.feature.home.widget.GlanceAction
import com.shurai.ruby.feature.home.widget.GlanceWidgetState
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicAction
import com.shurai.ruby.feature.home.widget.MusicWidgetState
import com.shurai.ruby.feature.home.widget.NoteAction
import com.shurai.ruby.feature.home.widget.PhotoAction
import com.shurai.ruby.feature.home.widget.PhotoWidgetState
import com.shurai.ruby.feature.home.widget.QuickAction
import com.shurai.ruby.feature.home.widget.QuickWidgetState
import com.shurai.ruby.feature.home.widget.StorageAction
import com.shurai.ruby.feature.home.widget.StorageWidgetState
import com.shurai.ruby.feature.home.widget.TimerAction
import com.shurai.ruby.feature.home.widget.TimerWidgetState
import com.shurai.ruby.feature.home.widget.WeatherAction
import com.shurai.ruby.feature.home.widget.WeatherWidgetState
import com.shurai.ruby.feature.home.widget.toGlanceWidgetState
import com.shurai.ruby.feature.home.widget.toMonthUiState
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
        override val spanX: Int = 1,
        override val spanY: Int = 1,
    ) : HomeGridSlot

    @Immutable
    data class Widget(
        override val placedItemId: Long,
        val kind: WidgetKind,
        override val x: Int,
        override val y: Int,
        override val spanX: Int = kind.spanX,
        override val spanY: Int = kind.spanY,
        val options: Map<String, String> = emptyMap(),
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
    val fromFolderId: Long? = null,
)

@Immutable
data class FolderMenuState(
    val placedItemId: Long,
    val name: String,
    val spanX: Int,
    val spanY: Int,
    val anchor: MenuAnchor,
)

@Immutable
data class OpenFolderState(
    val placedItemId: Long,
    val name: String,
    val apps: List<AppEntry>,
    val anchor: MenuAnchor? = null,
    val startEditing: Boolean = false,
)

@Immutable
data class NoteEditorState(
    val placedItemId: Long,
    val text: String,
)

@Immutable
data class HomeUiState(
    val atAGlance: AtAGlanceInfo = AtAGlanceInfo(),
    val glanceEnabled: Boolean = false,
    val gridColumns: Int = 4,
    val gridRows: Int = HomeGrid.ROWS,
    val iconStyle: IconStyle = IconStyle.DEPTH,
    val iconShape: IconShape = IconShape.ROUNDED,
    val iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    val iconSize: IconSize = IconSize.MEDIUM,
    val showLabels: Boolean = true,
    val layoutLocked: Boolean = false,
    val swipeUp: SwipeUpAction = SwipeUpAction.DRAWER,
    val swipeDown: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTap: DoubleTapAction = DoubleTapAction.NONE,
    val badgedPackages: Set<String> = emptySet(),
    val dockItems: List<HomeGridSlot.App> = emptyList(),
    val gridItems: List<HomeGridSlot> = emptyList(),
    val pages: List<List<HomeGridSlot>> = if (gridItems.isNotEmpty()) listOf(gridItems) else listOf(emptyList()),
    val initialPage: Int = 0,
    val showDefaultHomePrompt: Boolean = false,
    val editMode: Boolean = false,
    val selectedItemIds: Set<Long> = emptySet(),
    val recentAppsOpen: Boolean = false,
    val recentApps: List<AppEntry> = emptyList(),
    val appMenu: AppMenuState? = null,
    /** Widget currently showing the in-place G1 edit frame / resize handle. / Yerinde G1 düzenleme çerçevesi açık widget. */
    val editingWidgetId: Long? = null,
    /** Widget whose G4 settings bottom sheet is currently open. / G4 ayar alt sayfası açık widget. */
    val widgetSettingsId: Long? = null,
    /** Most vibrant ARGB color extracted from the current wallpaper (task 09), used by Clock's "From wallpaper" color mode. / Duvar kâğıdından çıkarılan en canlı ARGB renk. */
    val wallpaperVibrantArgb: Int? = null,
    val folderMenu: FolderMenuState? = null,
    val openFolder: OpenFolderState? = null,
    val folderAddPickerForId: Long? = null,
    val folderAddCandidates: List<AppEntry> = emptyList(),
    val widgetPickerOpen: Boolean = false,
    /** H5 weather internet notice bottom sheet visibility. / H5 hava internet bildirimi görünürlüğü. */
    val weatherNetworkNoticeOpen: Boolean = false,
    /** Active Note widget editor bottom sheet state (H3). / Açık Not widget düzenleyici durumu (H3). */
    val editingNote: NoteEditorState? = null,
    /** Monotonic trigger asking HomeScreen to launch ACCESS_COARSE_LOCATION after H5 consent. */
    val locationPermissionRequestSignal: Int = 0,
    /** Monotonic trigger asking HomeScreen to launch POST_NOTIFICATIONS when starting Timer. */
    val notificationPermissionRequestSignal: Int = 0,
    val noSpaceBannerVisible: Boolean = false,
    val lockedBannerVisible: Boolean = false,
    val newlyAddedWidgetId: Long? = null,
    val removingWidgetIds: Set<Long> = emptySet(),
) {
    /** True when a modal overlay blocks page swipes and widget interactions. / Sayfa kaydırmayı ve widget etkileşimini kapatan katman açıkken true. */
    val hasBlockingOverlay: Boolean
        get() = appMenu != null ||
            editingWidgetId != null ||
            widgetSettingsId != null ||
            folderMenu != null ||
            openFolder != null ||
            folderAddPickerForId != null ||
            recentAppsOpen ||
            widgetPickerOpen ||
            weatherNetworkNoticeOpen ||
            editingNote != null

    val hasOverlay: Boolean
        get() = editMode || hasBlockingOverlay
}

sealed interface HomeEvent {
    data class LaunchApp(val key: AppKey, val sourceBounds: Rect? = null) : HomeEvent
    data class OpenFolder(
        val folder: HomeGridSlot.Folder,
        val anchor: MenuAnchor? = null,
        val startEditing: Boolean = false,
    ) : HomeEvent
    data object DismissFolder : HomeEvent
    data class OpenFolderAddPicker(val folderTileId: Long) : HomeEvent
    data object DismissFolderAddPicker : HomeEvent
    data class PickAppForFolder(val folderTileId: Long, val appKey: AppKey) : HomeEvent
    data class OpenFolderMenu(val folder: HomeGridSlot.Folder, val anchor: MenuAnchor) : HomeEvent
    data object DismissFolderMenu : HomeEvent
    data class RenameFolder(val folderTileId: Long, val newName: String) : HomeEvent
    data class ResizeFolder(val folderTileId: Long, val spanX: Int, val spanY: Int) : HomeEvent
    data class OpenAppMenu(
        val placedItemId: Long,
        val entry: AppEntry,
        val isDock: Boolean,
        val anchor: MenuAnchor,
        val fromFolderId: Long? = null,
    ) : HomeEvent
    data object DismissAppMenu : HomeEvent
    data class EnterWidgetEdit(val placedItemId: Long) : HomeEvent
    data object DismissWidgetEdit : HomeEvent
    data class OpenWidgetSettings(val placedItemId: Long) : HomeEvent
    data object DismissWidgetSettings : HomeEvent
    data class UpdateWidgetOptions(val placedItemId: Long, val options: Map<String, String>) : HomeEvent
    data class ResizeWidget(val placedItemId: Long, val targetKind: WidgetKind) : HomeEvent
    data class ResizeWidgetSpan(
        val placedItemId: Long,
        val targetKind: WidgetKind,
        val spanX: Int,
        val spanY: Int,
        val allowRelocateOrigin: Boolean = true,
        val keepEditing: Boolean = false,
    ) : HomeEvent
    data class RemoveWidget(val placedItemId: Long, val animate: Boolean) : HomeEvent
    data class LaunchShortcut(val shortcut: AppShortcut) : HomeEvent
    data class OpenAppInfo(val key: AppKey) : HomeEvent
    data class RemoveFromHome(val placedItemId: Long) : HomeEvent
    data class MoveItemWithReflow(
        val placedItemId: Long,
        val targetCell: HomeCell,
        val reflowMoves: Map<Long, HomeCell>,
    ) : HomeEvent
    data class AddExternalAppAt(
        val key: AppKey,
        val targetCell: HomeCell,
        val reflowMoves: Map<Long, HomeCell>,
    ) : HomeEvent
    data class CreateFolder(
        val targetItemId: Long,
        val draggedItemId: Long?,
        val draggedApp: AppKey,
        val fromFolderId: Long? = null,
    ) : HomeEvent
    data class AddAppToFolder(
        val folderTileId: Long,
        val draggedItemId: Long?,
        val draggedApp: AppKey,
        val fromFolderId: Long? = null,
    ) : HomeEvent
    data class RemoveAppFromFolder(
        val folderTileId: Long,
        val appKey: AppKey,
        val targetCell: HomeCell? = null,
        val reflowMoves: Map<Long, HomeCell> = emptyMap(),
    ) : HomeEvent
    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : HomeEvent
    data object EnterEditMode : HomeEvent

    /** Turns off the layout lock from the "layout locked" banner. / "Düzen kilitli" uyarısından kilidi açar. */
    data object UnlockLayout : HomeEvent
    data object ExitEditMode : HomeEvent
    data class ToggleEditSelection(val placedItemId: Long) : HomeEvent
    data object RemoveSelectedItems : HomeEvent
    data object OpenRecentApps : HomeEvent
    data object DismissRecentApps : HomeEvent
    data object OpenWidgetPicker : HomeEvent
    data object DismissWidgetPicker : HomeEvent
    data class AddWidget(val kind: WidgetKind, val page: Int = 0) : HomeEvent
    data object OpenCalendar : HomeEvent
    data object OpenAlarms : HomeEvent
    data object ExpandNotifications : HomeEvent
    data object ExpandQuickSettings : HomeEvent
    data object LockScreen : HomeEvent
    data object DismissDefaultHomePrompt : HomeEvent
    data object RefreshSystemState : HomeEvent
    data object ResetOverlays : HomeEvent
    data object CalendarPermissionResult : HomeEvent
    data object ContactsPermissionResult : HomeEvent
    data object LocationPermissionResult : HomeEvent
    data class EnableGlanceWeather(val placedItemId: Long, val options: Map<String, String>) : HomeEvent
    data object ConfirmWeatherNotice : HomeEvent
    data object DismissWeatherNotice : HomeEvent
    data class ImportPhotos(val uris: List<Uri>) : HomeEvent
    data object DismissNoteEditor : HomeEvent
    data class SaveNoteText(val placedItemId: Long, val text: String) : HomeEvent
    data class SetTimerDuration(val minutes: Int) : HomeEvent
    data class Glance(val action: GlanceAction) : HomeEvent
    data class Music(val action: MusicAction) : HomeEvent
    data class Agenda(val action: AgendaAction) : HomeEvent
    data class Clock(val action: ClockAction) : HomeEvent
    data class Weather(val action: WeatherAction) : HomeEvent
    data class Photo(val action: PhotoAction) : HomeEvent
    data class Battery(val action: BatteryAction) : HomeEvent
    data class Note(val action: NoteAction) : HomeEvent
    data class Timer(val action: TimerAction) : HomeEvent
    data class Storage(val action: StorageAction) : HomeEvent
    data class Quick(val action: QuickAction) : HomeEvent
    data class Contacts(val action: ContactsAction) : HomeEvent
}

private sealed interface PendingWeatherConsent {
    data class AddWeatherWidget(val page: Int) : PendingWeatherConsent
    data class EnableGlanceWeather(val placedItemId: Long, val options: Map<String, String>) : PendingWeatherConsent
    data object EnableExistingWeather : PendingWeatherConsent
}

private data class HomeOverlayState(
    val editMode: Boolean = false,
    val selectedItemIds: Set<Long> = emptySet(),
    val recentAppsOpen: Boolean = false,
    val appMenu: AppMenuState? = null,
    val editingWidgetId: Long? = null,
    val widgetSettingsId: Long? = null,
    val folderMenu: FolderMenuState? = null,
    val openFolderId: Long? = null,
    val openFolderAnchor: MenuAnchor? = null,
    val openFolderStartEditing: Boolean = false,
    val folderAddPickerForId: Long? = null,
    val widgetPickerOpen: Boolean = false,
    val weatherNetworkNoticeOpen: Boolean = false,
    val editingNote: NoteEditorState? = null,
    val locationPermissionRequestSignal: Int = 0,
    val notificationPermissionRequestSignal: Int = 0,
    val noSpaceBannerVisible: Boolean = false,
    val lockedBannerVisible: Boolean = false,
    val newlyAddedWidgetId: Long? = null,
    val removingWidgetIds: Set<Long> = emptySet(),
)

private data class HomeSystemFlags(
    val isDefaultHome: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val homeRepository: HomeRepository,
    appsRepository: AppsRepository,
    private val settingsRepository: SettingsRepository,
    private val usageCounter: UsageCounter,
    private val ownPackageName: String = "",
    private val appLauncher: AppLauncher,
    private val shortcutsSource: ShortcutsSource,
    private val systemActions: SystemActions,
    private val lockActionBridge: LockActionBridge,
    notificationBridge: NotificationBridge,
    private val atAGlanceSource: HomeAtAGlanceSource,
    private val extras: AppSystemExtras,
    private val musicSource: MusicWidgetSource,
    private val calendarSource: CalendarWidgetSource,
    private val clockSource: ClockWidgetSource,
    private val batterySource: BatteryWidgetSource,
    private val quickSource: QuickWidgetSource,
    private val contactsSource: ContactsWidgetSource,
    private val weatherSource: WeatherWidgetSource,
    private val photoSource: PhotoWidgetSource,
    private val timerSource: TimerWidgetSource,
    private val storageSource: StorageWidgetSource,
) : ViewModel() {

    private val overlays = MutableStateFlow(HomeOverlayState())
    private val systemFlags = MutableStateFlow(HomeSystemFlags())
    private var menuLoadJob: Job? = null
    private var noSpaceDismissJob: Job? = null
    private var knownWidgetIds: Set<Long>? = null
    private var expectAddedWidget: Boolean = false
    private var latestSettings: Settings = Settings()
    private var pendingWeatherConsent: PendingWeatherConsent? = null

    private data class HomeDataBundle(
        val layout: HomeLayout,
        val allApps: List<AppEntry>,
        val settings: Settings,
        val activeNotificationPackages: Set<String>,
        val usage: UsageSnapshot,
    )

    private val dataState = combine(
        homeRepository.layout,
        appsRepository.allApps,
        settingsRepository.settings,
        notificationBridge.activePackages,
        usageCounter.snapshot,
    ) { layout, allApps, settings, notifPackages, usage ->
        HomeDataBundle(layout, allApps, settings, notifPackages, usage)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dataState,
        atAGlanceSource.info,
        overlays,
        systemFlags,
    ) { bundle, atAGlance, overlay, _ ->
        buildUiState(
            layout = bundle.layout,
            allApps = bundle.allApps,
            settings = bundle.settings,
            activeNotificationPackages = bundle.activeNotificationPackages,
            usage = bundle.usage,
            atAGlance = atAGlance,
            overlay = overlay,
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
            layout.items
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

    private val calendarMonthUiState: Flow<CalendarMonthWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.CALENDAR_MONTH in it },
        source = calendarSource.state,
        idleValue = CalendarMonthWidgetState(),
        mapper = { it.toMonthUiState() },
    )

    private val clockUiState: Flow<ClockWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.CLOCK in it },
        source = clockSource.state,
        idleValue = ClockWidgetState(),
        mapper = { it.toUiState() },
    )

    private val weatherUiState: Flow<WeatherWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.WEATHER in it || WidgetKind.GLANCE in it },
        source = weatherSource.state,
        idleValue = WeatherWidgetState(),
        mapper = { it.toUiState() },
    )

    private val glanceUiState: Flow<GlanceWidgetState> = combine(
        atAGlanceSource.info,
        weatherUiState,
    ) { info, weather ->
        info.toGlanceWidgetState(weather)
    }

    private val photoUiState: Flow<PhotoWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.PHOTO in it },
        source = photoSource.state,
        idleValue = PhotoWidgetState(),
        mapper = { it.toUiState() },
    )

    private val batteryUiState: Flow<BatteryWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.BATTERY in it },
        source = batterySource.state,
        idleValue = BatteryWidgetState(),
        mapper = { it.toUiState() },
    )

    private val timerUiState: Flow<TimerWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.TIMER in it },
        source = timerSource.state,
        idleValue = TimerWidgetState(),
        mapper = { it.toUiState() },
    )

    private val storageUiState: Flow<StorageWidgetState> = observeWhenNeeded(
        needed = activeKinds.map { WidgetKind.STORAGE in it },
        source = storageSource.state,
        idleValue = StorageWidgetState(),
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

    private val widgetsGroupA = combine(glanceUiState, musicUiState, agendaUiState, calendarMonthUiState) { g, m, a, cm ->
        listOf(g, m, a, cm)
    }
    private val widgetsGroupB = combine(clockUiState, weatherUiState, photoUiState, batteryUiState) { c, w, p, b ->
        listOf(c, w, p, b)
    }
    private val widgetsGroupC = combine(timerUiState, storageUiState, quickUiState, contactsUiState) { t, s, q, ct ->
        listOf(t, s, q, ct)
    }

    val widgetsState: StateFlow<HomeWidgetsUiState> = combine(
        widgetsGroupA,
        widgetsGroupB,
        widgetsGroupC,
    ) { a, b, c ->
        HomeWidgetsUiState(
            glance = a[0] as GlanceWidgetState,
            music = a[1] as MusicWidgetState,
            agenda = a[2] as AgendaWidgetState,
            calendarMonth = a[3] as CalendarMonthWidgetState,
            clock = b[0] as ClockWidgetState,
            weather = b[1] as WeatherWidgetState,
            photo = b[2] as PhotoWidgetState,
            battery = b[3] as BatteryWidgetState,
            timer = c[0] as TimerWidgetState,
            storage = c[1] as StorageWidgetState,
            quick = c[2] as QuickWidgetState,
            contacts = c[3] as ContactsWidgetState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeWidgetsUiState(),
    )

    init {
        refreshSystemState()
        viewModelScope.launch { usageCounter.load() }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                latestSettings = settings
                weatherSource.setNetworkEnabled(settings.networkWeatherEnabled)
            }
        }
    }

    /** Async system-app lookup for drag top-target pill ("Disable" vs "Uninstall"). */
    fun resolveSystemApp(key: AppKey, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(extras.isSystemApp(key))
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.LaunchApp -> {
                overlays.value = clearTransientOverlays()
                viewModelScope.launch {
                    val launched = appLauncher.launch(event.key, event.sourceBounds)
                    if (launched) {
                        usageCounter.recordLaunch(event.key)
                    }
                }
            }

            is HomeEvent.OpenFolder -> {
                overlays.value = clearTransientOverlays().copy(
                    openFolderId = event.folder.placedItemId,
                    openFolderAnchor = event.anchor,
                    openFolderStartEditing = event.startEditing,
                )
            }

            HomeEvent.DismissFolder -> {
                overlays.value = overlays.value.copy(
                    openFolderId = null,
                    openFolderAnchor = null,
                    openFolderStartEditing = false,
                    folderAddPickerForId = null,
                )
            }

            is HomeEvent.OpenFolderAddPicker -> {
                if (uiState.value.layoutLocked) return
                overlays.value = overlays.value.copy(folderAddPickerForId = event.folderTileId)
            }

            HomeEvent.DismissFolderAddPicker -> {
                overlays.value = overlays.value.copy(folderAddPickerForId = null)
            }

            is HomeEvent.PickAppForFolder -> {
                viewModelScope.launch {
                    homeRepository.addAppToFolder(
                        folderTileId = event.folderTileId,
                        draggedItemId = null,
                        draggedApp = event.appKey,
                        fromFolderTileId = null,
                    )
                }
            }

            is HomeEvent.OpenFolderMenu -> {
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(
                    folderMenu = FolderMenuState(
                        placedItemId = event.folder.placedItemId,
                        name = event.folder.name,
                        spanX = event.folder.spanX,
                        spanY = event.folder.spanY,
                        anchor = event.anchor,
                    ),
                )
            }

            HomeEvent.DismissFolderMenu -> {
                overlays.value = overlays.value.copy(folderMenu = null)
            }

            is HomeEvent.RenameFolder -> {
                viewModelScope.launch { homeRepository.renameFolder(event.folderTileId, event.newName) }
            }

            is HomeEvent.ResizeFolder -> {
                overlays.value = overlays.value.copy(folderMenu = null)
                viewModelScope.launch {
                    val ok = homeRepository.resizeFolder(event.folderTileId, event.spanX, event.spanY)
                    if (!ok) showNoSpaceBanner()
                }
            }

            is HomeEvent.OpenAppMenu -> openAppMenu(event)

            HomeEvent.DismissAppMenu -> {
                menuLoadJob?.cancel()
                overlays.value = overlays.value.copy(appMenu = null)
            }

            is HomeEvent.EnterWidgetEdit -> {
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(
                    editingWidgetId = event.placedItemId,
                )
            }

            HomeEvent.DismissWidgetEdit -> {
                overlays.value = overlays.value.copy(editingWidgetId = null)
            }

            is HomeEvent.OpenWidgetSettings -> {
                menuLoadJob?.cancel()
                overlays.value = overlays.value.copy(
                    editingWidgetId = null,
                    widgetSettingsId = event.placedItemId,
                )
            }

            HomeEvent.DismissWidgetSettings -> {
                overlays.value = overlays.value.copy(widgetSettingsId = null)
            }

            is HomeEvent.UpdateWidgetOptions -> {
                viewModelScope.launch {
                    homeRepository.updateWidgetOptions(event.placedItemId, event.options)
                }
            }

            is HomeEvent.ResizeWidget -> {
                viewModelScope.launch {
                    val ok = homeRepository.resizeWidget(event.placedItemId, event.targetKind)
                    if (!ok) showNoSpaceBanner()
                }
            }

            is HomeEvent.ResizeWidgetSpan -> {
                if (!event.keepEditing) {
                    overlays.value = overlays.value.copy(editingWidgetId = null)
                }
                viewModelScope.launch {
                    val ok = homeRepository.resizeWidgetSpan(
                        itemId = event.placedItemId,
                        targetKind = event.targetKind,
                        targetSpanX = event.spanX,
                        targetSpanY = event.spanY,
                        allowRelocateOrigin = event.allowRelocateOrigin,
                    )
                    if (!ok) showNoSpaceBanner()
                }
            }

            is HomeEvent.RemoveWidget -> {
                overlays.value = overlays.value.copy(
                    editingWidgetId = null,
                    widgetSettingsId = null,
                )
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
                overlays.value = clearTransientOverlays(keepEditMode = true).copy(
                    selectedItemIds = overlays.value.selectedItemIds - event.placedItemId,
                )
                viewModelScope.launch { homeRepository.removeItem(event.placedItemId) }
            }

            is HomeEvent.MoveItemWithReflow -> {
                overlays.value = clearTransientOverlays(keepEditMode = true)
                viewModelScope.launch {
                    homeRepository.moveWithReflow(event.placedItemId, event.targetCell, event.reflowMoves)
                }
            }

            is HomeEvent.AddExternalAppAt -> {
                overlays.value = clearTransientOverlays(keepEditMode = true)
                viewModelScope.launch {
                    homeRepository.addExternalAppAt(event.key, event.targetCell, event.reflowMoves)
                }
            }

            is HomeEvent.CreateFolder -> {
                overlays.value = clearTransientOverlays(keepEditMode = true)
                viewModelScope.launch {
                    homeRepository.createFolder(
                        targetItemId = event.targetItemId,
                        draggedItemId = event.draggedItemId,
                        draggedApp = event.draggedApp,
                        fromFolderTileId = event.fromFolderId,
                    )
                }
            }

            is HomeEvent.AddAppToFolder -> {
                overlays.value = clearTransientOverlays(keepEditMode = true)
                viewModelScope.launch {
                    homeRepository.addAppToFolder(
                        folderTileId = event.folderTileId,
                        draggedItemId = event.draggedItemId,
                        draggedApp = event.draggedApp,
                        fromFolderTileId = event.fromFolderId,
                    )
                }
            }

            is HomeEvent.RemoveAppFromFolder -> {
                overlays.value = clearTransientOverlays(keepEditMode = true)
                viewModelScope.launch {
                    homeRepository.removeAppFromFolder(
                        folderTileId = event.folderTileId,
                        appKey = event.appKey,
                        targetCell = event.targetCell,
                        reflowMoves = event.reflowMoves,
                    )
                }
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

            HomeEvent.UnlockLayout -> {
                lockedDismissJob?.cancel()
                overlays.value = overlays.value.copy(lockedBannerVisible = false)
                viewModelScope.launch { settingsRepository.setLayoutLocked(false) }
            }

            HomeEvent.EnterEditMode -> {
                if (uiState.value.layoutLocked) {
                    // Silent refusal looked like a bug ("edit mode is broken"); say why and offer the way out.
                    // Sessiz ret hata gibi görünüyordu ("düzenleme modu bozuk"); nedenini söyle, çıkış yolunu sun.
                    showLockedBanner()
                    return
                }
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(
                    editMode = true,
                    selectedItemIds = emptySet(),
                )
            }

            HomeEvent.ExitEditMode -> {
                overlays.value = overlays.value.copy(
                    editMode = false,
                    selectedItemIds = emptySet(),
                )
            }

            is HomeEvent.ToggleEditSelection -> {
                if (!overlays.value.editMode) return
                val current = overlays.value.selectedItemIds
                val updated = if (event.placedItemId in current) {
                    current - event.placedItemId
                } else {
                    current + event.placedItemId
                }
                overlays.value = overlays.value.copy(selectedItemIds = updated)
            }

            HomeEvent.RemoveSelectedItems -> {
                val ids = overlays.value.selectedItemIds
                if (ids.isEmpty()) return
                overlays.value = overlays.value.copy(selectedItemIds = emptySet())
                viewModelScope.launch { homeRepository.removeItems(ids) }
            }

            HomeEvent.OpenRecentApps -> {
                menuLoadJob?.cancel()
                overlays.value = clearTransientOverlays().copy(recentAppsOpen = true)
            }

            HomeEvent.DismissRecentApps -> {
                overlays.value = overlays.value.copy(recentAppsOpen = false)
            }

            HomeEvent.OpenWidgetPicker -> {
                overlays.value = clearTransientOverlays(keepEditMode = true).copy(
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
                if (event.kind == WidgetKind.WEATHER &&
                    (!latestSettings.networkWeatherNoticed || !latestSettings.networkWeatherEnabled)
                ) {
                    // H5: inform the user before Weather accesses the internet or requests location.
                    // H5: Hava internete çıkmadan ve konum istemeden önce kullanıcıya haber ver.
                    pendingWeatherConsent = PendingWeatherConsent.AddWeatherWidget(event.page)
                    overlays.value = overlays.value.copy(
                        widgetPickerOpen = false,
                        weatherNetworkNoticeOpen = true,
                    )
                    return
                }
                addWidgetInternal(event.kind, event.page)
                if (event.kind == WidgetKind.WEATHER && !weatherSource.hasLocationPermission()) {
                    requestLocationPermissionSignal()
                }
            }

            is HomeEvent.EnableGlanceWeather -> {
                if (!latestSettings.networkWeatherNoticed || !latestSettings.networkWeatherEnabled) {
                    pendingWeatherConsent = PendingWeatherConsent.EnableGlanceWeather(
                        placedItemId = event.placedItemId,
                        options = event.options,
                    )
                    overlays.value = overlays.value.copy(
                        widgetSettingsId = null,
                        weatherNetworkNoticeOpen = true,
                    )
                    return
                }
                viewModelScope.launch {
                    homeRepository.updateWidgetOptions(event.placedItemId, event.options)
                }
                if (!weatherSource.hasLocationPermission()) {
                    requestLocationPermissionSignal()
                }
            }

            HomeEvent.ConfirmWeatherNotice -> {
                val pending = pendingWeatherConsent
                pendingWeatherConsent = null
                overlays.value = overlays.value.copy(weatherNetworkNoticeOpen = false)
                viewModelScope.launch {
                    settingsRepository.confirmWeatherNetworkNotice()
                    weatherSource.setNetworkEnabled(true)
                    when (pending) {
                        is PendingWeatherConsent.AddWeatherWidget -> {
                            addWidgetInternal(WidgetKind.WEATHER, pending.page)
                        }

                        is PendingWeatherConsent.EnableGlanceWeather -> {
                            homeRepository.updateWidgetOptions(pending.placedItemId, pending.options)
                        }

                        PendingWeatherConsent.EnableExistingWeather, null -> {
                            weatherSource.refresh(force = true)
                        }
                    }
                    if (!weatherSource.hasLocationPermission()) {
                        requestLocationPermissionSignal()
                    }
                }
            }

            HomeEvent.DismissWeatherNotice -> {
                pendingWeatherConsent = null
                overlays.value = overlays.value.copy(weatherNetworkNoticeOpen = false)
            }

            HomeEvent.LocationPermissionResult -> weatherSource.refresh(force = true)

            is HomeEvent.ImportPhotos -> {
                viewModelScope.launch { photoSource.importPhotos(event.uris) }
            }

            HomeEvent.DismissNoteEditor -> {
                overlays.value = overlays.value.copy(editingNote = null)
            }

            is HomeEvent.SaveNoteText -> {
                overlays.value = overlays.value.copy(editingNote = null)
                viewModelScope.launch {
                    homeRepository.updateWidgetOptions(
                        event.placedItemId,
                        NoteWidgetOptions(text = event.text).toOptionsMap(),
                    )
                }
            }

            is HomeEvent.SetTimerDuration -> {
                timerSource.setDurationMinutes(event.minutes)
            }

            HomeEvent.OpenCalendar -> viewModelScope.launch { extras.openCalendar() }
            HomeEvent.OpenAlarms -> viewModelScope.launch { extras.openAlarms() }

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
                weatherSource.refresh(force = false)
                photoSource.refresh()
                timerSource.refresh()
                storageSource.refresh()
            }

            HomeEvent.ResetOverlays -> {
                menuLoadJob?.cancel()
                pendingWeatherConsent = null
                overlays.value = clearTransientOverlays()
            }

            HomeEvent.CalendarPermissionResult -> calendarSource.refresh()
            HomeEvent.ContactsPermissionResult -> contactsSource.refresh()

            is HomeEvent.Glance -> handleGlanceAction(event.action)
            is HomeEvent.Music -> handleMusicAction(event.action)
            is HomeEvent.Agenda -> handleAgendaAction(event.action)
            is HomeEvent.Clock -> handleClockAction(event.action)
            is HomeEvent.Weather -> handleWeatherAction(event.action)
            is HomeEvent.Photo -> Unit // Handled by Compose photo picker launcher.
            is HomeEvent.Battery -> handleBatteryAction(event.action)
            is HomeEvent.Note -> handleNoteAction(event.action)
            is HomeEvent.Timer -> handleTimerAction(event.action)
            is HomeEvent.Storage -> handleStorageAction(event.action)
            is HomeEvent.Quick -> handleQuickAction(event.action)
            is HomeEvent.Contacts -> handleContactsAction(event.action)
        }
    }

    private fun addWidgetInternal(kind: WidgetKind, page: Int) {
        viewModelScope.launch {
            expectAddedWidget = true
            val added = homeRepository.addWidget(kind, page = page)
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

    private fun requestLocationPermissionSignal() {
        overlays.value = overlays.value.copy(
            locationPermissionRequestSignal = overlays.value.locationPermissionRequestSignal + 1,
        )
    }

    private fun handleGlanceAction(action: GlanceAction) {
        viewModelScope.launch {
            when (action) {
                GlanceAction.OpenCalendar -> extras.openCalendar()
                GlanceAction.OpenAlarms -> extras.openAlarms()
            }
        }
    }

    private fun handleWeatherAction(action: WeatherAction) {
        when (action) {
            WeatherAction.EnableNetwork -> {
                pendingWeatherConsent = PendingWeatherConsent.EnableExistingWeather
                overlays.value = overlays.value.copy(weatherNetworkNoticeOpen = true)
            }

            WeatherAction.RequestLocationPermission -> Unit // Handled by Compose permission launcher.

            WeatherAction.Refresh -> weatherSource.refresh(force = true)
        }
    }

    private fun handleNoteAction(action: NoteAction) {
        when (action) {
            is NoteAction.OpenEditor -> {
                overlays.value = clearTransientOverlays().copy(
                    editingNote = NoteEditorState(action.placedItemId, action.currentText),
                )
            }
        }
    }

    private fun handleTimerAction(action: TimerAction) {
        when (action) {
            TimerAction.ToggleStartPause -> {
                val starting = timerSource.state.value.phase != FocusTimerPhase.RUNNING
                if (starting && !timerSource.hasNotificationPermission()) {
                    overlays.value = overlays.value.copy(
                        notificationPermissionRequestSignal = overlays.value.notificationPermissionRequestSignal + 1,
                    )
                }
                timerSource.toggleStartPause()
            }

            TimerAction.Reset -> {
                // Clear editingWidgetId if long-pressing the timer button triggered widgetLongPress simultaneously.
                // Zamanlayıcı düğmesine uzun basınca düzenleme çerçevesi açıldıysa kapat.
                overlays.value = overlays.value.copy(editingWidgetId = null)
                timerSource.reset()
            }
        }
    }

    private fun handleStorageAction(action: StorageAction) {
        viewModelScope.launch {
            when (action) {
                StorageAction.OpenStorageSettings -> storageSource.openStorageSettings()
            }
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

    private var lockedDismissJob: Job? = null

    private fun showLockedBanner() {
        lockedDismissJob?.cancel()
        overlays.value = overlays.value.copy(lockedBannerVisible = true)
        lockedDismissJob = viewModelScope.launch {
            delay(LOCKED_BANNER_MS)
            overlays.value = overlays.value.copy(lockedBannerVisible = false)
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

    private fun clearTransientOverlays(keepEditMode: Boolean = false): HomeOverlayState = HomeOverlayState(
        editMode = if (keepEditMode) overlays.value.editMode else false,
        selectedItemIds = if (keepEditMode && overlays.value.editMode) overlays.value.selectedItemIds else emptySet(),
        locationPermissionRequestSignal = overlays.value.locationPermissionRequestSignal,
        notificationPermissionRequestSignal = overlays.value.notificationPermissionRequestSignal,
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
            fromFolderId = event.fromFolderId,
        )
        // Keep the open folder visible behind the app menu when long-pressing inside a folder.
        // Klasör içinde uzun basarken açık klasörü menünün arkasında tut.
        val baseOverlay = if (event.fromFolderId != null) {
            clearTransientOverlays().copy(
                openFolderId = overlays.value.openFolderId,
                openFolderAnchor = overlays.value.openFolderAnchor,
            )
        } else {
            clearTransientOverlays()
        }
        overlays.value = baseOverlay.copy(appMenu = initial)
        menuLoadJob = viewModelScope.launch {
            val isSystem = extras.isSystemApp(event.entry.key)
            val shortcuts = shortcutsSource.shortcutsFor(event.entry.key)
            val icons = extras.loadShortcutIcons(event.entry.key, shortcuts.map { it.id })
                .mapValues { it.value.asImageBitmap() }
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
            val isDefault = systemActions.isDefaultHome()
            systemFlags.value = HomeSystemFlags(isDefaultHome = isDefault)
        }
    }

    private fun buildUiState(
        layout: HomeLayout,
        allApps: List<AppEntry>,
        settings: Settings,
        activeNotificationPackages: Set<String>,
        usage: UsageSnapshot,
        atAGlance: AtAGlanceInfo,
        overlay: HomeOverlayState,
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

        val pageCount = layout.pageCount.coerceAtLeast(1)
        val pages = ArrayList<List<HomeGridSlot>>(pageCount)
        val currentWidgetIds = HashSet<Long>()

        for (pageIndex in 0 until pageCount) {
            val pageSlots = ArrayList<HomeGridSlot>()
            for (placed in layout.page(pageIndex)) {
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
                        pageSlots += HomeGridSlot.App(item.id, entry, x, y)
                    }

                    is HomeItem.Folder -> {
                        val folderApps = item.apps.mapNotNull { appByKey[it] }
                        if (folderApps.isEmpty()) continue
                        pageSlots += HomeGridSlot.Folder(
                            placedItemId = item.id,
                            name = item.name,
                            apps = folderApps,
                            x = x,
                            y = y,
                            spanX = sx,
                            spanY = sy,
                        )
                    }

                    is HomeItem.Widget -> {
                        currentWidgetIds += item.id
                        pageSlots += HomeGridSlot.Widget(
                            placedItemId = item.id,
                            kind = item.kind,
                            x = x,
                            y = y,
                            spanX = sx,
                            spanY = sy,
                            options = item.options,
                        )
                    }
                }
            }
            pages += pageSlots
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
            pages.asSequence()
                .flatten()
                .filterIsInstance<HomeGridSlot.Folder>()
                .firstOrNull { it.placedItemId == id }
                ?.let {
                    OpenFolderState(
                        placedItemId = it.placedItemId,
                        name = it.name,
                        apps = it.apps,
                        anchor = overlay.openFolderAnchor,
                        startEditing = overlay.openFolderStartEditing,
                    )
                }
        }

        // Drop stale selection IDs if an item was uninstalled or removed outside edit mode.
        // Öğe kaldırıldıysa ya da silindiyse eski seçim kimliklerini temizle.
        val existingPageItemIds = pages.asSequence().flatten().mapTo(HashSet()) { it.placedItemId }
        val activeEditMode = overlay.editMode && !settings.layoutLocked
        val validSelection = if (activeEditMode) {
            overlay.selectedItemIds.filterTo(HashSet()) { it in existingPageItemIds }
        } else {
            emptySet()
        }

        val activeFolderPickerId = overlay.folderAddPickerForId
            ?.takeIf { !settings.layoutLocked && openFolder != null && openFolder.placedItemId == it }
        val folderAddCandidates = if (activeFolderPickerId != null && openFolder != null) {
            val existingKeys = openFolder.apps.mapTo(HashSet()) { it.key }
            allApps.asSequence()
                .filter { entry ->
                    entry.key !in existingKeys &&
                        entry.key.id !in settings.hiddenApps &&
                        (ownPackageName.isBlank() || entry.key.packageName != ownPackageName)
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
                .toList()
        } else {
            emptyList()
        }

        val recentApps = usage.topRecent(
            candidates = allApps,
            hiddenAppIds = settings.hiddenApps,
            dockKeys = dockKeys,
            ownPackageName = ownPackageName.ifBlank { null },
            limit = RECENT_APPS_LIMIT,
        )

        val wallpaperVibrantArgb = settings.extractedWallpaperColors
            .maxByOrNull { argb -> WallpaperColorMatcher.argbToOkLab(argb).chroma }

        return HomeUiState(
            atAGlance = atAGlance,
            // H1: Fixed top header is retired; "At a glance" is now a removable 4×1 GLANCE widget.
            // H1: Sabit üst başlık kaldırıldı; "Bir bakışta" artık kaldırılabilir 4×1 GLANCE widget'ı.
            glanceEnabled = false,
            gridColumns = settings.gridColumns,
            gridRows = settings.gridRows,
            iconStyle = settings.iconStyle,
            iconShape = settings.iconShape,
            iconCornerPercent = settings.iconCornerPercent,
            iconSize = settings.iconSize,
            showLabels = settings.labels == IconLabels.SHOW,
            layoutLocked = settings.layoutLocked,
            swipeUp = settings.swipeUp,
            swipeDown = settings.swipeDown,
            doubleTap = settings.doubleTap,
            badgedPackages = if (settings.notificationDots) activeNotificationPackages else emptySet(),
            dockItems = dockItems,
            gridItems = pages.firstOrNull().orEmpty(),
            pages = pages,
            showDefaultHomePrompt = false,
            editMode = activeEditMode,
            selectedItemIds = validSelection,
            recentAppsOpen = overlay.recentAppsOpen,
            recentApps = recentApps,
            appMenu = overlay.appMenu,
            editingWidgetId = overlay.editingWidgetId?.takeIf { it in currentWidgetIds },
            widgetSettingsId = overlay.widgetSettingsId?.takeIf { it in currentWidgetIds },
            wallpaperVibrantArgb = wallpaperVibrantArgb,
            folderMenu = overlay.folderMenu,
            openFolder = openFolder,
            folderAddPickerForId = activeFolderPickerId,
            folderAddCandidates = folderAddCandidates,
            widgetPickerOpen = overlay.widgetPickerOpen,
            weatherNetworkNoticeOpen = overlay.weatherNetworkNoticeOpen,
            editingNote = overlay.editingNote,
            locationPermissionRequestSignal = overlay.locationPermissionRequestSignal,
            notificationPermissionRequestSignal = overlay.notificationPermissionRequestSignal,
            noSpaceBannerVisible = overlay.noSpaceBannerVisible,
            lockedBannerVisible = overlay.lockedBannerVisible,
            newlyAddedWidgetId = newlyAddedId,
            removingWidgetIds = overlay.removingWidgetIds,
        )
    }

    private companion object {
        const val MAX_DOCK_ITEMS = 5
        const val RECENT_APPS_LIMIT = 5
        const val WIDGET_ANIM_MS = 200L
        const val NO_SPACE_BANNER_MS = 2_800L
        const val LOCKED_BANNER_MS = 4_000L
    }
}
