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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Shadow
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.component.rememberRetained
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.home.vm.HomeEvent
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeUiState
import com.shurai.ruby.feature.home.vm.HomeViewModel
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.widget.AgendaAction
import com.shurai.ruby.feature.home.widget.AgendaWidget
import com.shurai.ruby.feature.home.widget.BatteryWidget
import com.shurai.ruby.feature.home.widget.ClockWidget
import com.shurai.ruby.feature.home.widget.ContactsAction
import com.shurai.ruby.feature.home.widget.ContactsWidget
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicCompactWidget
import com.shurai.ruby.feature.home.widget.MusicWidget
import com.shurai.ruby.feature.home.widget.QuickWidget
import com.shurai.ruby.feature.home.widget.WidgetDimensions
import com.shurai.ruby.feature.home.widget.WidgetPickerOverlay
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

    // Back closes active drag or topmost overlay layer (picker -> menu -> folder -> recent -> edit mode).
    // On a clean home screen back intentionally does nothing.
    // Geri tuşu etkin sürüklemeyi ya da en üstteki katmanı kapatır; temiz ana ekranda hiçbir şey yapmaz.
    BackHandler(enabled = true) {
        when {
            dragController.uiState != null -> dragController.cancelDrag()
            state.widgetPickerOpen -> viewModel.onEvent(HomeEvent.DismissWidgetPicker)
            state.appMenu != null -> viewModel.onEvent(HomeEvent.DismissAppMenu)
            state.folderMenu != null -> viewModel.onEvent(HomeEvent.DismissFolderMenu)
            state.widgetMenu != null -> viewModel.onEvent(HomeEvent.DismissWidgetMenu)
            state.openFolder != null -> viewModel.onEvent(HomeEvent.DismissFolder)
            state.recentAppsOpen -> viewModel.onEvent(HomeEvent.DismissRecentApps)
            state.editMode -> viewModel.onEvent(HomeEvent.ExitEditMode)
        }
    }

    val dispatchEvent = remember(viewModel, calendarPermissionLauncher, contactsPermissionLauncher) {
        { event: HomeEvent ->
            when {
                event is HomeEvent.Agenda && event.action is AgendaAction.RequestPermission ->
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)

                event is HomeEvent.Contacts && event.action is ContactsAction.RequestPermission ->
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)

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
    onSearchPillBoundsChanged: (ComposeRect) -> Unit = {},
    searchOpenProgress: () -> Float = { 0f },
    previewPageOffsetFraction: Float? = null,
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
    val gesturesBlocked = state.hasOverlay || activeDragState != null
    val pagerScrollEnabled = !state.hasBlockingOverlay && activeDragState == null

    val editProgress by animateFloatAsState(
        targetValue = if (state.editMode) 1f else 0f,
        animationSpec = motion.tweenSpec(RubyMotion.ORTA),
        label = "homeEditModeProgress",
    )
    val bottomSlidePx = with(density) { 48.dp.toPx() }
    var localPillBounds by remember { mutableStateOf<ComposeRect?>(null) }
    val folderOpenProgress = remember {
        mutableFloatStateOf(if (state.openFolder != null && !motion.animationsEnabled) 1f else 0f)
    }
    val recentAppsOpenProgress = remember {
        mutableFloatStateOf(if (state.recentAppsOpen && !motion.animationsEnabled) 1f else 0f)
    }
    fun effectiveFolderProgress(): Float = if (!motion.animationsEnabled) {
        if (state.openFolder != null) 1f else 0f
    } else {
        folderOpenProgress.floatValue.coerceIn(0f, 1f)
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

    // Report normalized horizontal pager scroll (0..1) for RUBY wallpaper parallax.
    // RUBY duvar kâğıdı paralaksı için normalize yatay kaydırma ilerlemesini (0..1) bildir.
    LaunchedEffect(pagerState, basePageCount) {
        snapshotFlow {
            if (basePageCount <= 1) {
                0.5f
            } else {
                val raw = pagerState.currentPage + pagerState.currentPageOffsetFraction
                (raw / (basePageCount - 1).toFloat()).coerceIn(0f, 1f)
            }
        }.distinctUntilChanged().collect { progress ->
            onPagerScrollProgress(progress)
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
                        HomeEvent.ResizeWidgetSpan(action.placedItemId, action.targetKind, action.spanX, action.spanY),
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
                        if (!state.layoutLocked) {
                            haptics.longPress()
                            onEvent(HomeEvent.EnterEditMode)
                        }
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
                    val fp = effectiveFolderProgress()
                    if (sp > 0f) {
                        val scale = lerp(1f, 0.94f, sp)
                        scaleX = scale
                        scaleY = scale
                    }
                    val searchAlpha = (1f - sp * 1.5f).coerceIn(0f, 1f)
                    // D3: home items (grid, dock, pill) fade completely out while a folder is open.
                    // D3: klasör açıkken ana ekran öğeleri (ızgara, dock, hap) tamamen solar.
                    val folderAlpha = (1f - fp * 1.4f).coerceIn(0f, 1f)
                    alpha = minOf(searchAlpha, folderAlpha)
                },
        ) {
            // Top area: drag targets, edit-mode Done pill, at-a-glance header, or status spacer.
            // Üst alan: sürükleme hedefleri, düzenleme modu Tamamlandı hapı, bir bakışta ya da boşluk.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = lerp(1f, 0.35f, effectiveRecentProgress())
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
                } else if (state.glanceEnabled) {
                    AtAGlanceHeader(
                        info = state.atAGlance,
                        onWallpaper = onWallpaper,
                        onDateClick = { onEvent(HomeEvent.OpenCalendar) },
                        onAlarmClick = { onEvent(HomeEvent.OpenAlarms) },
                    )
                } else {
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

            // Multi-page grid area: dock and search stay fixed while pages swipe horizontally.
            // D4: fades to 35% while the Recent 4 apps card is open above the dock.
            // Çok sayfalı ızgara alanı: dock ve arama sabit kalır, sayfalar yatay kayar.
            // D4: Son 4 uygulama kartı açıkken %35'e solar.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = lerp(1f, 0.35f, effectiveRecentProgress())
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = pagerScrollEnabled,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Bottom,
                ) { pageIndex ->
                    val pageItems = state.pages.getOrNull(pageIndex).orEmpty()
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
                        editProgress = editProgress,
                        selectedItemIds = state.selectedItemIds,
                        newlyAddedWidgetId = state.newlyAddedWidgetId,
                        removingWidgetIds = state.removingWidgetIds,
                        selectedWidgetId = state.widgetMenu?.placedItemId,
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
                        onToggleSelect = { itemId ->
                            haptics.tick()
                            onEvent(HomeEvent.ToggleEditSelection(itemId))
                        },
                        onAppClick = { slot, bounds ->
                            if (state.editMode) {
                                haptics.tick()
                                onEvent(HomeEvent.ToggleEditSelection(slot.placedItemId))
                            } else {
                                onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                            }
                        },
                        onAppLongClick = { slot, anchor ->
                            if (state.editMode) {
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
                            if (state.editMode) {
                                haptics.tick()
                                onEvent(HomeEvent.ToggleEditSelection(folder.placedItemId))
                            } else {
                                onEvent(HomeEvent.OpenFolder(folder, anchor = anchor))
                            }
                        },
                        onFolderLongClick = { folder, anchor ->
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
                        onWidgetLongClick = { slot, anchor ->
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
                                onEvent(
                                    HomeEvent.OpenWidgetMenu(
                                        placedItemId = slot.placedItemId,
                                        kind = slot.kind,
                                        anchor = anchor,
                                        spanX = slot.spanX,
                                        spanY = slot.spanY,
                                    ),
                                )
                                dragController?.armCandidate(
                                    item = DraggedItem.Widget(
                                        placedItemId = slot.placedItemId,
                                        kind = slot.kind,
                                        spanX = slot.spanX,
                                        spanY = slot.spanY,
                                    ),
                                    originCell = HomeCell(pageIndex, slot.x, slot.y),
                                    anchorPointer = pointerRef.lastRootPosition,
                                    onPromote = { onEvent(HomeEvent.DismissWidgetMenu) },
                                )
                            }
                        },
                        onStartWidgetResize = { slot, startPos ->
                            dragController?.startWidgetResize(slot, pageIndex, startPos)
                        },
                        onEvent = onEvent,
                    )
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
                                    // Hide stationary pill while Search or Recent 4 container transform draws its own card.
                                    // Arama ya da Son 4 kap dönüşümü kendi kartını çizerken sabit hapı gizle.
                                    alpha = if (searchOpenProgress() > 0.01f || effectiveRecentProgress() > 0.01f) 0f else 1f
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeSearchPagePill(
                                pageCount = displayPageCount,
                                currentPage = pagerState.currentPage.coerceIn(0, displayPageCount - 1),
                                pageOffsetFraction = effectivePageOffset,
                                isScrolling = pagerState.isScrollInProgress,
                                onSearchClick = {
                                    if (!state.editMode) onOpenSearch()
                                },
                                onLongPress = {
                                    if (!state.editMode) onEvent(HomeEvent.OpenRecentApps)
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
                                if (!state.editMode) {
                                    onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                                }
                            },
                            onDockLongClick = { slot, anchor ->
                                if (!state.editMode) {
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
                            alpha = editProgress
                            translationY = (1f - editProgress) * bottomSlidePx
                        },
                    )
                }
            }
        }

        // Open folder overlay (D3): scrimless & cardless container transform over the bare wallpaper.
        // Açık klasör katmanı (D3): duvar kâğıdının üstünde perdesiz ve kartsız kap dönüşümü.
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
                onProgressChanged = { folderOpenProgress.floatValue = it },
                onDismiss = { onEvent(HomeEvent.DismissFolder) },
                onExitFinished = {
                    if (state.openFolder == null) {
                        folderMounted = false
                        folderOpenProgress.floatValue = 0f
                    }
                },
                onRename = { newName -> onEvent(HomeEvent.RenameFolder(retainedFolder.placedItemId, newName)) },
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

        // Recent 4 apps overlay (D4): morphs out of the Search pill into a card directly above the dock.
        // Son 4 uygulama katmanı (D4): Ara hapından dock'un hemen üstündeki karta büyür.
        var recentAppsMounted by remember { mutableStateOf(state.recentAppsOpen) }
        if (state.recentAppsOpen) recentAppsMounted = true
        if (recentAppsMounted) {
            RecentAppsOverlay(
                visible = state.recentAppsOpen,
                sourceBounds = localPillBounds,
                apps = state.recentApps,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                iconSize = state.iconSize.dp.dp,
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

        // Widget long-press menu overlay (with 2 dp ton highlight + bottom resize handle over the widget).
        // Widget uzun basma menüsü (widget üstünde 2 dp ton çerçeve ve alt boyut tutamacıyla).
        val retainedWidgetMenu = rememberRetained(state.widgetMenu)
        var widgetMenuMounted by remember { mutableStateOf(false) }
        if (state.widgetMenu != null) widgetMenuMounted = true
        if (widgetMenuMounted && retainedWidgetMenu != null) {
            HomeWidgetMenuOverlay(
                visible = state.widgetMenu != null,
                state = retainedWidgetMenu,
                onDismiss = { onEvent(HomeEvent.DismissWidgetMenu) },
                onExitFinished = { if (state.widgetMenu == null) widgetMenuMounted = false },
                onResize = { id, targetKind, sx, sy ->
                    onEvent(HomeEvent.ResizeWidgetSpan(id, targetKind, sx, sy))
                },
                onStartHandleResize = { startPos ->
                    val slot = state.pages.getOrNull(pagerState.currentPage)
                        ?.filterIsInstance<HomeGridSlot.Widget>()
                        ?.firstOrNull { it.placedItemId == retainedWidgetMenu.placedItemId }
                    if (slot != null) {
                        dragController?.startWidgetResize(slot, pagerState.currentPage, startPos)
                    }
                },
                onRemove = { id -> onEvent(HomeEvent.RemoveWidget(id, animate = motion.animationsEnabled)) },
            )
        }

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
private fun AtAGlanceHeader(
    info: AtAGlanceInfo,
    onWallpaper: Boolean,
    onDateClick: () -> Unit,
    onAlarmClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val shadow = if (onWallpaper && RubyTheme.isDark) {
        Shadow(color = colors.zemin.copy(alpha = 0.65f), offset = Offset(0f, 1f), blurRadius = 4f)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 28.dp, start = 24.dp, end = 24.dp, bottom = 8.dp),
    ) {
        if (info.formattedDate.isNotEmpty()) {
            Text(
                text = info.formattedDate,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    shadow = shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RubyTheme.corners.shape(8.dp))
                    .clickable(role = Role.Button, onClick = onDateClick)
                    .padding(vertical = 2.dp),
            )
        }
        if (info.nextAlarmText != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_next_alarm, info.nextAlarmText),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = colors.yazi2,
                    shadow = shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RubyTheme.corners.shape(8.dp))
                    .clickable(role = Role.Button, onClick = onAlarmClick)
                    .padding(vertical = 2.dp),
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
    selectedItemIds: Set<Long>,
    newlyAddedWidgetId: Long?,
    removingWidgetIds: Set<Long>,
    selectedWidgetId: Long?,
    overlaysOpen: Boolean,
    hiddenFolderId: Long?,
    dragState: HomeDragUiState?,
    onGridBoundsChanged: (ComposeRect) -> Unit,
    onCellMetricsMeasured: (Dp, Dp) -> Unit,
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
                                    iconSize = iconSize,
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

                    val displaySpanX = if (isResizingThis) widgetResize.spanX else slot.spanX
                    val displaySpanY = if (isResizingThis) widgetResize.previewSpanY else slot.spanY
                    val itemWidth = cellWidth * displaySpanX + colGap * (displaySpanX - 1)
                    val itemHeight = cellHeight * displaySpanY + rowGap * (displaySpanY - 1)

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

                    Box(
                        modifier = Modifier
                            .offset { animatedOffset }
                            .size(width = itemWidth, height = itemHeight)
                            .graphicsLayer {
                                alpha = if (isBeingDragged || slot.placedItemId == hiddenFolderId) 0f else 1f
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isFolderTarget) {
                            FolderDropRing(size = iconSize + 16.dp)
                        }

                        val isSelected = slot.placedItemId in selectedItemIds
                        val showSelectionBadge = editProgress > 0.01f && !isDragging
                        when (slot) {
                            is HomeGridSlot.App -> GridAppCell(
                                slot = slot,
                                iconStyle = iconStyle,
                                iconShape = iconShape,
                                iconCornerPercent = iconCornerPercent,
                                iconSize = iconSize,
                                showLabel = showLabels,
                                hasBadge = !editMode && slot.entry.key.packageName in badgedPackages,
                                onWallpaper = onWallpaper,
                                showSelectionBadge = showSelectionBadge,
                                selectionAlpha = editProgress,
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
                                    onWallpaper = onWallpaper,
                                    showSelectionBadge = showSelectionBadge,
                                    selectionAlpha = editProgress,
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
                                    iconSize = iconSize,
                                    showLabel = showLabels,
                                    onWallpaper = onWallpaper,
                                    showSelectionBadge = showSelectionBadge,
                                    selectionAlpha = editProgress,
                                    isSelected = isSelected,
                                    onClick = { anchor -> onFolderClick(slot, anchor) },
                                    onLongClick = { anchor -> onFolderLongClick(slot, anchor) },
                                )
                            }

                            is HomeGridSlot.Widget -> GridWidgetCell(
                                slot = slot,
                                widgetStates = widgetStates,
                                isNewlyAdded = slot.placedItemId == newlyAddedWidgetId,
                                isRemoving = slot.placedItemId in removingWidgetIds,
                                isHighlighted = slot.placedItemId == selectedWidgetId || isResizingThis,
                                highlightValid = if (isResizingThis) widgetResize.fits else true,
                                longPressEnabled = !overlaysOpen && !layoutLocked && dragState == null,
                                editMode = editMode,
                                showSelectionBadge = showSelectionBadge,
                                selectionAlpha = editProgress,
                                isSelected = isSelected,
                                onToggleSelect = { onToggleSelect(slot.placedItemId) },
                                onLongClick = { anchor -> onWidgetLongClick(slot, anchor) },
                                onEvent = onEvent,
                            )
                        }
                    }

                    // Show bottom resize handle + "4 × 2" pill while actively resizing this widget.
                    // Bu widget aktif olarak boyutlandırılırken alt tutamaç ve "4 × 2" hapını göster.
                    if (isResizingThis && slot is HomeGridSlot.Widget) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(targetPxX, targetPxY) }
                                .size(width = itemWidth, height = itemHeight + 22.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            // Handle centred on the bottom edge; the size badge sits on the top-right corner so it
                            // never covers the widget's own controls (music buttons sit at the bottom).
                            // Tutamaç alt kenarın tam ortasında; boyut hapı sağ üst köşede, böylece widget'ın
                            // kendi düğmelerini (müzik düğmeleri altta) örtmez.
                            WidgetResizeHandle(
                                spanX = widgetResize.spanX,
                                spanY = widgetResize.previewSpanY,
                                showBadge = false,
                                valid = widgetResize.fits,
                                onStartResize = { pos -> onStartWidgetResize(slot, pos) },
                            )
                            WidgetSizeBadge(
                                spanX = widgetResize.spanX,
                                spanY = widgetResize.previewSpanY,
                                valid = widgetResize.fits,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-12).dp, y = (-14).dp),
                            )
                        }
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
    isNewlyAdded: Boolean,
    isRemoving: Boolean,
    isHighlighted: Boolean,
    highlightValid: Boolean,
    longPressEnabled: Boolean,
    editMode: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val motion = RubyTheme.motion
    val colors = RubyTheme.colors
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

    val highlightModifier = if (isHighlighted) {
        Modifier.border(
            width = 2.dp,
            color = if (highlightValid) colors.ton else colors.uyari,
            shape = RubyTheme.corners.shape(WidgetDimensions.CornerRadius),
        )
    } else {
        Modifier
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
            .widgetLongPress(enabled = longPressEnabled && !editMode, onLongPress = triggerLongPress)
            .then(highlightModifier),
    ) {
        val fill = Modifier.fillMaxSize()
        when (slot.kind) {
            WidgetKind.MUSIC -> MusicWidget(
                state = widgetStates.music,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Music(it)) } },
                modifier = fill,
            )

            WidgetKind.MUSIC_COMPACT -> MusicCompactWidget(
                state = widgetStates.music,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Music(it)) } },
                modifier = fill,
            )

            WidgetKind.AGENDA -> AgendaWidget(
                state = widgetStates.agenda,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Agenda(it)) } },
                modifier = fill,
            )

            WidgetKind.CLOCK -> ClockWidget(
                state = widgetStates.clock,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Clock(it)) } },
                modifier = fill,
            )

            WidgetKind.BATTERY -> BatteryWidget(
                state = widgetStates.battery,
                onAction = remember(onEvent) { { onEvent(HomeEvent.Battery(it)) } },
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
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .graphicsLayer { this.alpha = selectionAlpha },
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
    isSelected: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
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
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = iconHalfOffset - 4.dp, y = (-2).dp)
                    .graphicsLayer { alpha = selectionAlpha },
            )
        }
    }
}

/**
 * 1×1 folder icon (D2, Figma v5): translucent `yuzey3` 55% tile with 1 dp `yazi` 10% border
 * matching the icon shape/corners, 2×2 mini app icons inside and label below.
 *
 * 1×1 klasör simgesi (D2, Figma v5): simge şeklini/köşesini izleyen yarı saydam `yuzey3` %55 zemin,
 * 1 dp `yazi` %10 çerçeve, içinde 2×2 mini simge ve altında klasör adı.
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
    onWallpaper: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    isSelected: Boolean,
    onClick: (MenuAnchor?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    // Tap opens from the container's own bounds (tile or box, not the label) so the open folder grows
    // out of exactly that shape. Long-press menus keep using the whole cell.
    // Dokunuş kabın kendi sınırlarından açılır (ad değil, simge ya da kutu); açık klasör tam o şekilden
    // büyür. Uzun basma menüleri bütün hücreyi kullanmaya devam eder.
    var containerAnchor by remember { mutableStateOf<MenuAnchor?>(null) }
    val title = slot.name.ifBlank { stringResource(R.string.home_folder_untitled) }
    val shadow = if (onWallpaper && RubyTheme.isDark) {
        Shadow(color = colors.zemin.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 4f)
    } else {
        null
    }
    val innerPad = iconSize * SMALL_FOLDER_PADDING_RATIO
    val innerGap = iconSize * SMALL_FOLDER_GAP_RATIO
    val miniSize = (iconSize - innerPad * 2 - innerGap) / 2f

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
            Surface(
                modifier = Modifier
                    .size(iconSize)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        containerAnchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                    },
                shape = iconShape.toComposeShape(iconCornerPercent),
                color = colors.yuzey3.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, colors.yazi.copy(alpha = 0.10f)),
            ) {
                FolderPreviewIcons(
                    apps = slot.apps.take(4),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = miniSize,
                    gap = innerGap,
                    modifier = Modifier.padding(innerPad),
                )
            }
            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                        shadow = shadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        if (showSelectionBadge) {
            val iconHalfOffset = iconSize / 2
            EditSelectionBadge(
                selected = isSelected,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = iconHalfOffset - 4.dp, y = (-2).dp)
                    .graphicsLayer { alpha = selectionAlpha },
            )
        }
    }
}

/**
 * 2×2 category folder box (Figma F): corner 32 `yuzey2` at 92% alpha, 4 app icons in 2×2 grid,
 * folder name centered underneath.
 *
 * 2×2 kategori klasör kutusu (Figma F): köşe 32 `yuzey2` %92 saydamlık, 2×2 ızgarada 4 simge,
 * altında ortalanmış klasör adı.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridFolderBoxCell(
    slot: HomeGridSlot.Folder,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onWallpaper: Boolean,
    showSelectionBadge: Boolean,
    selectionAlpha: Float,
    isSelected: Boolean,
    onClick: (MenuAnchor?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val boxShape = RubyTheme.corners.shape(32.dp)
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    // Tap opens from the container's own bounds (circle or box, not the label) so the open folder grows
    // out of exactly that shape. Long-press menus keep using the whole cell.
    // Dokunuş kabın kendi sınırlarından açılır (ad değil, daire ya da kutu); açık klasör tam o şekilden
    // büyür. Uzun basma menüleri bütün hücreyi kullanmaya devam eder.
    var containerAnchor by remember { mutableStateOf<MenuAnchor?>(null) }
    val title = slot.name.ifBlank { stringResource(R.string.home_folder_untitled) }
    val shadow = if (onWallpaper && RubyTheme.isDark) {
        Shadow(color = colors.zemin.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 4f)
    } else {
        null
    }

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
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        containerAnchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
                    },
                shape = boxShape,
                color = colors.yuzey2.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, colors.kenarInce),
            ) {
                FolderPreviewIcons(
                    apps = slot.apps.take(4),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = 48.dp,
                    gap = 12.dp,
                    modifier = Modifier.padding(14.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi,
                    shadow = shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
        if (showSelectionBadge) {
            EditSelectionBadge(
                selected = isSelected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .graphicsLayer { alpha = selectionAlpha },
            )
        }
    }
}

private const val WIDGET_TRANSITION_MS = 200

// Lift of the folder hint pill above the target cell top: the dragged icon floats 24 dp above the finger,
// so the pill must clear it instead of hiding under it.
// Klasör ipucu hapının hedef hücre üstünden yüksekliği: sürüklenen simge parmağın 24 dp üstünde durduğu
// için hap onun altında kalmamalı, üstünden geçmeli.
private val FOLDER_PILL_LIFT = 60.dp
