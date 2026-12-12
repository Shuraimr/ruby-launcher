// HomeScreen (ViewModel wrapper) + HomeContent (stateless screen for screenshot testing):
// single-page launcher home with at-a-glance header, multi-cell widget+app grid, floating panel and menus.
//
// HomeScreen (ViewModel sarmalayıcı) + HomeContent (ekran görüntüsü testleri için durumsuz içerik):
// bir bakışta başlık, çok hücreli widget+uygulama ızgarası, yüzen panel ve menülerle tek sayfa ana ekran.
package com.shurai.ruby.feature.home.ui

import android.Manifest
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.IconShape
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
import com.shurai.ruby.feature.home.vm.MenuPoint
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
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/**
 * ViewModel-connected entry point for the home screen. Coordinates gestures, runtime permissions,
 * overlays and delegates rendering to stateless [HomeContent].
 *
 * Ana ekranın ViewModel'e bağlı giriş noktası. Hareketleri, çalışma anı izinlerini ve katmanları
 * yönetir; çizimi durumsuz [HomeContent]'e devreder.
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
    openWidgetPickerSignal: Int = 0,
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
        if (homeResetSignal > 0) viewModel.onEvent(HomeEvent.ResetOverlays)
    }
    LaunchedEffect(refreshSystemSignal) {
        if (refreshSystemSignal > 0) viewModel.onEvent(HomeEvent.RefreshSystemState)
    }
    LaunchedEffect(openWidgetPickerSignal) {
        if (openWidgetPickerSignal > 0) viewModel.onEvent(HomeEvent.OpenWidgetPicker)
    }

    // Back closes an open home overlay; on a clean home screen back intentionally does nothing.
    // Geri tuşu açık ana ekran katmanını kapatır; temiz ana ekranda bilerek hiçbir şey yapmaz.
    BackHandler(enabled = true) {
        if (state.hasOverlay) {
            viewModel.onEvent(HomeEvent.ResetOverlays)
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
        onRequestDefaultHome = onRequestDefaultHome,
        modifier = modifier,
    )
}

/**
 * Pure stateless home screen content. Separated from [HomeScreen] so screenshot tests can render
 * every layout state directly without Koin or platform services.
 *
 * Saf durumsuz ana ekran içeriği. Ekran görüntüsü testlerinin Koin ya da sistem servisi olmadan
 * tüm yerleşim durumlarını doğrudan çizebilmesi için [HomeScreen]'den ayrılmıştır.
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
    onRequestDefaultHome: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = rememberRubyHaptics()
    val motion = RubyTheme.motion
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val colors = RubyTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.hasOverlay, state.doubleTap, haptics) {
                if (state.hasOverlay) return@pointerInput
                detectTapGestures(
                    onDoubleTap = if (state.doubleTap == DoubleTapAction.LOCK_SCREEN) {
                        {
                            haptics.tick()
                            onEvent(HomeEvent.LockScreen)
                        }
                    } else {
                        null
                    },
                    onLongPress = { offset ->
                        haptics.longPress()
                        onEvent(HomeEvent.OpenEmptyMenu(MenuPoint(offset.x, offset.y)))
                    },
                )
            }
            .pointerInput(state.hasOverlay, swipeThresholdPx, state.swipeUp, state.swipeDown) {
                if (state.hasOverlay) return@pointerInput
                // First movement locks direction and honours the user's configured swipe gestures.
                // İlk hareket yönü kilitler ve kullanıcının seçtiği kaydırma hareketlerini çalıştırır.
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
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.glanceEnabled) {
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

            if (state.showDefaultHomePrompt) {
                Spacer(Modifier.height(16.dp))
                DefaultHomePromptCard(
                    onSetDefault = onRequestDefaultHome,
                    onDismiss = { onEvent(HomeEvent.DismissDefaultHomePrompt) },
                )
            }

            // Grid area claims all available middle space and bottom-aligns the 5-row grid above the dock.
            // Izgara alanı orta bölümü kaplar ve 5 satırlık ızgarayı dock'un üstüne yaslar.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                HomeGridArea(
                    columns = state.gridColumns,
                    rows = state.gridRows,
                    items = state.gridItems,
                    widgetStates = widgetStates,
                    themedIcons = state.themedIcons,
                    iconShape = state.iconShape,
                    iconSize = state.iconSize.dp.dp,
                    showLabels = state.showLabels,
                    badgedPackages = state.badgedPackages,
                    layoutLocked = state.layoutLocked,
                    onWallpaper = onWallpaper,
                    newlyAddedWidgetId = state.newlyAddedWidgetId,
                    removingWidgetIds = state.removingWidgetIds,
                    overlaysOpen = state.hasOverlay,
                    onAppClick = { slot, bounds ->
                        onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                    },
                    onAppLongClick = { slot, anchor ->
                        onEvent(
                            HomeEvent.OpenAppMenu(
                                placedItemId = slot.placedItemId,
                                entry = slot.entry,
                                isDock = false,
                                anchor = anchor,
                            ),
                        )
                    },
                    onFolderClick = { folder ->
                        onEvent(HomeEvent.OpenFolder(folder))
                    },
                    onWidgetLongClick = { slot, anchor ->
                        haptics.longPress()
                        onEvent(HomeEvent.OpenWidgetMenu(slot.placedItemId, slot.kind, anchor))
                    },
                    onEvent = onEvent,
                )

                if (state.noSpaceBannerVisible && !state.widgetPickerOpen) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        shape = CircleShape,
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

            Spacer(Modifier.height(16.dp))

            HomeFloatingPanel(
                dockItems = state.dockItems,
                themedIcons = state.themedIcons,
                iconShape = state.iconShape,
                badgedPackages = state.badgedPackages,
                voiceSearchAvailable = state.voiceSearchAvailable,
                onDockClick = { slot, bounds ->
                    onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                },
                onDockLongClick = { slot, anchor ->
                    onEvent(
                        HomeEvent.OpenAppMenu(
                            placedItemId = slot.placedItemId,
                            entry = slot.entry,
                            isDock = true,
                            anchor = anchor,
                        ),
                    )
                },
                onSearchClick = onOpenSearch,
                onVoiceSearchClick = { onEvent(HomeEvent.LaunchVoiceSearch) },
            )
        }

        state.openFolder?.let { folder ->
            HomeFolderOverlay(
                folder = folder,
                themedIcons = state.themedIcons,
                iconShape = state.iconShape,
                iconSize = state.iconSize.dp.dp,
                showLabels = state.showLabels,
                badgedPackages = state.badgedPackages,
                onDismiss = { onEvent(HomeEvent.DismissFolder) },
                onAppClick = { key -> onEvent(HomeEvent.LaunchApp(key)) },
            )
        }

        state.emptyMenuPoint?.let { point ->
            HomeEmptySpaceMenuOverlay(
                point = point,
                layoutLocked = state.layoutLocked,
                onDismiss = { onEvent(HomeEvent.DismissEmptyMenu) },
                onAddWidget = { onEvent(HomeEvent.OpenWidgetPicker) },
                onWallpaper = {
                    onEvent(HomeEvent.DismissEmptyMenu)
                    onOpenWallpaperStyle()
                },
                onSettings = {
                    onEvent(HomeEvent.DismissEmptyMenu)
                    onOpenSettings()
                },
            )
        }

        state.appMenu?.let { menu ->
            HomeAppMenuOverlay(
                state = menu,
                themedIcons = state.themedIcons,
                iconShape = state.iconShape,
                iconSize = state.iconSize.dp.dp,
                showLabels = state.showLabels,
                layoutLocked = state.layoutLocked,
                onWallpaper = onWallpaper,
                onDismiss = { onEvent(HomeEvent.DismissAppMenu) },
                onShortcutClick = { shortcut -> onEvent(HomeEvent.LaunchShortcut(shortcut)) },
                onAppInfo = { key -> onEvent(HomeEvent.OpenAppInfo(key)) },
                onRemove = { id -> onEvent(HomeEvent.RemoveFromHome(id)) },
                onUninstallOrDisable = { key, isSystem ->
                    onEvent(HomeEvent.UninstallOrDisable(key, isSystem))
                },
            )
        }

        state.widgetMenu?.let { menu ->
            HomeWidgetMenuOverlay(
                state = menu,
                onDismiss = { onEvent(HomeEvent.DismissWidgetMenu) },
                onResize = { id, targetKind -> onEvent(HomeEvent.ResizeWidget(id, targetKind)) },
                onRemove = { id -> onEvent(HomeEvent.RemoveWidget(id, animate = motion.animationsEnabled)) },
            )
        }

        if (state.widgetPickerOpen) {
            WidgetPickerOverlay(
                widgetStates = widgetStates,
                errorMessage = if (state.noSpaceBannerVisible) stringResource(R.string.widget_no_space) else null,
                onSelect = { kind -> onEvent(HomeEvent.AddWidget(kind)) },
                onDismiss = { onEvent(HomeEvent.DismissWidgetPicker) },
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
                    .clip(RoundedCornerShape(8.dp))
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
                    .clip(RoundedCornerShape(8.dp))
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
        shape = RoundedCornerShape(20.dp),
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
 * Multi-cell home grid: places 1×1 apps/folders and multi-cell widgets (2×2, 4×1, 4×2) at exact
 * grid coordinates (y = 0 at top, y = ROWS - 1 at bottom so seeded apps sit in the thumb zone).
 *
 * Çok hücreli ana ekran ızgarası: 1×1 uygulama/klasörleri ve çok hücreli widget'ları (2×2, 4×1, 4×2)
 * tam ızgara koordinatlarına yerleştirir (y = 0 üstte, y = ROWS - 1 altta; ilk uygulamalar başparmak bölgesinde).
 */
@Composable
private fun HomeGridArea(
    columns: Int,
    rows: Int,
    items: List<HomeGridSlot>,
    widgetStates: HomeWidgetsUiState,
    themedIcons: Boolean,
    iconShape: IconShape,
    iconSize: Dp,
    showLabels: Boolean,
    badgedPackages: Set<String>,
    layoutLocked: Boolean,
    onWallpaper: Boolean,
    newlyAddedWidgetId: Long?,
    removingWidgetIds: Set<Long>,
    overlaysOpen: Boolean,
    onAppClick: (HomeGridSlot.App, Rect?) -> Unit,
    onAppLongClick: (HomeGridSlot.App, MenuAnchor) -> Unit,
    onFolderClick: (HomeGridSlot.Folder) -> Unit,
    onWidgetLongClick: (HomeGridSlot.Widget, MenuAnchor) -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val colGap = WidgetDimensions.ColumnGap
    val rowGap = WidgetDimensions.RowGap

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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight),
        ) {
            items.forEach { slot ->
                key(slot.placedItemId) {
                    val left = (cellWidth + colGap) * slot.x
                    val top = (cellHeight + rowGap) * slot.y
                    val itemWidth = cellWidth * slot.spanX + colGap * (slot.spanX - 1)
                    val itemHeight = cellHeight * slot.spanY + rowGap * (slot.spanY - 1)

                    Box(
                        modifier = Modifier
                            .offset(x = left, y = top)
                            .size(width = itemWidth, height = itemHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (slot) {
                            is HomeGridSlot.App -> GridAppCell(
                                slot = slot,
                                themedIcons = themedIcons,
                                iconShape = iconShape,
                                iconSize = iconSize,
                                showLabel = showLabels,
                                hasBadge = slot.entry.key.packageName in badgedPackages,
                                onWallpaper = onWallpaper,
                                onClick = { bounds -> onAppClick(slot, bounds) },
                                onLongClick = { anchor -> onAppLongClick(slot, anchor) },
                            )

                            is HomeGridSlot.Folder -> GridFolderCell(
                                slot = slot,
                                themedIcons = themedIcons,
                                iconShape = iconShape,
                                iconSize = iconSize,
                                showLabel = showLabels,
                                onWallpaper = onWallpaper,
                                onClick = { onFolderClick(slot) },
                            )

                            is HomeGridSlot.Widget -> GridWidgetCell(
                                slot = slot,
                                widgetStates = widgetStates,
                                isNewlyAdded = slot.placedItemId == newlyAddedWidgetId,
                                isRemoving = slot.placedItemId in removingWidgetIds,
                                longPressEnabled = !overlaysOpen && !layoutLocked,
                                onLongClick = { anchor -> onWidgetLongClick(slot, anchor) },
                                onEvent = onEvent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridWidgetCell(
    slot: HomeGridSlot.Widget,
    widgetStates: HomeWidgetsUiState,
    isNewlyAdded: Boolean,
    isRemoving: Boolean,
    longPressEnabled: Boolean,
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
            .widgetLongPress(enabled = longPressEnabled, onLongPress = triggerLongPress),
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
    }
}

/**
 * Observes long-press on [PointerEventPass.Initial] without interfering with normal taps inside
 * widgets or vertical drag gestures on the home screen.
 *
 * Widget içi normal dokunuşları ve ana ekran dikey kaydırmalarını bozmadan [PointerEventPass.Initial]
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
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    }
}

@Composable
private fun GridAppCell(
    slot: HomeGridSlot.App,
    themedIcons: Boolean,
    iconShape: IconShape,
    iconSize: Dp,
    showLabel: Boolean,
    hasBadge: Boolean,
    onWallpaper: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    AppIcon(
        key = slot.entry.key,
        label = slot.entry.label,
        themed = themedIcons,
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
        iconSize = iconSize,
        badge = hasBadge,
        modifier = Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInRoot()
            anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridFolderCell(
    slot: HomeGridSlot.Folder,
    themedIcons: Boolean,
    iconShape: IconShape,
    iconSize: Dp,
    showLabel: Boolean,
    onWallpaper: Boolean,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val title = slot.name.ifBlank { stringResource(R.string.home_folder_untitled) }
    val shadow = if (onWallpaper && RubyTheme.isDark) {
        Shadow(color = colors.zemin.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 4f)
    } else {
        null
    }
    Column(
        modifier = Modifier
            .width(AppIconDefaults.CellWidth)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(iconSize),
            shape = iconShape.toComposeShape(),
            color = colors.yuzey2,
            border = BorderStroke(1.dp, colors.kenar),
        ) {
            val preview = slot.apps.take(4)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    preview.getOrNull(0)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp, iconShape = iconShape) }
                    preview.getOrNull(1)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp, iconShape = iconShape) }
                }
                if (preview.size > 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        preview.getOrNull(2)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp, iconShape = iconShape) }
                        preview.getOrNull(3)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp, iconShape = iconShape) }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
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
}

private const val WIDGET_TRANSITION_MS = 200
