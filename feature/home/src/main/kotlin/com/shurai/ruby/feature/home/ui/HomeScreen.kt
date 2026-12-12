// HomeScreen: single-page launcher home with at-a-glance header, bottom-aligned grid, floating panel and menus.
// HomeScreen: bir bakışta başlık, alta yaslı ızgara, yüzen panel ve menülerle tek sayfa ana ekran.
package com.shurai.ruby.feature.home.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.home.vm.HomeEvent
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeViewModel
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.vm.MenuPoint
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/**
 * Entry point for the home screen. Coordinates gestures, overlays and delegates drawer/search/settings
 * navigation back to `app` so feature modules remain decoupled.
 *
 * Ana ekran giriş noktası. Hareketleri ve katmanları yönetir; çekmece/arama/ayarlar geçişlerini
 * özellik modüllerinin ayrık kalması için `app`'e iletir.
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
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }

    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) viewModel.onEvent(HomeEvent.ResetOverlays)
    }
    LaunchedEffect(refreshSystemSignal) {
        if (refreshSystemSignal > 0) viewModel.onEvent(HomeEvent.RefreshSystemState)
    }

    // Back closes an open home overlay; on a clean home screen back intentionally does nothing.
    // Geri tuşu açık ana ekran katmanını kapatır; temiz ana ekranda bilerek hiçbir şey yapmaz.
    BackHandler(enabled = true) {
        if (state.hasOverlay) {
            viewModel.onEvent(HomeEvent.ResetOverlays)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.hasOverlay) {
                if (state.hasOverlay) return@pointerInput
                detectTapGestures(
                    onLongPress = { offset ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onEvent(HomeEvent.OpenEmptyMenu(MenuPoint(offset.x, offset.y)))
                    },
                )
            }
            .pointerInput(state.hasOverlay, swipeThresholdPx) {
                if (state.hasOverlay) return@pointerInput
                // The first movement locks the direction: up drives the drawer with the finger
                // (released past a threshold or flung, it opens), down pulls notifications once.
                // İlk hareket yönü kilitler: yukarı çekmeceyi parmakla sürer (eşiği geçip ya da
                // fırlatılıp bırakılınca açılır), aşağı bir kez bildirimleri indirir.
                var mode = 0 // 0 = undecided, 1 = drawer, 2 = notifications / 0 karar yok, 1 çekmece, 2 bildirim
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
                            mode = if (dragAmount < 0f) 1 else 2
                            if (mode == 1) onDrawerDragStart()
                        }
                        when (mode) {
                            1 -> onDrawerDrag(dragAmount)
                            2 -> {
                                totalDragY += dragAmount
                                if (totalDragY >= swipeThresholdPx) {
                                    mode = 3 // fired; ignore the rest / tetiklendi, gerisini yok say
                                    viewModel.onEvent(HomeEvent.ExpandNotifications)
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
                    onDateClick = { viewModel.onEvent(HomeEvent.OpenCalendar) },
                    onAlarmClick = { viewModel.onEvent(HomeEvent.OpenAlarms) },
                )
            } else {
                Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars))
            }

            if (state.showDefaultHomePrompt) {
                Spacer(Modifier.height(16.dp))
                DefaultHomePromptCard(
                    onSetDefault = onRequestDefaultHome,
                    onDismiss = { viewModel.onEvent(HomeEvent.DismissDefaultHomePrompt) },
                )
            }

            // Push the 4-row grid to the thumb zone, 20 dp above the floating panel; empty rows stay at top.
            // 4 satırlı ızgarayı başparmak bölgesine, yüzen panelin 20 dp üstüne iter; boş satırlar üstte kalır.
            Spacer(Modifier.weight(1f))

            HomeGridArea(
                columns = state.gridColumns,
                slots = state.gridSlots,
                themedIcons = state.themedIcons,
                onWallpaper = onWallpaper,
                onAppClick = { slot, bounds ->
                    viewModel.onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                },
                onAppLongClick = { slot, anchor ->
                    viewModel.onEvent(
                        HomeEvent.OpenAppMenu(
                            placedItemId = slot.placedItemId,
                            entry = slot.entry,
                            isDock = false,
                            anchor = anchor,
                        ),
                    )
                },
                onFolderClick = { folder ->
                    viewModel.onEvent(HomeEvent.OpenFolder(folder))
                },
            )

            Spacer(Modifier.height(20.dp))

            HomeFloatingPanel(
                dockItems = state.dockItems,
                themedIcons = state.themedIcons,
                voiceSearchAvailable = state.voiceSearchAvailable,
                onDockClick = { slot, bounds ->
                    viewModel.onEvent(HomeEvent.LaunchApp(slot.entry.key, bounds))
                },
                onDockLongClick = { slot, anchor ->
                    viewModel.onEvent(
                        HomeEvent.OpenAppMenu(
                            placedItemId = slot.placedItemId,
                            entry = slot.entry,
                            isDock = true,
                            anchor = anchor,
                        ),
                    )
                },
                onSearchClick = onOpenSearch,
                onVoiceSearchClick = { viewModel.onEvent(HomeEvent.LaunchVoiceSearch) },
            )
        }

        state.openFolder?.let { folder ->
            HomeFolderOverlay(
                folder = folder,
                themedIcons = state.themedIcons,
                onDismiss = { viewModel.onEvent(HomeEvent.DismissFolder) },
                onAppClick = { key -> viewModel.onEvent(HomeEvent.LaunchApp(key)) },
            )
        }

        state.emptyMenuPoint?.let { point ->
            HomeEmptySpaceMenuOverlay(
                point = point,
                onDismiss = { viewModel.onEvent(HomeEvent.DismissEmptyMenu) },
                onWallpaper = {
                    viewModel.onEvent(HomeEvent.DismissEmptyMenu)
                    onOpenWallpaperStyle()
                },
                onSettings = {
                    viewModel.onEvent(HomeEvent.DismissEmptyMenu)
                    onOpenSettings()
                },
            )
        }

        state.appMenu?.let { menu ->
            HomeAppMenuOverlay(
                state = menu,
                themedIcons = state.themedIcons,
                onWallpaper = onWallpaper,
                onDismiss = { viewModel.onEvent(HomeEvent.DismissAppMenu) },
                onShortcutClick = { shortcut -> viewModel.onEvent(HomeEvent.LaunchShortcut(shortcut)) },
                onAppInfo = { key -> viewModel.onEvent(HomeEvent.OpenAppInfo(key)) },
                onRemove = { id -> viewModel.onEvent(HomeEvent.RemoveFromHome(id)) },
                onUninstallOrDisable = { key, isSystem ->
                    viewModel.onEvent(HomeEvent.UninstallOrDisable(key, isSystem))
                },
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
            .padding(top = 36.dp, start = 24.dp, end = 24.dp),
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
                    .size(40.dp)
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

@Composable
private fun HomeGridArea(
    columns: Int,
    slots: Map<Pair<Int, Int>, HomeGridSlot>,
    themedIcons: Boolean,
    onWallpaper: Boolean,
    onAppClick: (HomeGridSlot.App, Rect?) -> Unit,
    onAppLongClick: (HomeGridSlot.App, MenuAnchor) -> Unit,
    onFolderClick: (HomeGridSlot.Folder) -> Unit,
) {
    // Rows are ordered from y = ROWS - 1 (top) down to y = 0 (bottom) so first-added apps land in the thumb zone.
    // Satırlar üstten (y = ROWS - 1) alta (y = 0) dizilir; ilk eklenen uygulamalar başparmak bölgesine yerleşir.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        for (y in (HomeGrid.ROWS - 1) downTo 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (x in 0 until columns) {
                    val slot = slots[x to y]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(86.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (slot) {
                            is HomeGridSlot.App -> GridAppCell(
                                slot = slot,
                                themedIcons = themedIcons,
                                onWallpaper = onWallpaper,
                                onClick = { bounds -> onAppClick(slot, bounds) },
                                onLongClick = { anchor -> onAppLongClick(slot, anchor) },
                            )

                            is HomeGridSlot.Folder -> GridFolderCell(
                                slot = slot,
                                themedIcons = themedIcons,
                                onWallpaper = onWallpaper,
                                onClick = { onFolderClick(slot) },
                            )

                            null -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridAppCell(
    slot: HomeGridSlot.App,
    themedIcons: Boolean,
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
        showLabel = true,
        onWallpaper = onWallpaper,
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
            modifier = Modifier.size(AppIconDefaults.IconSize),
            shape = CircleShape,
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
                    preview.getOrNull(0)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp) }
                    preview.getOrNull(1)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp) }
                }
                if (preview.size > 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        preview.getOrNull(2)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp) }
                        preview.getOrNull(3)?.let { AppIconBadge(it.key, themed = themedIcons, size = 18.dp) }
                    }
                }
            }
        }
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
