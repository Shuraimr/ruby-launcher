// HomeScreen (ViewModel wrapper) + HomeContent (stateless screen for screenshot testing):
// multi-page HorizontalPager home with widgets, 1×1 & 2×2 folders, drag-and-drop, reflow,
// floating dock+search panel, page indicator dots and animated menus.
//
// HomeScreen (ViewModel sarmalayıcı) + HomeContent (ekran görüntüsü testleri için durumsuz içerik):
// widget'lar, 1×1 ve 2×2 klasörler, sürükle-bırak, yer değiştirme, yüzen dock+arama paneli,
// sayfa noktaları ve animasyonlu menülerle çok sayfalı ana ekran.
package com.shurai.ruby.feature.home.ui

import android.Manifest
import android.graphics.Rect
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.component.NetworkNoticeSheet
import com.shurai.ruby.core.designsystem.component.WallpaperLabel
import com.shurai.ruby.core.designsystem.component.rememberRetained
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.toBatteryWidgetOptions
import com.shurai.ruby.core.model.toClockWidgetOptions
import com.shurai.ruby.core.model.toGlanceWidgetOptions
import com.shurai.ruby.core.model.toMusicWidgetOptions
import com.shurai.ruby.core.model.toNoteWidgetOptions
import com.shurai.ruby.core.model.toPhotoWidgetOptions
import com.shurai.ruby.core.model.toWeatherWidgetOptions
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.vm.HomeEvent
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeUiState
import com.shurai.ruby.feature.home.vm.HomeViewModel
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.widget.AgendaAction
import com.shurai.ruby.feature.home.widget.AgendaWidget
import com.shurai.ruby.feature.home.widget.BatteryWidget
import com.shurai.ruby.feature.home.widget.CalendarMonthWidget
import com.shurai.ruby.feature.home.widget.ClockWidget
import com.shurai.ruby.feature.home.widget.ContactsAction
import com.shurai.ruby.feature.home.widget.ContactsWidget
import com.shurai.ruby.feature.home.widget.GlanceWidget
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicCompactWidget
import com.shurai.ruby.feature.home.widget.MusicWidget
import com.shurai.ruby.feature.home.widget.NoteEditorOverlay
import com.shurai.ruby.feature.home.widget.NoteWidget
import com.shurai.ruby.feature.home.widget.PhotoAction
import com.shurai.ruby.feature.home.widget.PhotoWidget
import com.shurai.ruby.feature.home.widget.QuickWidget
import com.shurai.ruby.feature.home.widget.StorageWidget
import com.shurai.ruby.feature.home.widget.TimerWidget
import com.shurai.ruby.feature.home.widget.WeatherAction
import com.shurai.ruby.feature.home.widget.WeatherWidget
import com.shurai.ruby.feature.home.widget.WidgetDimensions
import com.shurai.ruby.feature.home.widget.WidgetPickerOverlay
import com.shurai.ruby.feature.home.widget.WidgetSettingsOverlay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/**
 * ViewModel-connected entry point for the home screen. Coordinates gestures, runtime permissions,
 * drag-and-drop commits, overlays and delegates rendering to stateless [HomeContent].
 *
 * Ana ekranın ViewModel'e bağlı giriş noktası. Hareketleri, çalışma anı izinlerini, sürükle-bırak
 * kayıtlarını ve katmanları yönetir; çizimi durumsuz [HomeContent]'e devreder.
 */
@Composable
fun HomeScreen(
    onDrawerDragStart: () -> Unit,
    onDrawerDrag: (deltaY: Float) -> Unit,
    onDrawerRelease: (velocityY: Float) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaperStyle: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    homeResetSignal: Int,
    refreshSystemSignal: Int,
    onWallpaper: Boolean,
    modifier: Modifier = Modifier,
    onOpenEffects: () -> Unit = onOpenSettings,
    openWidgetPickerSignal: Int = 0,
    dragController: HomeDragController = rememberHomeDragController(),
    onPagerScrollProgress: (Float) -> Unit = {},
    onPagerPageState: (progress: Float, currentPage: Int, pageCount: Int) -> Unit = { _, _, _ -> },
    onSearchPillBoundsChanged: (ComposeRect) -> Unit = {},
    searchOpenProgress: () -> Float = { 0f },
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val widgetStates by viewModel.widgetsState.collectAsStateWithLifecycle()

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.onEvent(HomeEvent.CalendarPermissionResult)
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.onEvent(HomeEvent.ContactsPermissionResult)
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.onEvent(HomeEvent.LocationPermissionResult)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(HomeEvent.ImportPhotos(uris))
        }
    }

    LaunchedEffect(state.locationPermissionRequestSignal) {
        if (state.locationPermissionRequestSignal > 0) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    LaunchedEffect(state.notificationPermissionRequestSignal) {
        if (state.notificationPermissionRequestSignal > 0 && Build.VERSION.SDK_INT >= 33) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(HomeEvent.RefreshSystemState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) {
            dragController.cancelDrag()
            viewModel.onEvent(HomeEvent.ResetOverlays)
        }
    }
    LaunchedEffect(refreshSystemSignal) {
        if (refreshSystemSignal > 0) viewModel.onEvent(HomeEvent.RefreshSystemState)
    }
    LaunchedEffect(openWidgetPickerSignal) {
        if (openWidgetPickerSignal > 0) viewModel.onEvent(HomeEvent.OpenWidgetPicker)
    }

    // Back closes active drag or topmost overlay layer (picker -> settings -> edit -> menu -> folder -> recent -> edit mode).
    // On a clean home screen back intentionally does nothing.
    // Geri tuşu etkin sürüklemeyi ya da en üstteki katmanı kapatır; temiz ana ekranda hiçbir şey yapmaz.
    BackHandler(enabled = true) {
        when {
            dragController.uiState != null -> dragController.cancelDrag()
            state.weatherNetworkNoticeOpen -> viewModel.onEvent(HomeEvent.DismissWeatherNotice)
            state.editingNote != null -> viewModel.onEvent(HomeEvent.DismissNoteEditor)
            state.widgetPickerOpen -> viewModel.onEvent(HomeEvent.DismissWidgetPicker)
            state.widgetSettingsId != null -> viewModel.onEvent(HomeEvent.DismissWidgetSettings)
            state.editingWidgetId != null -> viewModel.onEvent(HomeEvent.DismissWidgetEdit)
            state.appMenu != null -> viewModel.onEvent(HomeEvent.DismissAppMenu)
            state.folderMenu != null -> viewModel.onEvent(HomeEvent.DismissFolderMenu)
            state.folderAddPickerForId != null -> viewModel.onEvent(HomeEvent.DismissFolderAddPicker)
            state.openFolder != null -> viewModel.onEvent(HomeEvent.DismissFolder)
            state.recentAppsOpen -> viewModel.onEvent(HomeEvent.DismissRecentApps)
            state.editMode -> viewModel.onEvent(HomeEvent.ExitEditMode)
        }
    }

    val dispatchEvent = remember(
        viewModel,
        calendarPermissionLauncher,
        contactsPermissionLauncher,
        locationPermissionLauncher,
        photoPickerLauncher,
    ) {
        { event: HomeEvent ->
            when {
                event is HomeEvent.Agenda && event.action is AgendaAction.RequestPermission ->
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)

                event is HomeEvent.Contacts && event.action is ContactsAction.RequestPermission ->
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)

                event is HomeEvent.Weather && event.action is WeatherAction.RequestLocationPermission ->
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)

                event is HomeEvent.Photo && event.action is PhotoAction.PickPhotos ->
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )

                else -> viewModel.onEvent(event)
            }
        }
    }

    SideEffect {
        dragController.onResolveSystemApp = viewModel::resolveSystemApp
    }

    HomeContent(
        state = state,
        widgetStates = widgetStates,
        onWallpaper = onWallpaper,
        onEvent = dispatchEvent,
        onDrawerDragStart = onDrawerDragStart,
        onDrawerDrag = onDrawerDrag,
        onDrawerRelease = onDrawerRelease,
        onOpenSearch = onOpenSearch,
        onOpenSettings = onOpenSettings,
        onOpenWallpaperStyle = onOpenWallpaperStyle,
        onOpenEffects = onOpenEffects,
        onRequestDefaultHome = onRequestDefaultHome,
        modifier = modifier,
        dragController = dragController,
        onPagerScrollProgress = onPagerScrollProgress,
        onPagerPageState = onPagerPageState,
        onSearchPillBoundsChanged = onSearchPillBoundsChanged,
        searchOpenProgress = searchOpenProgress,
        homeResetSignal = homeResetSignal,
    )
}

// Plain mutable holder avoids SnapshotState writes on every pointer move while remembering last touch point.
// Düz tutucu her parmak hareketinde SnapshotState yazımından kaçınır; son dokunma noktasını saklar.
private class PointerRef {
    var lastRootPosition: Offset = Offset.Zero
}

/**
 * Pure stateless home screen content. Separated from [HomeScreen] so screenshot tests can render
 * every layout, page, folder and drag state directly without Koin or platform services.
 *
 * Saf durumsuz ana ekran içeriği. Ekran görüntüsü testlerinin Koin ya da sistem servisi olmadan
 * tüm yerleşim, sayfa, klasör ve sürükleme durumlarını doğrudan çizebilmesi için [HomeScreen]'den ayrılmıştır.
 */
@Composable
fun HomeContent(
    state: HomeUiState,
    widgetStates: HomeWidgetsUiState,
    onWallpaper: Boolean,
    onEvent: (HomeEvent) -> Unit,
    onDrawerDragStart: () -> Unit = {},
    onDrawerDrag: (deltaY: Float) -> Unit = {},
    onDrawerRelease: (velocityY: Float) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenWallpaperStyle: () -> Unit = {},
    onOpenEffects: () -> Unit = onOpenSettings,
    onRequestDefaultHome: () -> Unit = {},
    modifier: Modifier = Modifier,
    dragState: HomeDragUiState? = null,
    dragController: HomeDragController? = null,
    onPagerScrollProgress: (Float) -> Unit = {},
    onPagerPageState: (progress: Float, currentPage: Int, pageCount: Int) -> Unit = { _, _, _ -> },
    onSearchPillBoundsChanged: (ComposeRect) -> Unit = {},
    searchOpenProgress: () -> Float = { 0f },
    previewPageOffsetFraction: Float? = null,
    previewRecentHighlightedIndex: Int? = null,
    homeResetSignal: Int = 0,
) {
    val haptics = rememberRubyHaptics()
    val motion = RubyTheme.motion
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val pagerScope = rememberCoroutineScope()

    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val dragStartSlopPx = with(density) { 8.dp.toPx() }
    val edgeZonePx = with(density) { 24.dp.toPx() }

    val activeDragState = dragState ?: dragController?.uiState
    val isActivelyDragging = activeDragState != null && activeDragState.widgetResize == null
    val isResizingWidget = activeDragState?.widgetResize != null
    val activeEditingWidgetId = activeDragState?.widgetResize?.placedItemId ?: state.editingWidgetId
    val isEditingWidget = activeEditingWidgetId != null
    val widgetEditDimAlpha by animateFloatAsState(
        targetValue = if (isEditingWidget) 0.30f else 1f,
        animationSpec = motion.springSpec(),
        label = "widgetEditDimAlpha",
    )
    val wallpaperVibrantColor = remember(state.wallpaperVibrantArgb) {
        state.wallpaperVibrantArgb?.let(::Color)
    }
    val gesturesBlocked = state.hasOverlay || activeDragState != null
    val pagerScrollEnabled = !state.hasBlockingOverlay && activeDragState == null

    // F2: zoomed-out edit mode springs smoothly to 84% page scale and reverses back to 100% on exit.
    // F2: uzaklaşan düzenleme modu yay animasyonuyla %84 ölçeğe geçer, çıkışta ters yayla %100'e döner.
    val editProgress by animateFloatAsState(
        targetValue = if (state.editMode) 1f else 0f,
        animationSpec = motion.springSpec(),
        label = "homeEditModeProgress",
    )
    val pageScale = lerp(1f, EDIT_PAGE_SCALE, editProgress.coerceIn(0f, 1.08f))
    val bottomSlidePx = with(density) { 48.dp.toPx() }
    var localPillBounds by remember { mutableStateOf<ComposeRect?>(null) }
    val recentMenuHitMap = remember { RecentMenuHitMap() }
    var recentHoveredIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.recentAppsOpen) {
        if (!state.recentAppsOpen) recentHoveredIndex = null
    }
    val recentAppsOpenProgress = remember {
        mutableFloatStateOf(if (state.recentAppsOpen && !motion.animationsEnabled) 1f else 0f)
    }
    fun effectiveRecentProgress(): Float = if (!motion.animationsEnabled) {
        if (state.recentAppsOpen) 1f else 0f
    } else {
        recentAppsOpenProgress.floatValue.coerceIn(0f, 1f)
    }

    val basePageCount = state.pages.size.coerceAtLeast(1)
    // Add one temporary empty trailing page while dragging so items can be dropped onto a brand-new page.
    // Sürükleme sırasında yeni sayfaya bırakılabilsin diye sona geçici bir boş sayfa ekle.
    val displayPageCount = if (isActivelyDragging) basePageCount + 1 else basePageCount
    val pagerState = rememberPagerState(
        initialPage = state.initialPage.coerceIn(0, displayPageCount - 1),
        pageCount = { displayPageCount },
    )

    // Keep currentPage valid if trailing pages were compacted after drop.
    // Bırakma sonrası boş sayfalar silindiyse geçerli sayfa dizinini sınırla.
    LaunchedEffect(displayPageCount) {
        if (pagerState.currentPage >= displayPageCount) {
            pagerState.scrollToPage((displayPageCount - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0 && pagerState.currentPage != 0) {
            if (motion.animationsEnabled) {
                pagerState.animateScrollToPage(0)
            } else {
                pagerState.scrollToPage(0)
            }
        }
    }

    // Report normalized horizontal pager scroll (0..1) and page index/count for wallpaper scroll modes.
    // Duvar kâğıdı kaydırma kipleri için normalize yatay ilerlemeyi (0..1) ve sayfa dizini/sayısını bildir.
    LaunchedEffect(pagerState, basePageCount) {
        snapshotFlow {
            val progress = if (basePageCount <= 1) {
                0.5f
            } else {
                val raw = pagerState.currentPage + pagerState.currentPageOffsetFraction
                (raw / (basePageCount - 1).toFloat()).coerceIn(0f, 1f)
            }
            Triple(progress, pagerState.currentPage.coerceIn(0, (basePageCount - 1).coerceAtLeast(0)), basePageCount)
        }.distinctUntilChanged().collect { (progress, currentPage, pageCount) ->
            onPagerScrollProgress(progress)
            onPagerPageState(progress, currentPage, pageCount)
        }
    }

    val pointerRef = remember { PointerRef() }
    var measuredCellWidth by remember { mutableStateOf(80.dp) }
    var measuredCellHeight by remember { mutableStateOf(WidgetDimensions.CellHeight) }

    // Bind live state & callbacks to HomeDragController when running interactively.
    // Etkileşimli çalışırken canlı durum ve geri çağrıları HomeDragController'a bağla.
    SideEffect {
        if (dragController != null) {
            dragController.homeState = state
            dragController.currentPage = pagerState.currentPage
            dragController.edgeZonePx = edgeZonePx
            dragController.cellWidthPx = with(density) { measuredCellWidth.toPx() }
            dragController.cellHeightPx = with(density) { measuredCellHeight.toPx() }
            dragController.colGapPx = with(density) { WidgetDimensions.ColumnGap.toPx() }
            dragController.rowGapPx = with(density) { WidgetDimensions.RowGap.toPx() }
            if (state.editMode) {
                // Dock is hidden during edit mode so drags near the bottom never target dock slots.
                // Düzenleme modunda dock gizlidir; alta sürüklerken dock yuvaları hedeflenmesin.
                dragController.dockBounds = ComposeRect.Zero
            }
            dragController.onHapticTick = { haptics.tick() }
            dragController.onHapticConfirm = { haptics.confirm() }
            dragController.onDismissMenusForDrag = { onEvent(HomeEvent.ResetOverlays) }
            dragController.onRequestPageChange = { targetPage ->
                pagerScope.launch {
                    val clamped = targetPage.coerceIn(0, (displayPageCount - 1).coerceAtLeast(0))
                    if (motion.animationsEnabled) {
                        pagerState.animateScrollToPage(clamped)
                    } else {
                        pagerState.scrollToPage(clamped)
                    }
                }
            }
            dragController.onCommit = { action ->
                when (action) {
                    is DragCommitAction.MoveWithReflow -> onEvent(
                        HomeEvent.MoveItemWithReflow(action.placedItemId, action.targetCell, action.reflowMoves),
                    )

                    is DragCommitAction.AddExternalApp -> onEvent(
                        HomeEvent.AddExternalAppAt(action.key, action.targetCell, action.reflowMoves),
                    )

                    is DragCommitAction.CreateFolder -> onEvent(
                        HomeEvent.CreateFolder(
                            targetItemId = action.targetItemId,
                            draggedItemId = action.draggedItemId,
                            draggedApp = action.draggedApp,
                            fromFolderId = action.fromFolderId,
                        ),
                    )

                    is DragCommitAction.AddToFolder -> onEvent(
                        HomeEvent.AddAppToFolder(
                            folderTileId = action.folderTileId,
                            draggedItemId = action.draggedItemId,
                            draggedApp = action.draggedApp,
                            fromFolderId = action.fromFolderId,
                        ),
                    )

                    is DragCommitAction.RemoveAppFromFolder -> onEvent(
                        HomeEvent.RemoveAppFromFolder(
                            folderTileId = action.folderTileId,
                            appKey = action.appKey,
                            targetCell = action.targetCell,
                            reflowMoves = action.reflowMoves,
                        ),
                    )

                    is DragCommitAction.RemoveItem -> onEvent(HomeEvent.RemoveFromHome(action.placedItemId))

                    is DragCommitAction.UninstallOrDisable -> onEvent(
                        HomeEvent.UninstallOrDisable(action.key, action.isSystemApp),
                    )

                    is DragCommitAction.ResizeWidget -> onEvent(
                        HomeEvent.ResizeWidgetSpan(
                            placedItemId = action.placedItemId,
                            targetKind = action.targetKind,
                            spanX = action.spanX,
                            spanY = action.spanY,
                            allowRelocateOrigin = action.allowRelocateOrigin,
                            keepEditing = true,
                        ),
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                dragController?.screenWidthPx = coords.size.width.toFloat()
            }
            // Root-level Initial pass owns pointer tracking once a long-pressed item moves 8 dp,
            // so closing a folder or flipping pages never interrupts an active drag.
            // Kök düzeyindeki Initial geçişi uzun basılan öğe 8 dp kayınca dokunmayı devralır;
            // klasör kapanması ya da sayfa çevrilmesi etkin sürüklemeyi asla kesmez.
            .pointerInput(dragController, dragStartSlopPx) {
                if (dragController == null) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pointerRef.lastRootPosition = down.position
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            when {
                                dragController.isDragging -> {
                                    change?.consume()
                                    dragController.endDrag()
                                }

                                dragController.isResizing -> {
                                    change?.consume()
                                    dragController.endWidgetResize()
                                }

                                dragController.hasArmedCandidate -> {
                                    dragController.clearArmedCandidate()
                                }
                            }
                            break
                        }
                        pointerRef.lastRootPosition = change.position
                        when {
                            dragController.hasArmedCandidate -> {
                                if (dragController.promoteIfMovedPast(change.position, dragStartSlopPx)) {
                                    change.consume()
                                }
                            }

                            dragController.isDragging -> {
                                change.consume()
                                dragController.updatePointer(change.position)
                            }

                            dragController.isResizing -> {
                                change.consume()
                                dragController.updateWidgetResize(change.position)
                            }
                        }
                    }
                }
            }
            .pointerInput(state.editingWidgetId, isResizingWidget) {
                if (state.editingWidgetId == null || isResizingWidget) return@pointerInput
                detectTapGestures(
                    onTap = { onEvent(HomeEvent.DismissWidgetEdit) },
                )
            }
            .pointerInput(gesturesBlocked, state.doubleTap, state.layoutLocked, haptics) {
                if (gesturesBlocked) return@pointerInput
                detectTapGestures(
                    onDoubleTap = if (state.doubleTap == DoubleTapAction.LOCK_SCREEN) {
                        {
                            haptics.tick()
                            onEvent(HomeEvent.LockScreen)
                        }
                    } else {
                        null
                    },
                    onLongPress = {
                        // When locked the view model answers with the "layout locked" banner instead.
                        // Kilitliyken görünüm modeli düzenleme yerine "Düzen kilitli" uyarısı gösterir.
                        if (!state.layoutLocked) haptics.longPress()
                        onEvent(HomeEvent.EnterEditMode)
                    },
                )
            }
            .pointerInput(gesturesBlocked, swipeThresholdPx, state.swipeUp, state.swipeDown) {
                if (gesturesBlocked) return@pointerInput
                // First movement locks vertical direction without colliding with HorizontalPager.
                // İlk hareket dikey yönü kilitler ve HorizontalPager ile çakışmaz.
                var mode = 0 // 0 = undecided, 1 = up-drawer, 2 = down-action, 3 = fired, 4 = up-search
                var totalDragY = 0f
                val tracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        mode = 0
                        totalDragY = 0f
                        tracker.resetTracking()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (mode == 0) {
                            mode = if (dragAmount < 0f) {
                                if (state.swipeUp == SwipeUpAction.DRAWER) 1 else 4
                            } else {
                                2
                            }
                            if (mode == 1) onDrawerDragStart()
                        }
                        when (mode) {
                            1 -> onDrawerDrag(dragAmount)

                            4 -> {
                                totalDragY += -dragAmount
                                if (totalDragY >= swipeThresholdPx) {
                                    mode = 3
                                    onOpenSearch()
                                }
                            }

                            2 -> {
                                totalDragY += dragAmount
                                if (totalDragY >= swipeThresholdPx) {
                                    mode = 3 // fired; ignore the rest / tetiklendi, gerisini yok say
                                    when (state.swipeDown) {
                                        SwipeDownAction.NOTIFICATIONS -> onEvent(HomeEvent.ExpandNotifications)
                                        SwipeDownAction.QUICK_SETTINGS -> onEvent(HomeEvent.ExpandQuickSettings)
                                        SwipeDownAction.SEARCH -> onOpenSearch()
                                        SwipeDownAction.NONE -> Unit
                                    }
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (mode == 1) onDrawerRelease(tracker.calculateVelocity().y)
                        mode = 0
                    },
                    onDragCancel = {
                        if (mode == 1) onDrawerRelease(0f)
                        mode = 0
                    },
                )
            },
    ) {
        // Declared before the grid because the grid hides the source folder tile while the folder is open
        // or still animating closed; otherwise the tile and the growing container would show twice.
        // Izgaradan önce tanımlı: klasör açıkken ya da kapanış animasyonu sürerken ızgara kaynak klasör
        // simgesini gizler; yoksa simge ile büyüyen kap ekranda iki kez görünürdü.
        val retainedFolder = rememberRetained(state.openFolder)
        var folderMounted by remember { mutableStateOf(false) }
        if (state.openFolder != null) folderMounted = true
        val hiddenFolderId = if (folderMounted && retainedFolder?.anchor != null) retainedFolder.placedItemId else null

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sp = searchOpenProgress().coerceIn(0f, 1f)
                    if (sp > 0f) {
                        val scale = lerp(1f, 0.94f, sp)
                        scaleX = scale
                        scaleY = scale
                    }
                    // F3: home items stay visible beneath the folder scrim (never faded out).
                    // F3: ana ekran öğeleri klasör açılırken sönmez, yalnızca perdenin altında kalır.
                    alpha = (1f - sp * 1.5f).coerceIn(0f, 1f)
                },
        ) {
            // Top area: drag targets, edit-mode Done pill, at-a-glance header, or status spacer.
            // Üst alan: sürükleme hedefleri, düzenleme modu Tamamlandı hapı, bir bakışta ya da boşluk.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = minOf(lerp(1f, 0.35f, effectiveRecentProgress()), widgetEditDimAlpha)
                    },
            ) {
                if (isActivelyDragging) {
                    DragTopTargetsBar(
                        item = activeDragState.item,
                        activeTarget = activeDragState.activeTopTarget,
                        onRemoveBounds = { dragController?.removePillBounds = it },
                        onUninstallBounds = { dragController?.uninstallPillBounds = it },
                    )
                } else if (state.editMode) {
                    EditModeTopBar(
                        onDone = { onEvent(HomeEvent.ExitEditMode) },
                    )
                } else {
                    // H1: Fixed top header is retired; "At a glance" now lives on the grid as WidgetKind.GLANCE.
                    // H1: Sabit üst başlık kaldırıldı; "Bir bakışta" artık ızgarada WidgetKind.GLANCE olarak yaşar.
                    Spacer(
                        Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .height(16.dp),
                    )
                }
            }

            if (state.showDefaultHomePrompt && !isActivelyDragging && !state.editMode) {
                Spacer(Modifier.height(16.dp))
                DefaultHomePromptCard(
                    onSetDefault = onRequestDefaultHome,
                    onDismiss = { onEvent(HomeEvent.DismissDefaultHomePrompt) },
                )
            }

            // Multi-page grid area: zooms out to 84% inside a framed card in edit mode with
            // neighboring page cards peeking in on the left and right edges (14 dp gap, F2).
            // F4: fades to 35% while the Search pill Recent Apps vertical menu is open.
            //
            // Çok sayfalı ızgara alanı: düzenleme modunda çerçeveli kart içinde %84'e küçülür,
            // komşu sayfa kartları kenarlardan görünür (14 dp aralık, F2). F4'te menü açıkken %35'e solar.
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = lerp(1f, 0.35f, effectiveRecentProgress())
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                val pagerWidthPx = with(density) { maxWidth.toPx() }
                val cardGapPx = with(density) { EDIT_CARD_GAP.toPx() }
                val cardLiftPx = with(density) { EDIT_CARD_LIFT.toPx() }
                val cardCornerPx = with(density) { RubyTheme.corners.dp(32.dp).toPx() }
                val cardBorderPx = with(density) { 1.5.dp.toPx() }
                val cardBleedYPx = with(density) { 12.dp.toPx() }
                val cardInsetXPx = with(density) { 4.dp.toPx() }

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = pagerScrollEnabled,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Bottom,
                ) { pageIndex ->
                    val pageItems = state.pages.getOrNull(pageIndex).orEmpty()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val clampedEdit = editProgress.coerceIn(0f, 1.08f)
                                val clampedAlpha = editProgress.coerceIn(0f, 1f)
                                val scale = lerp(1f, EDIT_PAGE_SCALE, clampedEdit)
                                scaleX = scale
                                scaleY = scale
                                translationY = -cardLiftPx * clampedEdit
                                if (clampedAlpha > 0.001f) {
                                    val pageDelta = (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                    val cardVisualW = (pagerWidthPx - cardInsetXPx * 2f) * scale
                                    val pullInPerPage = (pagerWidthPx - (cardVisualW + cardGapPx * clampedAlpha)).coerceAtLeast(0f)
                                    translationX = -pageDelta * pullInPerPage
                                }
                            },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    val cardAlpha = editProgress.coerceIn(0f, 1f)
                                    if (cardAlpha > 0.005f) {
                                        val topLeft = Offset(cardInsetXPx, -cardBleedYPx)
                                        val rectSize = size.copy(
                                            width = (size.width - cardInsetXPx * 2f).coerceAtLeast(0f),
                                            height = size.height + cardBleedYPx * 2f,
                                        )
                                        val corner = CornerRadius(cardCornerPx, cardCornerPx)
                                        drawRoundRect(
                                            color = colors.yazi.copy(alpha = 0.05f * cardAlpha),
                                            topLeft = topLeft,
                                            size = rectSize,
                                            cornerRadius = corner,
                                        )
                                        drawRoundRect(
                                            color = colors.yazi.copy(alpha = 0.35f * cardAlpha),
                                            topLeft = topLeft,
                                            size = rectSize,
                                            cornerRadius = corner,
                                            style = Stroke(width = cardBorderPx),
                                        )
                                    }
                                    drawContent()
                                },
                        ) {
                            HomeGridArea(
                                pageIndex = pageIndex,
                                columns = state.gridColumns,
                                rows = state.gridRows,
                                items = pageItems,
                                widgetStates = widgetStates,
                                iconStyle = state.iconStyle,
                                iconShape = state.iconShape,
                                iconCornerPercent = state.iconCornerPercent,
                                iconSize = state.iconSize.dp.dp,
                                showLabels = state.showLabels,
                                badgedPackages = state.badgedPackages,
                                layoutLocked = state.layoutLocked,
                                onWallpaper = onWallpaper,
                                editMode = state.editMode,
                                editProgress = editProgress.coerceIn(0f, 1f),
                                pageScale = pageScale,
                                selectedItemIds = state.selectedItemIds,
                                newlyAddedWidgetId = state.newlyAddedWidgetId,
                                removingWidgetIds = state.removingWidgetIds,
                                editingWidgetId = activeEditingWidgetId,
                                widgetEditDimAlpha = widgetEditDimAlpha,
                                wallpaperVibrantColor = wallpaperVibrantColor,
                                overlaysOpen = state.hasBlockingOverlay,
                                hiddenFolderId = hiddenFolderId,
                                dragState = activeDragState,
                                onGridBoundsChanged = { bounds ->
                                    if (pageIndex == pagerState.currentPage) {
                                        dragController?.gridBounds = bounds
                                    }
                                },
                                onCellMetricsMeasured = { w, h ->
                                    measuredCellWidth = w
                                    measuredCellHeight = h
                                },
                                onDismissWidgetEdit = { onEvent(HomeEvent.DismissWidgetEdit) },
                                onRemoveWidget = { id ->
                                    onEvent(HomeEvent.RemoveWidget(id, animate = motion.animationsEnabled))
                                },
                                onOpenWidgetSettings = { id -> onEvent(HomeEvent.OpenWidgetSettings(id)) },
                                onToggleSelect = { itemId ->
                                    haptics.tick()
                                    onEvent(HomeEvent.ToggleEditSelection(itemId))
                                },
                                onAppClick = { slot, bounds ->
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                    } else if (state.editMode) {
                                        haptics.tick()
                                        onEvent(HomeEvent.ToggleEditSelection(slot.placedItemId))
                                    } else {
                                        onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                                    }
                                },
                                onAppLongClick = { slot, anchor ->
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                    } else if (state.editMode) {
                                        dragController?.startDrag(
                                            item = DraggedItem.App(slot.placedItemId, slot.entry),
                                            originCell = HomeCell(pageIndex, slot.x, slot.y),
                                            pointerPosition = pointerRef.lastRootPosition,
                                        )
                                    } else {
                                        onEvent(
                                            HomeEvent.OpenAppMenu(
                                                placedItemId = slot.placedItemId,
                                                entry = slot.entry,
                                                isDock = false,
                                                anchor = anchor,
                                            ),
                                        )
                                        dragController?.armCandidate(
                                            item = DraggedItem.App(slot.placedItemId, slot.entry),
                                            originCell = HomeCell(pageIndex, slot.x, slot.y),
                                            anchorPointer = pointerRef.lastRootPosition,
                                            onPromote = { onEvent(HomeEvent.DismissAppMenu) },
                                        )
                                    }
                                },
                                onFolderClick = { folder, anchor ->
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                    } else if (state.editMode) {
                                        haptics.tick()
                                        onEvent(HomeEvent.ToggleEditSelection(folder.placedItemId))
                                    } else {
                                        onEvent(HomeEvent.OpenFolder(folder, anchor = anchor))
                                    }
                                },
                                onFolderLongClick = { folder, anchor ->
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                        return@HomeGridArea
                                    }
                                    haptics.longPress()
                                    if (state.editMode) {
                                        dragController?.startDrag(
                                            item = DraggedItem.Folder(
                                                placedItemId = folder.placedItemId,
                                                name = folder.name,
                                                apps = folder.apps,
                                                spanX = folder.spanX,
                                                spanY = folder.spanY,
                                            ),
                                            originCell = HomeCell(pageIndex, folder.x, folder.y),
                                            pointerPosition = pointerRef.lastRootPosition,
                                        )
                                    } else {
                                        onEvent(HomeEvent.OpenFolderMenu(folder, anchor))
                                        dragController?.armCandidate(
                                            item = DraggedItem.Folder(
                                                placedItemId = folder.placedItemId,
                                                name = folder.name,
                                                apps = folder.apps,
                                                spanX = folder.spanX,
                                                spanY = folder.spanY,
                                            ),
                                            originCell = HomeCell(pageIndex, folder.x, folder.y),
                                            anchorPointer = pointerRef.lastRootPosition,
                                            onPromote = { onEvent(HomeEvent.DismissFolderMenu) },
                                        )
                                    }
                                },
                                onWidgetLongClick = { slot, _ ->
                                    haptics.longPress()
                                    if (state.editMode) {
                                        dragController?.startDrag(
                                            item = DraggedItem.Widget(
                                                placedItemId = slot.placedItemId,
                                                kind = slot.kind,
                                                spanX = slot.spanX,
                                                spanY = slot.spanY,
                                            ),
                                            originCell = HomeCell(pageIndex, slot.x, slot.y),
                                            pointerPosition = pointerRef.lastRootPosition,
                                        )
                                    } else {
                                        onEvent(HomeEvent.EnterWidgetEdit(slot.placedItemId))
                                        dragController?.armCandidate(
                                            item = DraggedItem.Widget(
                                                placedItemId = slot.placedItemId,
                                                kind = slot.kind,
                                                spanX = slot.spanX,
                                                spanY = slot.spanY,
                                            ),
                                            originCell = HomeCell(pageIndex, slot.x, slot.y),
                                            anchorPointer = pointerRef.lastRootPosition,
                                            onPromote = { onEvent(HomeEvent.DismissWidgetEdit) },
                                        )
                                    }
                                },
                                onStartWidgetResize = { slot, startPos ->
                                    dragController?.startWidgetResize(slot, pageIndex, startPos)
                                },
                                onEvent = onEvent,
                            )
                        }
                    }
                }

                if (state.lockedBannerVisible) {
                    // Layout lock silently blocked edit mode, moving and resizing; say it and offer to unlock.
                    // Düzen kilidi düzenlemeyi, taşımayı ve boyutlandırmayı sessizce engelliyordu; söyle ve kilidi aç.
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        shape = RubyTheme.corners.pill,
                        color = colors.ton,
                        border = BorderStroke(1.dp, colors.kenarInce),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_layout_locked),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.tonUstu,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                onClick = { onEvent(HomeEvent.UnlockLayout) },
                                shape = RubyTheme.corners.pill,
                                color = colors.vurgu,
                                modifier = Modifier.height(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text(
                                        text = stringResource(R.string.home_layout_unlock),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.vurguUstu,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.noSpaceBannerVisible && !state.widgetPickerOpen) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        shape = RubyTheme.corners.pill,
                        color = colors.ton,
                        border = BorderStroke(1.dp, colors.kenarInce),
                        shadowElevation = 4.dp,
                    ) {
                        Text(
                            text = stringResource(R.string.widget_no_space),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.tonUstu,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Bottom region swaps smoothly between normal (Search pill + Dock) and edit mode
            // (page dots + 4 circular buttons or bulk-remove pill) without shifting the grid.
            // Alt bölge normal (Ara hapı + Dock) ile düzenleme modu (sayfa noktaları + 4 yuvarlak
            // düğme ya da toplu kaldırma hapı) arasında ızgarayı zıplatmadan geçiş yapar.
            val effectivePageOffset = previewPageOffsetFraction ?: pagerState.currentPageOffsetFraction
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (!state.editMode || editProgress < 0.99f) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = (1f - editProgress).coerceIn(0f, 1f)
                                translationY = editProgress * bottomSlidePx
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 10.dp)
                                .graphicsLayer {
                                    // Hide stationary pill only while Search container transform draws its own card;
                                    // in F4 the pill stays visible in `ton` color directly beneath the Recent Apps menu.
                                    // In G1 widget edit mode, fade the search pill to 30%.
                                    // Yalnız Arama kap dönüşümü kendi kartını çizerken gizle; G1 widget düzenlemede %30'a sol.
                                    alpha = if (searchOpenProgress() > 0.01f) 0f else widgetEditDimAlpha
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeSearchPagePill(
                                pageCount = displayPageCount,
                                currentPage = pagerState.currentPage.coerceIn(0, displayPageCount - 1),
                                pageOffsetFraction = effectivePageOffset,
                                isScrolling = pagerState.isScrollInProgress,
                                isRecentMenuOpen = state.recentAppsOpen,
                                onSearchClick = {
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                    } else if (!state.editMode) {
                                        onOpenSearch()
                                    }
                                },
                                onRecentHoldStart = {
                                    if (isEditingWidget) {
                                        onEvent(HomeEvent.DismissWidgetEdit)
                                    } else if (!state.editMode) {
                                        recentHoveredIndex = null
                                        onEvent(HomeEvent.OpenRecentApps)
                                    }
                                },
                                onRecentHoldMove = { rootPos ->
                                    val hit = recentMenuHitMap.hitIndex(rootPos)
                                    if (hit != recentHoveredIndex) {
                                        recentHoveredIndex = hit
                                        if (hit != null) haptics.tick()
                                    }
                                },
                                onRecentHoldRelease = { rootPos, everMoved ->
                                    val hit = recentMenuHitMap.hitIndex(rootPos)
                                    recentHoveredIndex = null
                                    if (hit != null) {
                                        val picked = recentMenuHitMap.entryAt(hit)
                                        if (picked != null) {
                                            onEvent(HomeEvent.LaunchApp(picked.first.key, picked.second))
                                        } else {
                                            onEvent(HomeEvent.DismissRecentApps)
                                        }
                                    } else if (everMoved) {
                                        // Finger moved outside the menu before release -> close menu.
                                        // Parmak menü dışına kayıp bırakıldı -> menüyü kapat.
                                        onEvent(HomeEvent.DismissRecentApps)
                                    }
                                    // If finger did not move at all -> leave menu open for tap selection.
                                    // Parmak hiç kıpırdamadan bırakıldıysa menü açık kalır.
                                },
                                onSelectPage = { targetPage ->
                                    if (!state.editMode) {
                                        pagerScope.launch {
                                            val clamped = targetPage.coerceIn(0, displayPageCount - 1)
                                            if (motion.animationsEnabled) {
                                                pagerState.animateScrollToPage(clamped)
                                            } else {
                                                pagerState.scrollToPage(clamped)
                                            }
                                        }
                                    }
                                },
                                onBoundsChanged = { bounds ->
                                    localPillBounds = bounds
                                    onSearchPillBoundsChanged(bounds)
                                },
                                previewScrollMode = previewPageOffsetFraction != null,
                            )
                        }

                        HomeFloatingPanel(
                            dockItems = state.dockItems,
                            iconStyle = state.iconStyle,
                            iconShape = state.iconShape,
                            iconCornerPercent = state.iconCornerPercent,
                            badgedPackages = state.badgedPackages,
                            dragState = activeDragState,
                            onDockBoundsChanged = { dragController?.dockBounds = it },
                            onDockClick = { slot, bounds ->
                                if (isEditingWidget) {
                                    onEvent(HomeEvent.DismissWidgetEdit)
                                } else if (!state.editMode) {
                                    onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                                }
                            },
                            onDockLongClick = { slot, anchor ->
                                if (isEditingWidget) {
                                    onEvent(HomeEvent.DismissWidgetEdit)
                                } else if (!state.editMode) {
                                    onEvent(
                                        HomeEvent.OpenAppMenu(
                                            placedItemId = slot.placedItemId,
                                            entry = slot.entry,
                                            isDock = true,
                                            anchor = anchor,
                                        ),
                                    )
                                    dragController?.armCandidate(
                                        item = DraggedItem.App(slot.placedItemId, slot.entry),
                                        originCell = HomeCell(HomeCell.DOCK_PAGE, slot.x, 0),
                                        anchorPointer = pointerRef.lastRootPosition,
                                        onPromote = { onEvent(HomeEvent.DismissAppMenu) },
                                    )
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                // F4 & G1: dock dims to 35% for Recent Apps and 30% during widget edit mode.
                                // F4 ve G1: dock Son Kullanılanlar'da %35'e, widget düzenlemede %30'a solar.
                                alpha = minOf(lerp(1f, 0.35f, effectiveRecentProgress()), widgetEditDimAlpha)
                            },
                        )
                    }
                }

                if (state.editMode || editProgress > 0.01f) {
                    EditModeBottomBar(
                        pageCount = displayPageCount,
                        currentPage = pagerState.currentPage.coerceIn(0, displayPageCount - 1),
                        selectedCount = state.selectedItemIds.size,
                        onWallpaper = onWallpaper,
                        onSelectPage = { targetPage ->
                            pagerScope.launch {
                                val clamped = targetPage.coerceIn(0, displayPageCount - 1)
                                if (motion.animationsEnabled) {
                                    pagerState.animateScrollToPage(clamped)
                                } else {
                                    pagerState.scrollToPage(clamped)
                                }
                            }
                        },
                        onOpenWallpaper = onOpenWallpaperStyle,
                        onOpenEffects = onOpenEffects,
                        onOpenWidgets = { onEvent(HomeEvent.OpenWidgetPicker) },
                        onOpenSettings = onOpenSettings,
                        onRemoveSelected = { onEvent(HomeEvent.RemoveSelectedItems) },
                        modifier = Modifier.graphicsLayer {
                            alpha = editProgress.coerceIn(0f, 1f)
                            translationY = (1f - editProgress) * bottomSlidePx
                        },
                    )
                }
            }
        }

        // Open folder overlay (F3): Samsung-style card + linearly coupled 60% scrim container transform.
        // Açık klasör katmanı (F3): Samsung tarzı kart ve doğrusal bağlı %60 perdeli kap dönüşümü.
        if (folderMounted && retainedFolder != null) {
            HomeFolderOverlay(
                visible = state.openFolder != null,
                folder = retainedFolder,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                iconSize = state.iconSize.dp.dp,
                badgedPackages = state.badgedPackages,
                layoutLocked = state.layoutLocked,
                onDismiss = { onEvent(HomeEvent.DismissFolder) },
                onExitFinished = {
                    if (state.openFolder == null) {
                        folderMounted = false
                    }
                },
                onRename = { newName -> onEvent(HomeEvent.RenameFolder(retainedFolder.placedItemId, newName)) },
                onAddAppClick = { onEvent(HomeEvent.OpenFolderAddPicker(retainedFolder.placedItemId)) },
                onAppClick = { key -> onEvent(HomeEvent.LaunchApp(key)) },
                onAppLongClick = { entry, anchor ->
                    onEvent(
                        HomeEvent.OpenAppMenu(
                            placedItemId = -1L,
                            entry = entry,
                            isDock = false,
                            anchor = anchor,
                            fromFolderId = retainedFolder.placedItemId,
                        ),
                    )
                    dragController?.armCandidate(
                        item = DraggedItem.App(
                            placedItemId = null,
                            entry = entry,
                            fromFolderId = retainedFolder.placedItemId,
                        ),
                        originCell = null,
                        anchorPointer = pointerRef.lastRootPosition,
                        onPromote = {
                            onEvent(HomeEvent.DismissAppMenu)
                            onEvent(HomeEvent.DismissFolder)
                        },
                    )
                },
            )
        }

        // "+ Add app" bottom sheet picker opened from inside an open folder (F3).
        // Açık klasör içindeki "+ Uygulama ekle" hapından açılan uygulama seçici alt sayfası (F3).
        FolderAppPickerOverlay(
            visible = state.folderAddPickerForId != null,
            candidates = state.folderAddCandidates,
            iconStyle = state.iconStyle,
            iconShape = state.iconShape,
            iconCornerPercent = state.iconCornerPercent,
            onPickApp = { key ->
                state.folderAddPickerForId?.let { id ->
                    onEvent(HomeEvent.PickAppForFolder(id, key))
                }
            },
            onDismiss = { onEvent(HomeEvent.DismissFolderAddPicker) },
        )

        // Vertical Recent 5 apps menu anchored above the Search pill (F4).
        // Ara hapının 12 dp üstünde açılan dikey Son 5 uygulama menüsü (F4).
        var recentAppsMounted by remember { mutableStateOf(state.recentAppsOpen) }
        if (state.recentAppsOpen) recentAppsMounted = true
        if (recentAppsMounted) {
            RecentAppsMenuOverlay(
                visible = state.recentAppsOpen,
                sourceBounds = localPillBounds,
                apps = state.recentApps,
                highlightedIndex = previewRecentHighlightedIndex ?: recentHoveredIndex,
                hitMap = recentMenuHitMap,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                badgedPackages = state.badgedPackages,
                onProgressChanged = { recentAppsOpenProgress.floatValue = it },
                onDismiss = { onEvent(HomeEvent.DismissRecentApps) },
                onExitFinished = {
                    if (!state.recentAppsOpen) {
                        recentAppsMounted = false
                        recentAppsOpenProgress.floatValue = 0f
                    }
                },
                onAppClick = { key, bounds -> onEvent(HomeEvent.LaunchApp(key, bounds)) },
            )
        }

        // App long-press menu overlay (icon lifted ×1.1 + shadow above scrim, popup from icon).
        // Uygulama uzun basma menüsü (simge ×1.1 kalkar + gölge, menü simgeden açılır).
        val retainedAppMenu = rememberRetained(state.appMenu)
        var appMenuMounted by remember { mutableStateOf(false) }
        if (state.appMenu != null) appMenuMounted = true
        if (appMenuMounted && retainedAppMenu != null) {
            HomeAppMenuOverlay(
                visible = state.appMenu != null,
                state = retainedAppMenu,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                iconSize = state.iconSize.dp.dp,
                showLabels = state.showLabels,
                layoutLocked = state.layoutLocked,
                onWallpaper = onWallpaper,
                onDismiss = { onEvent(HomeEvent.DismissAppMenu) },
                onExitFinished = { if (state.appMenu == null) appMenuMounted = false },
                onShortcutClick = { shortcut -> onEvent(HomeEvent.LaunchShortcut(shortcut)) },
                onAppInfo = { key -> onEvent(HomeEvent.OpenAppInfo(key)) },
                onRemove = { id ->
                    val folderId = retainedAppMenu.fromFolderId
                    if (folderId != null) {
                        onEvent(HomeEvent.RemoveAppFromFolder(folderId, retainedAppMenu.entry.key, targetCell = null))
                    } else {
                        onEvent(HomeEvent.RemoveFromHome(id))
                    }
                },
                onUninstallOrDisable = { key, isSystem ->
                    onEvent(HomeEvent.UninstallOrDisable(key, isSystem))
                },
            )
        }

        // Folder long-press menu overlay (rename, 1×1 ↔ 2×2 size toggle, remove).
        // Klasör uzun basma menüsü (yeniden adlandır, 1×1 ↔ 2×2 boyut değişimi, ekrandan al).
        val retainedFolderMenu = rememberRetained(state.folderMenu)
        var folderMenuMounted by remember { mutableStateOf(false) }
        if (state.folderMenu != null) folderMenuMounted = true
        if (folderMenuMounted && retainedFolderMenu != null) {
            HomeFolderMenuOverlay(
                visible = state.folderMenu != null,
                state = retainedFolderMenu,
                layoutLocked = state.layoutLocked,
                onDismiss = { onEvent(HomeEvent.DismissFolderMenu) },
                onExitFinished = { if (state.folderMenu == null) folderMenuMounted = false },
                onRename = {
                    val slot = state.pages.asSequence()
                        .flatten()
                        .filterIsInstance<HomeGridSlot.Folder>()
                        .firstOrNull { it.placedItemId == retainedFolderMenu.placedItemId }
                    if (slot != null) {
                        onEvent(HomeEvent.OpenFolder(slot, anchor = retainedFolderMenu.anchor, startEditing = true))
                    } else {
                        onEvent(HomeEvent.DismissFolderMenu)
                    }
                },
                onResize = { sx, sy ->
                    onEvent(HomeEvent.ResizeFolder(retainedFolderMenu.placedItemId, sx, sy))
                },
                onRemove = { onEvent(HomeEvent.RemoveFromHome(retainedFolderMenu.placedItemId)) },
            )
        }

        // Per-widget settings bottom sheet (G4): live-updates widget options and Music size.
        // Widget başına ayar alt sayfası (G4): widget ayarlarını ve Müzik boyutunu canlı günceller.
        val settingsWidgetSlot = state.widgetSettingsId?.let { id ->
            state.pages.asSequence()
                .flatten()
                .filterIsInstance<HomeGridSlot.Widget>()
                .firstOrNull { it.placedItemId == id }
        }
        val retainedSettingsWidget = rememberRetained(settingsWidgetSlot)
        WidgetSettingsOverlay(
            visible = settingsWidgetSlot != null,
            slot = retainedSettingsWidget,
            systemIs24Hour = widgetStates.clock.is24HourSystem,
            onUpdateOptions = { id, opts -> onEvent(HomeEvent.UpdateWidgetOptions(id, opts)) },
            onResizeWidget = { id, targetKind, sx, sy ->
                onEvent(HomeEvent.ResizeWidgetSpan(id, targetKind, sx, sy, allowRelocateOrigin = true, keepEditing = false))
            },
            onDismiss = { onEvent(HomeEvent.DismissWidgetSettings) },
            onEnableGlanceWeather = { id, opts -> onEvent(HomeEvent.EnableGlanceWeather(id, opts)) },
            onPickPhotos = { onEvent(HomeEvent.Photo(PhotoAction.PickPhotos)) },
            onTimerDurationChange = { mins -> onEvent(HomeEvent.SetTimerDuration(mins)) },
        )

        // H3 Quick Note bottom-sheet editor / H3 Hızlı Not alt sayfa düzenleyicisi
        val retainedNote = rememberRetained(state.editingNote)
        NoteEditorOverlay(
            visible = state.editingNote != null,
            initialText = retainedNote?.text.orEmpty(),
            onSave = { updated ->
                retainedNote?.let { onEvent(HomeEvent.SaveNoteText(it.placedItemId, updated)) }
            },
            onDismiss = { onEvent(HomeEvent.DismissNoteEditor) },
        )

        // H5 Weather internet consent bottom sheet / H5 Hava internet bildirimi alt sayfası
        NetworkNoticeSheet(
            visible = state.weatherNetworkNoticeOpen,
            bodyText = stringResource(DesignR.string.network_notice_weather_body),
            onContinue = { onEvent(HomeEvent.ConfirmWeatherNotice) },
            onDismiss = { onEvent(HomeEvent.DismissWeatherNotice) },
        )

        WidgetPickerOverlay(
            widgetStates = widgetStates,
            errorMessage = if (state.noSpaceBannerVisible) stringResource(R.string.widget_no_space) else null,
            onSelect = { kind ->
                onEvent(HomeEvent.AddWidget(kind, page = pagerState.currentPage.coerceIn(0, basePageCount - 1)))
            },
            onDismiss = { onEvent(HomeEvent.DismissWidgetPicker) },
            visible = state.widgetPickerOpen,
        )

        // Topmost floating dragged item preview (24 dp above pointer, graphicsLayer only).
        // En üstte parmağın 24 dp üstünde yüzen sürüklenen öğe önizlemesi (yalnız graphicsLayer).
        if (activeDragState != null && !isResizingWidget) {
            FloatingDraggedItemLayer(
                dragState = activeDragState,
                widgetStates = widgetStates,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                iconSize = state.iconSize.dp.dp,
                cellWidth = measuredCellWidth,
                cellHeight = measuredCellHeight,
                colGap = WidgetDimensions.ColumnGap,
                rowGap = WidgetDimensions.RowGap,
            )
        }
    }
}

@Composable
private fun DefaultHomePromptCard(
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RubyTheme.corners.shape(20.dp),
        color = colors.yuzey2,
        border = BorderStroke(1.dp, colors.kenar),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onSetDefault)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_default_prompt_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_default_prompt_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.vurgu,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Close,
                    contentDescription = stringResource(DesignR.string.close),
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Multi-cell home grid for one page: renders empty cell dots and dashed frames during drag,
 * spring-animated reflow offsets for displaced neighbors, 1×1 icons/folders, 2×2 category folder
 * boxes, and multi-cell widgets with optional resize handles.
 *
 * Tek sayfa için çok hücreli ana ekran ızgarası: sürükleme sırasında boş hücre noktaları ve kesik
 * çerçeveler, yer değiştiren komşular için yaylı offset animasyonları, 1×1 simge/klasörler,
 * 2×2 kategori klasör kutuları ve boyut tutamaçlı widget'lar çizer.
 */
@Composable
private fun HomeGridArea(
    pageIndex: Int,
    columns: Int,
    rows: Int,
    items: List<HomeGridSlot>,
    widgetStates: HomeWidgetsUiState,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabels: Boolean,
    badgedPackages: Set<String>,
    layoutLocked: Boolean,
    onWallpaper: Boolean,
    editMode: Boolean,
    editProgress: Float,
    pageScale: Float,
    selectedItemIds: Set<Long>,
    newlyAddedWidgetId: Long?,
    removingWidgetIds: Set<Long>,
    editingWidgetId: Long?,
    widgetEditDimAlpha: Float,
    wallpaperVibrantColor: Color?,
    overlaysOpen: Boolean,
    hiddenFolderId: Long?,
    dragState: HomeDragUiState?,
    onGridBoundsChanged: (ComposeRect) -> Unit,
    onCellMetricsMeasured: (Dp, Dp) -> Unit,
    onDismissWidgetEdit: () -> Unit,
    onRemoveWidget: (Long) -> Unit,
    onOpenWidgetSettings: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAppClick: (HomeGridSlot.App, Rect?) -> Unit,
    onAppLongClick: (HomeGridSlot.App, MenuAnchor) -> Unit,
    onFolderClick: (HomeGridSlot.Folder, MenuAnchor?) -> Unit,
    onFolderLongClick: (HomeGridSlot.Folder, MenuAnchor) -> Unit,
    onWidgetLongClick: (HomeGridSlot.Widget, MenuAnchor) -> Unit,
    onStartWidgetResize: (HomeGridSlot.Widget, Offset) -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val colGap = WidgetDimensions.ColumnGap
    val rowGap = WidgetDimensions.RowGap
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val isDragging = dragState != null && dragState.widgetResize == null
    val widgetResize = dragState?.widgetResize

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        val gridWidth = maxWidth
        val cellWidth = (gridWidth - colGap * (columns - 1)) / columns
        val naturalGridHeight = WidgetDimensions.CellHeight * rows + rowGap * (rows - 1)
        val cellHeight = if (maxHeight < naturalGridHeight) {
            ((maxHeight - rowGap * (rows - 1)) / rows).coerceAtLeast(64.dp)
        } else {
            WidgetDimensions.CellHeight
        }
        val totalHeight = cellHeight * rows + rowGap * (rows - 1)
        // Shrink the icon (not the label) when the row is short or the system font is large.
        // Satır kısaysa ya da sistem yazısı büyükse etiketi değil simgeyi küçült.
        val cellIconSize = AppIconDefaults.fittedIconSize(cellHeight, iconSize, showLabels, density)

        SideEffect {
            onCellMetricsMeasured(cellWidth, cellHeight)
        }

        val cellWidthPx = with(density) { cellWidth.toPx() }
        val cellHeightPx = with(density) { cellHeight.toPx() }
        val colGapPx = with(density) { colGap.toPx() }
        val rowGapPx = with(density) { rowGap.toPx() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
                .onGloballyPositioned { coords -> onGridBoundsChanged(coords.boundsInRoot()) },
        ) {
            // 1a. Edit-mode empty cell frames (D1): fade in over every unoccupied grid cell.
            // 1a. Düzenleme modu boş hücre çerçeveleri (D1): her boş hücrede solmayla belirir.
            if (editProgress > 0.01f && !isDragging) {
                val occupied = HashSet<Pair<Int, Int>>()
                for (slot in items) {
                    for (dx in 0 until slot.spanX) {
                        for (dy in 0 until slot.spanY) {
                            occupied += (slot.x + dx) to (slot.y + dy)
                        }
                    }
                }
                for (y in 0 until rows) {
                    for (x in 0 until columns) {
                        if ((x to y) !in occupied) {
                            val left = (cellWidth + colGap) * x
                            val top = (cellHeight + rowGap) * y
                            Box(
                                modifier = Modifier
                                    .offset(x = left, y = top)
                                    .size(width = cellWidth, height = cellHeight)
                                    .graphicsLayer { alpha = editProgress },
                                contentAlignment = Alignment.Center,
                            ) {
                                EditEmptyCellFrame(
                                    iconSize = cellIconSize,
                                    iconShape = iconShape,
                                    iconCornerPercent = iconCornerPercent,
                                    showLabel = showLabels,
                                )
                            }
                        }
                    }
                }
            }

            // 1b. Drag background guides: empty-cell dots (4 dp yazi 28%) + dashed origin & target frames.
            // 1b. Sürükleme kılavuzları: boş hücre noktaları (4 dp yazi %28) + kesik başlangıç/hedef çerçeveleri.
            if (isDragging) {
                val draggedId = dragState.item.placedItemId
                val occupied = HashSet<Pair<Int, Int>>()
                for (slot in items) {
                    if (slot.placedItemId == draggedId) continue
                    val reflowCell = dragState.reflowOffsets[slot.placedItemId]
                    val sx = if (reflowCell != null && reflowCell.page == pageIndex) reflowCell.x else slot.x
                    val sy = if (reflowCell != null && reflowCell.page == pageIndex) reflowCell.y else slot.y
                    for (dx in 0 until slot.spanX) {
                        for (dy in 0 until slot.spanY) {
                            occupied += (sx + dx) to (sy + dy)
                        }
                    }
                }
                for (y in 0 until rows) {
                    for (x in 0 until columns) {
                        if ((x to y) !in occupied) {
                            val left = (cellWidth + colGap) * x
                            val top = (cellHeight + rowGap) * y
                            Box(
                                modifier = Modifier
                                    .offset(x = left, y = top)
                                    .size(width = cellWidth, height = cellHeight),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyCellDot()
                            }
                        }
                    }
                }

                // Origin dashed frame on this page. / Bu sayfadaki başlangıç kesik çerçevesi.
                val origin = dragState.originCell
                if (origin != null && origin.page == pageIndex) {
                    val left = (cellWidth + colGap) * origin.x
                    val top = (cellHeight + rowGap) * origin.y
                    val w = cellWidth * dragState.item.spanX + colGap * (dragState.item.spanX - 1)
                    val h = cellHeight * dragState.item.spanY + rowGap * (dragState.item.spanY - 1)
                    DashedCellFrame(
                        valid = true,
                        modifier = Modifier
                            .offset(x = left, y = top)
                            .size(width = w, height = h),
                    )
                }

                // Target dashed frame (omitted while folder hint ring is active).
                // Hedef kesik çerçevesi (klasör halkası etkinken gösterilmez).
                val target = dragState.targetCell
                if (target != null && target.page == pageIndex && dragState.folderHint == null) {
                    val left = (cellWidth + colGap) * target.x
                    val top = (cellHeight + rowGap) * target.y
                    val w = cellWidth * dragState.item.spanX + colGap * (dragState.item.spanX - 1)
                    val h = cellHeight * dragState.item.spanY + rowGap * (dragState.item.spanY - 1)
                    DashedCellFrame(
                        valid = dragState.isTargetValid,
                        modifier = Modifier
                            .offset(x = left, y = top)
                            .size(width = w, height = h),
                    )
                }
            }

            // 2. Placed items (with spring-animated reflow offsets for displaced neighbors).
            // 2. Yerleştirilmiş öğeler (yer değiştiren komşular için yaylı offset animasyonlu).
            val folderHint = dragState?.folderHint
            items.forEach { slot ->
                key(slot.placedItemId) {
                    val reflowCell = dragState?.reflowOffsets?.get(slot.placedItemId)
                    val effectiveX = if (reflowCell != null && reflowCell.page == pageIndex) reflowCell.x else slot.x
                    val effectiveY = if (reflowCell != null && reflowCell.page == pageIndex) reflowCell.y else slot.y
                    val isBeingDragged = isDragging && dragState.item.placedItemId == slot.placedItemId
                    val isResizingThis = widgetResize != null && widgetResize.placedItemId == slot.placedItemId
                    val isEditingThis = slot is HomeGridSlot.Widget &&
                        (slot.placedItemId == editingWidgetId || isResizingThis)

                    val displaySpanX = if (isResizingThis) widgetResize.previewSpanX else slot.spanX
                    val displaySpanY = if (isResizingThis) widgetResize.previewSpanY else slot.spanY
                    val snappedWidth = cellWidth * displaySpanX + colGap * (displaySpanX - 1)
                    val snappedHeight = cellHeight * displaySpanY + rowGap * (displaySpanY - 1)

                    // Spring-animate size transitions when snapping on release; follow pointer 1:1 while resizing.
                    // Bırakınca en yakın boyuta yayla otur; sürüklerken parmağı 1:1 izle.
                    val animatedWidth by animateDpAsState(
                        targetValue = snappedWidth,
                        animationSpec = motion.springSpec(),
                        label = "gridSlotWidth",
                    )
                    val animatedHeight by animateDpAsState(
                        targetValue = snappedHeight,
                        animationSpec = motion.springSpec(),
                        label = "gridSlotHeight",
                    )
                    val liveWidthDp = if (isResizingThis && widgetResize.liveWidthPx != null) {
                        with(density) { widgetResize.liveWidthPx.toDp() }
                    } else {
                        animatedWidth
                    }
                    val liveHeightDp = if (isResizingThis && widgetResize.liveHeightPx != null) {
                        with(density) { widgetResize.liveHeightPx.toDp() }
                    } else {
                        animatedHeight
                    }

                    val targetPxX = ((cellWidthPx + colGapPx) * effectiveX).roundToInt()
                    val targetPxY = ((cellHeightPx + rowGapPx) * effectiveY).roundToInt()
                    val animatedOffset by animateIntOffsetAsState(
                        targetValue = IntOffset(targetPxX, targetPxY),
                        animationSpec = motion.springSpec(),
                        label = "gridSlotReflow",
                    )

                    val isFolderTarget = folderHint != null &&
                        folderHint.targetItemId == slot.placedItemId &&
                        folderHint.targetCell.page == pageIndex

                    val itemAlpha = when {
                        isBeingDragged || slot.placedItemId == hiddenFolderId -> 0f
                        editingWidgetId != null && !isEditingThis -> widgetEditDimAlpha
                        else -> 1f
                    }

                    // Dashed grid cells covered by the active resize target (G2), drawn behind the widget.
                    // Boyutlandırma hedefinin kapsadığı kesik çizgili ızgara hücreleri (G2), widget'ın altında.
                    if (isResizingThis) {
                        WidgetResizeCellsOverlay(
                            spanX = widgetResize.previewSpanX,
                            spanY = widgetResize.previewSpanY,
                            cellWidth = cellWidth,
                            cellHeight = cellHeight,
                            colGap = colGap,
                            rowGap = rowGap,
                            valid = widgetResize.fits,
                            modifier = Modifier
                                .zIndex(8f)
                                .offset { animatedOffset },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .zIndex(if (isEditingThis) 10f else 0f)
                            .offset { animatedOffset }
                            .size(width = liveWidthDp, height = liveHeightDp)
                            .graphicsLayer { alpha = itemAlpha },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isFolderTarget) {
                            FolderDropRing(size = cellIconSize + 16.dp)
                        }

                        val isSelected = slot.placedItemId in selectedItemIds
                        val showSelectionBadge = editProgress > 0.01f && !isDragging
                        when (slot) {
                            is HomeGridSlot.App -> GridAppCell(
                                slot = slot,
                                iconStyle = iconStyle,
                                iconShape = iconShape,
                                iconCornerPercent = iconCornerPercent,
                                iconSize = cellIconSize,
                                showLabel = showLabels,
                                hasBadge = !editMode && slot.entry.key.packageName in badgedPackages,
                                onWallpaper = onWallpaper,
                                showSelectionBadge = showSelectionBadge,
                                selectionAlpha = editProgress,
                                pageScale = pageScale,
                                isSelected = isSelected,
                                onClick = { bounds -> onAppClick(slot, bounds) },
                                onLongClick = { anchor -> onAppLongClick(slot, anchor) },
                            )

                            is HomeGridSlot.Folder -> if (slot.spanX >= 2 && slot.spanY >= 2) {
                                GridFolderBoxCell(
                                    slot = slot,
                                    iconStyle = iconStyle,
                                    iconShape = iconShape,
                                    iconCornerPercent = iconCornerPercent,
                                    showSelectionBadge = showSelectionBadge,
                                    selectionAlpha = editProgress,
                                    pageScale = pageScale,
                                    isSelected = isSelected,
                                    onClick = { anchor -> onFolderClick(slot, anchor) },
                                    onLongClick = { anchor -> onFolderLongClick(slot, anchor) },
                                )
                            } else {
                                GridFolderIconCell(
                                    slot = slot,
                                    iconStyle = iconStyle,
                                    iconShape = iconShape,
                                    iconCornerPercent = iconCornerPercent,
                                    iconSize = cellIconSize,
                                    showLabel = showLabels,
                                    showSelectionBadge = showSelectionBadge,
                                    selectionAlpha = editProgress,
                                    pageScale = pageScale,
                                    isSelected = isSelected,
                                    onClick = { anchor -> onFolderClick(slot, anchor) },
                                    onLongClick = { anchor -> onFolderLongClick(slot, anchor) },
                                )
                            }

                            is HomeGridSlot.Widget -> GridWidgetCell(
                                slot = slot,
                                widgetStates = widgetStates,
                                wallpaperVibrantColor = wallpaperVibrantColor,
                                onWallpaper = onWallpaper,
                                isNewlyAdded = slot.placedItemId == newlyAddedWidgetId,
                                isRemoving = slot.placedItemId in removingWidgetIds,
                                isEditingThis = isEditingThis,
                                anyWidgetEditing = editingWidgetId != null,
                                // Allow long-pressing widgets even when layoutLocked so Ayarla stays reachable (G1).
                                // Düzen kilitliyken bile Ayarla'ya ulaşılabilsin diye widget uzun basmaya izin ver (G1).
                                longPressEnabled = (!overlaysOpen || isEditingThis) && dragState == null,
                                editMode = editMode,
                                showSelectionBadge = showSelectionBadge,
                                selectionAlpha = editProgress,
                                pageScale = pageScale,
                                isSelected = isSelected,
                                onDismissWidgetEdit = onDismissWidgetEdit,
                                onToggleSelect = { onToggleSelect(slot.placedItemId) },
                                onLongClick = { anchor -> onWidgetLongClick(slot, anchor) },
                                onEvent = onEvent,
                            )
                        }
                    }

                    // G1/G2 in-place editing frame (8 dp outset), top-left pill and bottom-right arc handle.
                    // G1/G2 yerinde düzenleme çerçevesi (8 dp dışarıda), sol üst hap ve sağ alt yay tutamacı.
                    if (isEditingThis && slot is HomeGridSlot.Widget) {
                        val outsetPx = with(density) { WIDGET_EDIT_OUTSET.roundToPx() }
                        WidgetEditFrameChrome(
                            spanX = displaySpanX,
                            spanY = displaySpanY,
                            isResizing = isResizingThis,
                            valid = if (isResizingThis) widgetResize.fits else true,
                            resizable = slot.kind.spanBounds().isResizable,
                            layoutLocked = layoutLocked,
                            onRemove = { onRemoveWidget(slot.placedItemId) },
                            onOpenSettings = { onOpenWidgetSettings(slot.placedItemId) },
                            onStartResize = { pos -> onStartWidgetResize(slot, pos) },
                            modifier = Modifier
                                .zIndex(12f)
                                .offset { IntOffset(animatedOffset.x - outsetPx, animatedOffset.y - outsetPx) }
                                .size(
                                    width = liveWidthDp + WIDGET_EDIT_OUTSET * 2,
                                    height = liveHeightDp + WIDGET_EDIT_OUTSET * 2,
                                ),
                        )
                    }
                }
            }

            // 3. Folder creation / add pill above the target cell.
            // 3. Hedef hücrenin üstünde "Klasör oluştur" / "Klasöre ekle" hapı.
            if (folderHint != null && folderHint.targetCell.page == pageIndex) {
                val pillCenterX = ((cellWidthPx + colGapPx) * folderHint.targetCell.x + cellWidthPx * 0.5f).roundToInt()
                val pillTopY = (((cellHeightPx + rowGapPx) * folderHint.targetCell.y) - with(density) { FOLDER_PILL_LIFT.toPx() })
                    .roundToInt()
                    .coerceAtLeast(0)
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pillCenterX - with(density) { 64.dp.roundToPx() }).coerceAtLeast(0), pillTopY) },
                ) {
                    FolderDropHintPill(kind = folderHint.kind)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridWidgetCell(
    slot: HomeGridSlot.Widget,
    widgetStates: HomeWidgetsUiState,
    wallpaperVibrantColor: Color?,
    onWallpaper: Boolean,
    isNewlyAdded: Boolean,
    isRemoving: Boolean,
    isEditingThis: Boolean,
    anyWidgetEditing: Boolean,
    longPressEnabled: Boolean,
    editMode: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    pageScale: Float,
    isSelected: Boolean,
    onDismissWidgetEdit: () -> Unit,
    onToggleSelect: () -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val motion = RubyTheme.motion
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    var appeared by remember(slot.placedItemId) {
        mutableStateOf(!isNewlyAdded || !motion.animationsEnabled)
    }

    LaunchedEffect(slot.placedItemId) {
        if (!appeared) appeared = true
    }

    val visible = appeared && !isRemoving
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = motion.tweenSpec(WIDGET_TRANSITION_MS),
        label = "widgetScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = motion.tweenSpec(WIDGET_TRANSITION_MS),
        label = "widgetAlpha",
    )

    val triggerLongPress = remember(onLongClick) {
        { anchor?.let(onLongClick); Unit }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
            }
            .widgetLongPress(enabled = longPressEnabled && !editMode, onLongPress = triggerLongPress),
    ) {
        val fill = Modifier.fillMaxSize()
        when (slot.kind) {
            WidgetKind.GLANCE -> GlanceWidget(
                state = widgetStates.glance,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Glance(it)) } },
                options = slot.options.toGlanceWidgetOptions(),
                onWallpaper = onWallpaper,
                modifier = fill,
            )

            WidgetKind.MUSIC -> MusicWidget(
                state = widgetStates.music,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Music(it)) } },
                options = slot.options.toMusicWidgetOptions(),
                modifier = fill,
            )

            WidgetKind.MUSIC_COMPACT -> MusicCompactWidget(
                state = widgetStates.music,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Music(it)) } },
                options = slot.options.toMusicWidgetOptions(),
                modifier = fill,
            )

            WidgetKind.AGENDA -> AgendaWidget(
                state = widgetStates.agenda,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Agenda(it)) } },
                modifier = fill,
            )

            WidgetKind.CALENDAR_MONTH -> CalendarMonthWidget(
                state = widgetStates.calendarMonth,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Agenda(it)) } },
                modifier = fill,
            )

            WidgetKind.CLOCK -> ClockWidget(
                state = widgetStates.clock,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Clock(it)) } },
                options = slot.options.toClockWidgetOptions(),
                wallpaperVibrantColor = wallpaperVibrantColor,
                modifier = fill,
            )

            WidgetKind.WEATHER -> WeatherWidget(
                state = widgetStates.weather,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Weather(it)) } },
                options = slot.options.toWeatherWidgetOptions(),
                modifier = fill,
            )

            WidgetKind.PHOTO -> PhotoWidget(
                state = widgetStates.photo,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Photo(it)) } },
                options = slot.options.toPhotoWidgetOptions(),
                modifier = fill,
            )

            WidgetKind.BATTERY -> BatteryWidget(
                state = widgetStates.battery,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Battery(it)) } },
                options = slot.options.toBatteryWidgetOptions(),
                modifier = fill,
            )

            WidgetKind.NOTE -> NoteWidget(
                placedItemId = slot.placedItemId,
                options = slot.options.toNoteWidgetOptions(),
                onAction = remember(onEvent) { { onEvent(HomeEvent.Note(it)) } },
                modifier = fill,
            )

            WidgetKind.TIMER -> TimerWidget(
                state = widgetStates.timer,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Timer(it)) } },
                modifier = fill,
            )

            WidgetKind.STORAGE -> StorageWidget(
                state = widgetStates.storage,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Storage(it)) } },
                modifier = fill,
            )

            WidgetKind.QUICK -> QuickWidget(
                state = widgetStates.quick,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Quick(it)) } },
                modifier = fill,
            )

            WidgetKind.CONTACTS -> ContactsWidget(
                state = widgetStates.contacts,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Contacts(it)) } },
                modifier = fill,
            )
        }

        // While another widget is in G1 edit mode, tapping this dimmed widget dismisses edit mode
        // instead of triggering internal widget controls.
        // Başka bir widget G1 düzenleme durumundayken bu soluk widget'a dokunmak düzenlemeyi kapatır.
        if (anyWidgetEditing && !editMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = if (isEditingThis) ({}) else onDismissWidgetEdit,
                    ),
            )
        }

        // In edit mode, intercept taps so tapping anywhere on a widget toggles selection instead of
        // firing internal widget buttons, while long-press starts dragging.
        // Düzenleme modunda widget içi düğmeler yerine tüm dokunuşlar seçimi açıp kapatır;
        // uzun basma sürüklemeyi başlatır.
        if (editMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleSelect,
                        onLongClick = if (longPressEnabled) {
                            { anchor?.let(onLongClick) }
                        } else {
                            null
                        },
                    ),
            )
        }

        if (showSelectionBadge) {
            EditSelectionBadge(
                selected = isSelected,
                alpha = selectionAlpha,
                pageScale = pageScale,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp),
            )
        }
    }
}

/**
 * Observes long-press on [PointerEventPass.Initial] without interfering with normal taps inside
 * widgets or pager/vertical drag gestures on the home screen.
 *
 * Widget içi normal dokunuşları ve ana ekran kaydırmalarını bozmadan [PointerEventPass.Initial]
 * aşamasında uzun basmayı algılar.
 */
private fun Modifier.widgetLongPress(
    enabled: Boolean,
    onLongPress: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            var movedOrReleased = false
            val timedOut = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        movedOrReleased = true
                        break
                    }
                    if ((change.position - down.position).getDistance() > slop) {
                        movedOrReleased = true
                        break
                    }
                }
                false
            } == null

            if (timedOut && !movedOrReleased) {
                onLongPress()
            }
        }
    }
}

@Composable
private fun rememberHomeLabelShadow(): Shadow {
    val density = LocalDensity.current
    return remember(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    }
}

@Composable
private fun GridAppCell(
    slot: HomeGridSlot.App,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabel: Boolean,
    hasBadge: Boolean,
    onWallpaper: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    pageScale: Float,
    isSelected: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    val labelShadow = rememberHomeLabelShadow()
    Box(contentAlignment = Alignment.TopCenter) {
        AppIcon(
            key = slot.entry.key,
            label = slot.entry.label,
            style = iconStyle,
            onClick = {
                val rect = anchor?.let {
                    Rect(it.left.roundToInt(), it.top.roundToInt(), it.right.roundToInt(), it.bottom.roundToInt())
                }
                onClick(rect)
            },
            onLongClick = {
                anchor?.let(onLongClick)
            },
            showLabel = showLabel,
            onWallpaper = onWallpaper,
            iconShape = iconShape,
            cornerPercent = iconCornerPercent,
            iconSize = iconSize,
            badge = hasBadge,
            labelShadow = labelShadow,
            modifier = Modifier.onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
            },
        )
        if (showSelectionBadge) {
            // Anchor selection badge directly on the top-right corner of the icon square (above cell padding).
            // Seçim dairesini doğrudan simge karesinin sağ üst köşesine hizala.
            val iconHalfOffset = iconSize / 2
            EditSelectionBadge(
                selected = isSelected,
                alpha = selectionAlpha,
                pageScale = pageScale,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = iconHalfOffset - 4.dp, y = (-2).dp),
            )
        }
    }
}

/**
 * Samsung-style 1×1 closed folder (F1, v6): badge-sized `zemin` 50% tile with 1 dp `yazi` 10%
 * border, `iconCornerPercent` corners, centered 3×3 mini app icons (up to 9) and shadowed label.
 *
 * Samsung tarzı 1×1 kapalı klasör (F1, v6): rozet boyunda `zemin` %50 kutu, 1 dp `yazi` %10
 * çerçeve, `iconCornerPercent` köşe, ortalı 3×3 mini simgeler (ilk 9) ve gölgeli ad.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridFolderIconCell(
    slot: HomeGridSlot.Folder,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabel: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    pageScale: Float,
    isSelected: Boolean,
    onClick: (MenuAnchor?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    // Tap opens from the container's own bounds (tile or box, not the label) so the open folder grows
    // out of exactly that shape. Long-press menus keep using the whole cell.
    // Dokunuş kabın kendi sınırlarından açılır (ad değil, simge ya da kutu); açık klasör tam o şekilden
    // büyür. Uzun basma menüleri bütün hücreyi kullanmaya devam eder.
    var containerAnchor by remember { mutableStateOf<MenuAnchor?>(null) }
    val title = slot.name.ifBlank { stringResource(R.string.home_folder_untitled) }
    val labelShadow = rememberHomeLabelShadow()
    val miniSize = iconSize * SAMSUNG_FOLDER_MINI_RATIO
    val miniGap = iconSize * SAMSUNG_FOLDER_GAP_RATIO

    Box(contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .width(AppIconDefaults.CellWidth)
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInRoot()
                    anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                }
                .clip(RubyTheme.corners.shape(16.dp))
                .combinedClickable(
                    onClick = { onClick(containerAnchor ?: anchor) },
                    onLongClick = { anchor?.let(onLongClick) },
                )
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RubySurface(
                modifier = Modifier
                    .size(iconSize)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        containerAnchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                    },
                role = SurfaceRole.FOREGROUND,
                shape = iconShape.toComposeShape(iconCornerPercent),
                color = colors.yuzey2,
                baseAlpha = FOLDER_GLASS_ALPHA,
                borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.yazi.copy(alpha = 0.10f)),
            ) {
                FolderPreviewIcons(
                    apps = slot.apps.take(9),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = miniSize,
                    gap = miniGap,
                )
            }
            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                WallpaperLabel(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                    ),
                    onWallpaper = true,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        if (showSelectionBadge) {
            val iconHalfOffset = iconSize / 2
            EditSelectionBadge(
                selected = isSelected,
                alpha = selectionAlpha,
                pageScale = pageScale,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = iconHalfOffset - 4.dp, y = (-2).dp),
            )
        }
    }
}

/**
 * Samsung-style 2×2 large closed folder box (F1, v6): same translucent `zemin` 50% surface and
 * 1 dp `yazi` 10% border as 1×1 folders, holding a larger centered 3×3 mini icon grid (up to 9)
 * with shadowed folder name centered underneath.
 *
 * Samsung tarzı 2×2 büyük kapalı klasör kutusu (F1, v6): 1×1 klasörle aynı `zemin` %50 zemin ve
 * 1 dp `yazi` %10 çerçeve; içinde daha büyük ortalı 3×3 mini simge ızgarası (ilk 9) ve altta gölgeli ad.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridFolderBoxCell(
    slot: HomeGridSlot.Folder,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    pageScale: Float,
    isSelected: Boolean,
    onClick: (MenuAnchor?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    val boxShape = RubyTheme.corners.shape(32.dp)
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    var containerAnchor by remember { mutableStateOf<MenuAnchor?>(null) }
    val title = slot.name.ifBlank { stringResource(R.string.home_folder_untitled) }
    val labelShadow = rememberHomeLabelShadow()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInRoot()
                    anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                }
                .clip(boxShape)
                .combinedClickable(
                    onClick = { onClick(containerAnchor ?: anchor) },
                    onLongClick = { anchor?.let(onLongClick) },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RubySurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        containerAnchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                    },
                role = SurfaceRole.FOREGROUND,
                shape = boxShape,
                color = colors.yuzey2,
                baseAlpha = FOLDER_GLASS_ALPHA,
                borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.yazi.copy(alpha = 0.10f)),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val boxSide = minOf(maxWidth, maxHeight)
                    FolderPreviewIcons(
                        apps = slot.apps.take(9),
                        iconStyle = iconStyle,
                        iconShape = iconShape,
                        iconCornerPercent = iconCornerPercent,
                        miniSize = boxSide * SAMSUNG_FOLDER_MINI_RATIO,
                        gap = boxSide * SAMSUNG_FOLDER_GAP_RATIO,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            WallpaperLabel(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi,
                ),
                onWallpaper = true,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
        if (showSelectionBadge) {
            EditSelectionBadge(
                selected = isSelected,
                alpha = selectionAlpha,
                pageScale = pageScale,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp),
            )
        }
    }
}

private const val WIDGET_TRANSITION_MS = 200
private val WIDGET_EDIT_OUTSET = 8.dp
private const val EDIT_PAGE_SCALE = 0.84f
private val EDIT_CARD_GAP = 14.dp
private val EDIT_CARD_LIFT = 10.dp

// Lift of the folder hint pill above the target cell top: the dragged icon floats 24 dp above the finger,
// so the pill must clear it instead of hiding under it.
// Klasör ipucu hapının hedef hücre üstünden yüksekliği: sürüklenen simge parmağın 24 dp üstünde durduğu
// için hap onun altında kalmamalı, üstünden geçmeli.
private val FOLDER_PILL_LIFT = 60.dp
