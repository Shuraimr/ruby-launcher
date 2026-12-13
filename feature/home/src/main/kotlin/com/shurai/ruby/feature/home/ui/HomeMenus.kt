// Home screen overlays using 05a's RubyScrim + RubyAnimatedPopup:
// app long-press menu (icon lifted ×1.1 above scrim), widget menu (with 2 dp ton highlight & resize
// handle), folder menu (rename, Small/Large size segment, remove), and D3 scrimless open folder.
//
// 05a'nın RubyScrim + RubyAnimatedPopup bileşenleriyle ana ekran katmanları:
// uygulama menüsü (simge ×1.1 kalkar), widget menüsü (2 dp ton çerçeve ve boyut tutamacı),
// klasör menüsü (yeniden adlandır, Küçük/Büyük boyut segmenti, kaldır) ve D3 perdesiz açık klasör.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.component.RubyAnimatedPopup
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.RubyScrim
import com.shurai.ruby.core.designsystem.component.rubyMenuPressHighlight
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.vm.AppMenuState
import com.shurai.ruby.feature.home.vm.FolderMenuState
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.vm.OpenFolderState
import com.shurai.ruby.feature.home.vm.ShortcutRow
import com.shurai.ruby.feature.home.vm.WidgetMenuState
import com.shurai.ruby.feature.home.widget.WidgetDimensions
import kotlin.math.roundToInt

/**
 * Long-press menu for an app icon. Keeps the pressed icon lifted ×1.1 with shadow above [RubyScrim],
 * and animates the 264 dp menu card out from the touched icon via [RubyAnimatedPopup].
 *
 * Uygulama simgesi uzun basma menüsü. Basılan simgeyi [RubyScrim] üstünde ×1.1 ölçek + gölgeyle
 * yükseltir ve 264 dp menü kartını [RubyAnimatedPopup] ile simgeden açar.
 */
@Composable
internal fun HomeAppMenuOverlay(
    visible: Boolean,
    state: AppMenuState,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabels: Boolean,
    layoutLocked: Boolean,
    onWallpaper: Boolean,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onShortcutClick: (AppShortcut) -> Unit,
    onAppInfo: (AppKey) -> Unit,
    onRemove: (Long) -> Unit,
    onUninstallOrDisable: (AppKey, Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 12.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 264.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    // Lift icon ×1.1 on long-press and dissolve cleanly in 130 ms when drag starts or menu closes.
    // Uzun basınca simge ×1.1 kalkar; sürükleme başlarken ya da menü kapanınca 130 ms'de söner.
    val iconScale by animateFloatAsState(
        targetValue = if (visible) 1.1f else 1f,
        animationSpec = motion.tweenSpec(MENU_CLOSE_MS),
        label = "appMenuIconScale",
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = motion.tweenSpec(MENU_CLOSE_MS),
        label = "appMenuIconAlpha",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight

        RubyScrim(visible = visible, onClick = onDismiss, alpha = 0.65f)

        // Elevated pressed icon rendered above the scrim at its exact screen coordinates.
        // Basılan simge perdenin üstünde tam ekran konumunda ×1.1 büyümüş ve gölgeli çizilir.
        Box(
            modifier = Modifier
                .offset { IntOffset(state.anchor.left.roundToInt(), state.anchor.top.roundToInt()) }
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    alpha = iconAlpha
                    shadowElevation = if (visible) 10.dp.toPx() else 0f
                },
        ) {
            if (state.isDock) {
                AppIconBadge(
                    key = state.entry.key,
                    style = iconStyle,
                    cornerPercent = iconCornerPercent,
                    iconShape = iconShape,
                    size = AppIconDefaults.IconSize,
                )
            } else {
                AppIcon(
                    key = state.entry.key,
                    label = state.entry.label,
                    style = iconStyle,
                    onClick = onDismiss,
                    showLabel = showLabels,
                    onWallpaper = onWallpaper,
                    iconShape = iconShape,
                    cornerPercent = iconCornerPercent,
                    iconSize = iconSize,
                )
            }
        }

        val anchorCenterX = ((state.anchor.left + state.anchor.right) * 0.5f).roundToInt()
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 120.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val aboveY = state.anchor.top.roundToInt() - gapPx - effectiveH
        val belowY = state.anchor.bottom.roundToInt() + gapPx
        val opensAbove = aboveY >= minY || belowY > maxY
        val menuY = when {
            aboveY >= minY -> aboveY
            belowY <= maxY -> belowY
            else -> aboveY.coerceIn(minY, maxY)
        }
        val menuX = (anchorCenterX - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))

        val pivotX = ((anchorCenterX - menuX).toFloat() / effectiveW.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
        val origin = TransformOrigin(pivotX, if (opensAbove) 1f else 0f)

        Box(modifier = Modifier.offset { IntOffset(menuX, menuY) }) {
            RubyAnimatedPopup(
                visible = visible,
                transformOrigin = origin,
                onExitFinished = onExitFinished,
            ) {
                Surface(
                    modifier = Modifier
                        .width(264.dp)
                        .onSizeChanged { menuSize = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RubyTheme.corners.shape(20.dp),
                    color = colors.yuzey2,
                    border = BorderStroke(1.dp, colors.kenar),
                    shadowElevation = 6.dp,
                ) {
                    Column {
                        if (state.shortcuts.isNotEmpty()) {
                            state.shortcuts.forEach { row ->
                                ShortcutMenuItem(
                                    row = row,
                                    onClick = { onShortcutClick(row.shortcut) },
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            MenuFooterButton(
                                icon = RubyIcons.Info,
                                label = stringResource(DesignR.string.action_app_info),
                                onClick = { onAppInfo(state.entry.key) },
                                modifier = Modifier.weight(1f),
                            )
                            if (!layoutLocked) {
                                MenuFooterButton(
                                    icon = RubyIcons.RemoveFromHome,
                                    label = stringResource(R.string.home_action_remove),
                                    onClick = { onRemove(state.placedItemId) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            MenuFooterButton(
                                icon = if (state.isSystemApp) RubyIcons.Disable else RubyIcons.Delete,
                                label = stringResource(
                                    if (state.isSystemApp) R.string.home_action_disable else DesignR.string.action_uninstall,
                                ),
                                onClick = { onUninstallOrDisable(state.entry.key, state.isSystemApp) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutMenuItem(
    row: ShortcutRow,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.icon != null) {
            Image(
                bitmap = row.icon,
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Apps,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = row.shortcut.label,
            color = colors.yazi,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MenuFooterButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Column(
        modifier = modifier
            .height(60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.yazi,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = colors.yazi2,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Long-press menu for a placed widget: highlights the widget with a 2 dp `ton` border + bottom
 * 40×6 dp `ton` resize handle (for resizable Music & Calendar widgets) and shows size/remove actions.
 *
 * Yerleştirilmiş widget uzun basma menüsü: widget'ı 2 dp `ton` çerçeve ve boyutlandırılabilenlerde
 * alt 40×6 dp `ton` tutamaçla vurgular; boyut ve kaldır eylemlerini gösterir.
 */
@Composable
internal fun HomeWidgetMenuOverlay(
    visible: Boolean,
    state: WidgetMenuState,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onResize: (Long, WidgetKind, Int, Int) -> Unit,
    onStartHandleResize: (Offset) -> Unit,
    onRemove: (Long) -> Unit,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 14.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 220.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val resizable = state.kind.supportedSpans().isNotEmpty()
    val resizeOption: Triple<Int, WidgetKind, Pair<Int, Int>>? = when (state.kind) {
        WidgetKind.MUSIC -> Triple(R.string.widget_action_size_compact, WidgetKind.MUSIC_COMPACT, 4 to 1)
        WidgetKind.MUSIC_COMPACT -> Triple(R.string.widget_action_size_large, WidgetKind.MUSIC, 4 to 2)
        WidgetKind.AGENDA -> if (state.spanY >= 3) {
            Triple(R.string.widget_action_size_agenda_2, WidgetKind.AGENDA, 4 to 2)
        } else {
            Triple(R.string.widget_action_size_agenda_3, WidgetKind.AGENDA, 4 to 3)
        }

        else -> null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val anchorCenterX = ((state.anchor.left + state.anchor.right) * 0.5f).roundToInt()
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 112.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val aboveY = state.anchor.top.roundToInt() - gapPx - effectiveH
        val belowY = state.anchor.bottom.roundToInt() + gapPx + if (resizable) with(density) { 18.dp.roundToPx() } else 0
        val opensBelow = belowY <= maxY || aboveY < minY
        val menuY = when {
            belowY <= maxY -> belowY
            aboveY >= minY -> aboveY
            else -> ((state.anchor.top + state.anchor.bottom) * 0.5f - effectiveH / 2f)
                .roundToInt()
                .coerceIn(minY, maxY)
        }
        val menuX = (anchorCenterX - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))

        RubyScrim(visible = visible, onClick = onDismiss, alpha = 0.5f)

        // 2 dp ton highlight outline + bottom 40×6 dp resize handle over the selected widget.
        // Seçili widget üstünde 2 dp ton çerçeve ve alt kenarda 40×6 dp boyut tutamacı.
        if (visible) {
            val anchorW = with(density) { (state.anchor.right - state.anchor.left).coerceAtLeast(0f).toDp() }
            val anchorH = with(density) { (state.anchor.bottom - state.anchor.top).coerceAtLeast(0f).toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(state.anchor.left.roundToInt(), state.anchor.top.roundToInt()) }
                    .size(width = anchorW, height = anchorH)
                    .border(2.dp, colors.ton, RubyTheme.corners.shape(WidgetDimensions.CornerRadius)),
            )
            if (resizable) {
                val handleX = anchorCenterX - with(density) { 36.dp.roundToPx() }
                val handleY = state.anchor.bottom.roundToInt() - with(density) { 22.dp.roundToPx() }
                Box(modifier = Modifier.offset { IntOffset(handleX, handleY) }) {
                    WidgetResizeHandle(
                        spanX = state.spanX,
                        spanY = state.spanY,
                        showBadge = false,
                        valid = true,
                        onStartResize = onStartHandleResize,
                    )
                }
            }
        }

        val pivotX = ((anchorCenterX - menuX).toFloat() / effectiveW.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
        Box(modifier = Modifier.offset { IntOffset(menuX, menuY) }) {
            RubyAnimatedPopup(
                visible = visible,
                transformOrigin = TransformOrigin(pivotX, if (opensBelow) 0f else 1f),
                onExitFinished = onExitFinished,
            ) {
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .onSizeChanged { menuSize = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RubyTheme.corners.shape(20.dp),
                    color = colors.yuzey2,
                    border = BorderStroke(1.dp, colors.kenar),
                    shadowElevation = 6.dp,
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        if (resizeOption != null) {
                            val (labelRes, targetKind, targetSpan) = resizeOption
                            EmptyMenuRow(
                                icon = RubyIcons.AspectRatio,
                                label = stringResource(labelRes),
                                onClick = {
                                    onResize(state.placedItemId, targetKind, targetSpan.first, targetSpan.second)
                                },
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                        }
                        EmptyMenuRow(
                            icon = RubyIcons.RemoveFromHome,
                            label = stringResource(R.string.widget_action_remove),
                            onClick = { onRemove(state.placedItemId) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Long-press menu for a folder (1×1 or 2×2): rename, Small/Large segmented size control (D2), remove from home.
 * Klasör uzun basma menüsü (1×1 veya 2×2): yeniden adlandır, Küçük/Büyük boyut segmenti (D2), ekrandan al.
 */
@Composable
internal fun HomeFolderMenuOverlay(
    visible: Boolean,
    state: FolderMenuState,
    layoutLocked: Boolean,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onRename: () -> Unit,
    onResize: (Int, Int) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 10.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 244.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val isLarge = state.spanX >= 2 && state.spanY >= 2

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val anchorCenterX = ((state.anchor.left + state.anchor.right) * 0.5f).roundToInt()
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 196.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val aboveY = state.anchor.top.roundToInt() - gapPx - effectiveH
        val belowY = state.anchor.bottom.roundToInt() + gapPx
        val opensAbove = aboveY >= minY || belowY > maxY
        val menuY = when {
            aboveY >= minY -> aboveY
            belowY <= maxY -> belowY
            else -> aboveY.coerceIn(minY, maxY)
        }
        val menuX = (anchorCenterX - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))

        RubyScrim(visible = visible, onClick = onDismiss, alpha = 0.5f)

        val pivotX = ((anchorCenterX - menuX).toFloat() / effectiveW.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
        Box(modifier = Modifier.offset { IntOffset(menuX, menuY) }) {
            RubyAnimatedPopup(
                visible = visible,
                transformOrigin = TransformOrigin(pivotX, if (opensAbove) 1f else 0f),
                onExitFinished = onExitFinished,
            ) {
                Surface(
                    modifier = Modifier
                        .width(244.dp)
                        .onSizeChanged { menuSize = it }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RubyTheme.corners.shape(20.dp),
                    color = colors.yuzey2,
                    border = BorderStroke(1.dp, colors.kenar),
                    shadowElevation = 6.dp,
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        EmptyMenuRow(
                            icon = RubyIcons.Edit,
                            label = stringResource(R.string.folder_action_rename),
                            onClick = onRename,
                        )
                        if (!layoutLocked) {
                            HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                            FolderSizeSegmentRow(
                                isLarge = isLarge,
                                onSelectSmall = {
                                    if (isLarge) onResize(1, 1) else onDismiss()
                                },
                                onSelectLarge = {
                                    if (!isLarge) onResize(2, 2) else onDismiss()
                                },
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                            EmptyMenuRow(
                                icon = RubyIcons.RemoveFromHome,
                                label = stringResource(R.string.home_action_remove),
                                onClick = onRemove,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderSizeSegmentRow(
    isLarge: Boolean,
    onSelectSmall: () -> Unit,
    onSelectLarge: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val pill = corners.pill

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = RubyIcons.AspectRatio,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.folder_action_size),
                color = colors.yazi2,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(pill)
                .background(colors.yuzey3)
                .border(BorderStroke(1.dp, colors.kenarInce), pill)
                .padding(3.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FolderSizeSegmentOption(
                label = stringResource(R.string.folder_size_small),
                selected = !isLarge,
                onClick = {
                    haptics.tick()
                    onSelectSmall()
                },
                modifier = Modifier.weight(1f),
            )
            FolderSizeSegmentOption(
                label = stringResource(R.string.folder_size_large),
                selected = isLarge,
                onClick = {
                    haptics.tick()
                    onSelectLarge()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FolderSizeSegmentOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val pill = RubyTheme.corners.pill
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(pill)
            .background(if (selected) colors.ton else Color.Transparent)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.tonUstu else colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.yazi,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = colors.yazi,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/**
 * Samsung-style open folder card (F3, v6): centered card (24 dp margins, corner 32, `yuzey2` 95%,
 * max height 70% of screen) driven by a single [FolderContainerTransform] progress coupled linearly
 * with a `zemin` 60% scrim. Contains a centered 20 sp SemiBold title (tap to edit inline), a
 * scrollable 4-column labeled icon grid, and a centered "+ Add app" pill at the bottom.
 *
 * Samsung tarzı açık klasör kartı (F3, v6): ortalı kart (24 dp yan boşluk, köşe 32, `yuzey2` %95,
 * en çok ekranın %70'i yükseklik); `zemin` %60 perdeyle doğrusal bağlı tek [FolderContainerTransform]
 * ilerlemesiyle açılır. Üstte ortalı 20 sp SemiBold başlık (dokununca ad düzenleme), altında
 * kaydırılabilir 4 sütunlu etiketli simge ızgarası ve en altta ortalı "+ Uygulama ekle" hapı.
 */
@Composable
internal fun HomeFolderOverlay(
    visible: Boolean,
    folder: OpenFolderState,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    badgedPackages: Set<String>,
    layoutLocked: Boolean,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onRename: (String) -> Unit,
    onAddAppClick: () -> Unit,
    onAppClick: (AppKey) -> Unit,
    onAppLongClick: (AppEntry, MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val density = LocalDensity.current
    val untitled = stringResource(R.string.home_folder_untitled)
    var editing by remember(folder.placedItemId, folder.startEditing) { mutableStateOf(folder.startEditing) }
    var draftName by remember(folder.placedItemId, folder.name) { mutableStateOf(folder.name) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // Readability drop shadow applied to all home & folder icon labels in both light and dark themes (F1).
    // Hem açık hem koyu temada tüm ana ekran ve klasör simge adlarına uygulanan okunurluk gölgesi (F1).
    val labelShadow = remember(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    }

    fun commitRename() {
        editing = false
        keyboard?.hide()
        val trimmed = draftName.trim()
        if (trimmed != folder.name) {
            onRename(trimmed)
        }
    }

    LaunchedEffect(editing) {
        if (editing) {
            focusRequester.requestFocus()
        }
    }

    FolderContainerTransform(
        visible = visible,
        source = folder.anchor,
        previewApps = folder.apps,
        iconStyle = iconStyle,
        iconShape = iconShape,
        iconCornerPercent = iconCornerPercent,
        onDismiss = {
            if (editing) commitRename()
            onDismiss()
        },
        onExitFinished = onExitFinished,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Swallow taps inside the card so only outside taps dismiss the folder.
                // Kart içi boşluk dokunuşlarını yut ki yalnız dışarı dokunmak klasörü kapatsın.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(top = 20.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Centered 20 sp SemiBold title; tap to edit inline.
            // Üstte ortalı 20 sp SemiBold başlık; dokununca satır içi ad düzenleme açılır.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (editing) {
                    BasicTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(colors.vurgu),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { commitRename() }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (draftName.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.folder_name_placeholder),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.yazi2,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { commitRename() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = RubyIcons.Check,
                            contentDescription = null,
                            tint = colors.vurgu,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Text(
                        text = folder.name.ifBlank { untitled },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RubyTheme.corners.shape(10.dp))
                            .then(
                                if (!layoutLocked) {
                                    Modifier.clickable(role = Role.Button) { editing = true }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Scrollable 4-column app grid; labels are always visible inside an open folder.
            // Kaydırılabilir 4 sütunlu simge ızgarası; açık klasörde etiketler her zaman görünür.
            val rows = folder.apps.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rows.forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        for (col in 0 until 4) {
                            val entry = rowApps.getOrNull(col)
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (entry != null) {
                                    FolderAppIconCell(
                                        entry = entry,
                                        iconStyle = iconStyle,
                                        iconShape = iconShape,
                                        iconCornerPercent = iconCornerPercent,
                                        iconSize = iconSize,
                                        labelShadow = labelShadow,
                                        hasBadge = entry.key.packageName in badgedPackages,
                                        onClick = { onAppClick(entry.key) },
                                        onLongClick = { anchor -> onAppLongClick(entry, anchor) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!layoutLocked) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .clip(RubyTheme.corners.pill)
                        .background(colors.yuzey3)
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onAddAppClick()
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = RubyIcons.Add,
                        contentDescription = null,
                        tint = colors.yazi,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.folder_add_app),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Simple bottom sheet app picker opened from "+ Add app" inside an open folder (F3).
 * Açık klasördeki "+ Uygulama ekle" hapından açılan basit uygulama seçici alt sayfası (F3).
 */
@Composable
internal fun FolderAppPickerOverlay(
    visible: Boolean,
    candidates: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onPickApp: (AppKey) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()

    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.68f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.folder_add_app_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .rubyMenuPressHighlight(onClick = onDismiss),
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

            if (candidates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.folder_add_app_empty),
                        fontSize = 14.sp,
                        color = colors.yazi2,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    candidates.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RubyTheme.corners.shape(14.dp))
                                .clickable(role = Role.Button) {
                                    haptics.tick()
                                    onPickApp(entry.key)
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconBadge(
                                key = entry.key,
                                style = iconStyle,
                                cornerPercent = iconCornerPercent,
                                iconShape = iconShape,
                                size = 40.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = entry.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = RubyIcons.Add,
                                contentDescription = null,
                                tint = colors.yazi2,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun FolderAppIconCell(
    entry: AppEntry,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    labelShadow: Shadow?,
    hasBadge: Boolean,
    onClick: () -> Unit,
    onLongClick: (MenuAnchor) -> Unit,
) {
    var anchor by remember { mutableStateOf<MenuAnchor?>(null) }
    AppIcon(
        key = entry.key,
        label = entry.label,
        style = iconStyle,
        onClick = onClick,
        onLongClick = { anchor?.let(onLongClick) },
        showLabel = true,
        onWallpaper = true,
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
}

private const val MENU_CLOSE_MS = 130
