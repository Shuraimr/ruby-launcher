// Floating dock panel shared by the home screen (bottom search bar removed in 06b).
// Supports dragging apps into and out of the dock with live slot reflow preview and dashed target highlight.
//
// Ana ekranın yüzen dock paneli (alttaki arama çubuğu 06b'de kaldırıldı).
// Dock'a ve dock'tan uygulama sürüklemeyi canlı yer değiştirme önizlemesi ve kesik hedef çerçevesiyle destekler.
package com.shurai.ruby.feature.home.ui

import android.graphics.Rect
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.MenuAnchor
import kotlin.math.roundToInt

/**
 * Floating dock panel, style B "surface tray" (user choice 2026-12-13, Figma Dock 207:56):
 * 12 dp side margins, 8 dp above navigation bar, yuzey1 at 92% so the wallpaper barely shows,
 * 32 dp radius, no border and no shadow: the tone difference alone separates it.
 *
 * Yüzen dock paneli, B "yüzey kabı" (kullanıcı seçimi 2026-12-13, Figma Dock 207:56):
 * kenarlardan 12 dp içeride, gezinme çubuğunun 8 dp üstünde, duvar kâğıdı hafifçe görünsün diye
 * %92 yuzey1, 32 dp köşe; çizgi ve gölge yok, ayrımı yalnız ton farkı yapar.
 */
@Composable
internal fun HomeFloatingPanel(
    dockItems: List<HomeGridSlot.App>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    badgedPackages: Set<String>,
    onDockClick: (HomeGridSlot.App, Rect?) -> Unit,
    onDockLongClick: (HomeGridSlot.App, MenuAnchor) -> Unit,
    modifier: Modifier = Modifier,
    dragState: HomeDragUiState? = null,
    onDockBoundsChanged: (ComposeRect) -> Unit = {},
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val isDraggingApp = dragState != null && dragState.widgetResize == null && dragState.item is DraggedItem.App
    val showDockTier = dockItems.isNotEmpty() || isDraggingApp

    if (!showDockTier) {
        Spacer(
            modifier = modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(12.dp),
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        shape = RubyTheme.corners.shape(32.dp),
        color = colors.yuzey1.copy(alpha = 0.92f),
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppIconDefaults.IconSize)
                    .padding(horizontal = 6.dp)
                    .onGloballyPositioned { onDockBoundsChanged(it.boundsInRoot()) },
            ) {
                    val density = LocalDensity.current
                    val slotWidthPx = with(density) { (maxWidth / HomeGrid.DOCK_SIZE).toPx() }
                    val iconSizePx = with(density) { AppIconDefaults.IconSize.toPx() }

                    // Show dashed origin/target dock slot outlines while dragging an app.
                    // Uygulama sürüklenirken başlangıç ve hedef dock yuvalarında kesik çerçeve göster.
                    if (isDraggingApp) {
                        val origin = dragState.originCell
                        if (origin != null && origin.isDock && origin.x in 0 until HomeGrid.DOCK_SIZE) {
                            val ox = (origin.x * slotWidthPx + (slotWidthPx - iconSizePx) * 0.5f).roundToInt()
                            DashedCellFrame(
                                valid = true,
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .offset { IntOffset(ox, 0) }
                                    .size(AppIconDefaults.IconSize),
                            )
                        }
                        val target = dragState.targetCell
                        if (target != null && target.isDock && target.x in 0 until HomeGrid.DOCK_SIZE) {
                            val tx = (target.x * slotWidthPx + (slotWidthPx - iconSizePx) * 0.5f).roundToInt()
                            DashedCellFrame(
                                valid = dragState.isTargetValid,
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .offset { IntOffset(tx, 0) }
                                    .size(AppIconDefaults.IconSize),
                            )
                        }
                    }

                    // Normal idle layout keeps partial docks centered; active drags align to exact DOCK_SIZE slots.
                    // Boşta eksik dock ortalanır; sürükleme sırasında tam DOCK_SIZE yuvalarına hizalanır.
                    if (!isDraggingApp && dockItems.size < HomeGrid.DOCK_SIZE) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dockItems.forEach { slot ->
                                DockIconItem(
                                    slot = slot,
                                    iconStyle = iconStyle,
                                    iconShape = iconShape,
                                    iconCornerPercent = iconCornerPercent,
                                    hasBadge = slot.entry.key.packageName in badgedPackages,
                                    onClick = { bounds -> onDockClick(slot, bounds) },
                                    onLongClick = { anchor -> onDockLongClick(slot, anchor) },
                                )
                            }
                        }
                    } else {
                        val draggedId = dragState?.item?.placedItemId
                        dockItems.forEach { slot ->
                            key(slot.placedItemId) {
                                val effectiveCell = dragState?.reflowOffsets?.get(slot.placedItemId)
                                val isHidden = slot.placedItemId == draggedId && dragState.widgetResize == null
                                val movedToPage = effectiveCell != null && !effectiveCell.isDock
                                val displayX = if (effectiveCell != null && effectiveCell.isDock) {
                                    effectiveCell.x
                                } else {
                                    slot.x.coerceIn(0, HomeGrid.DOCK_SIZE - 1)
                                }
                                val targetPx = (displayX * slotWidthPx + (slotWidthPx - iconSizePx) * 0.5f).roundToInt()
                                val animatedOffset by animateIntOffsetAsState(
                                    targetValue = IntOffset(targetPx, 0),
                                    animationSpec = motion.springSpec(),
                                    label = "dockReflowOffset",
                                )
                                Box(
                                    modifier = Modifier
                                        .offset { animatedOffset }
                                        .graphicsLayer {
                                            alpha = if (isHidden || movedToPage) 0f else 1f
                                        },
                                ) {
                                    DockIconItem(
                                        slot = slot,
                                        iconStyle = iconStyle,
                                        iconShape = iconShape,
                                        iconCornerPercent = iconCornerPercent,
                                        hasBadge = slot.entry.key.packageName in badgedPackages,
                                        onClick = { bounds -> onDockClick(slot, bounds) },
                                        onLongClick = { anchor -> onDockLongClick(slot, anchor) },
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIconItem(
    slot: HomeGridSlot.App,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    hasBadge: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    val haptics = rememberRubyHaptics()
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }

    Box(
        modifier = Modifier
            .size(AppIconDefaults.IconSize)
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
            }
            .semantics { contentDescription = slot.entry.label }
            .combinedClickable(
                onClick = {
                    val rect = anchor?.let {
                        Rect(it.left.roundToInt(), it.top.roundToInt(), it.right.roundToInt(), it.bottom.roundToInt())
                    }
                    onClick(rect)
                },
                onLongClick = {
                    haptics.longPress()
                    anchor?.let(onLongClick)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AppIconBadge(
            key = slot.entry.key,
            style = iconStyle,
            cornerPercent = iconCornerPercent,
            iconShape = iconShape,
            size = AppIconDefaults.IconSize,
            badge = hasBadge,
        )
    }
}

