// Home screen overlays using 05a's RubyScrim + RubyAnimatedPopup:
// app long-press menu (icon lifted ×1.1 above scrim), empty-space menu, widget menu (with 2 dp ton
// highlight & resize handle), folder menu, and open folder card (corner 28, inline rename, scrollable 4-col grid).
//
// 05a'nın RubyScrim + RubyAnimatedPopup bileşenleriyle ana ekran katmanları:
// uygulama menüsü (simge ×1.1 kalkar), boş alan menüsü, widget menüsü (2 dp ton çerçeve ve boyut tutamacı),
// klasör menüsü ve açık klasör kartı (köşe 28, satır içi ad düzenleme, kaydırılabilir 4 sütunlu ızgara).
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import com.shurai.ruby.core.designsystem.component.RubyScrim
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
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
import com.shurai.ruby.feature.home.vm.MenuPoint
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
 * Long-press menu on empty home space: 248 dp card expanding from the touched point via [RubyAnimatedPopup].
 * Boş ana ekran alanına uzun basma menüsü: dokunulan noktadan [RubyAnimatedPopup] ile açılan 248 dp kart.
 */
@Composable
internal fun HomeEmptySpaceMenuOverlay(
    visible: Boolean,
    point: MenuPoint,
    layoutLocked: Boolean,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onAddWidget: () -> Unit,
    onWallpaper: () -> Unit,
    onSettings: () -> Unit,
    onToggleLock: (Boolean) -> Unit = {},
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 248.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 216.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val menuX = (point.x.roundToInt() - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))
        val menuY = (point.y.roundToInt() - effectiveH / 2).coerceIn(minY, maxY)

        val pivotX = ((point.x - menuX) / effectiveW.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
        val pivotY = ((point.y - menuY) / effectiveH.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)

        RubyScrim(visible = visible, onClick = onDismiss, alpha = 0.5f)

        Box(modifier = Modifier.offset { IntOffset(menuX, menuY) }) {
            RubyAnimatedPopup(
                visible = visible,
                transformOrigin = TransformOrigin(pivotX, pivotY),
                onExitFinished = onExitFinished,
            ) {
                Surface(
                    modifier = Modifier
                        .width(248.dp)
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
                        if (!layoutLocked) {
                            EmptyMenuRow(
                                icon = RubyIcons.Widgets,
                                label = stringResource(R.string.home_menu_add_widget),
                                onClick = onAddWidget,
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                        }
                        EmptyMenuRow(
                            icon = RubyIcons.Wallpaper,
                            label = stringResource(R.string.home_menu_wallpaper),
                            onClick = onWallpaper,
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                        EmptyMenuRow(
                            icon = RubyIcons.Settings,
                            label = stringResource(R.string.home_menu_settings),
                            onClick = onSettings,
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                        // Lock toggle lives here too (Figma E06) so the layout can be frozen without opening Settings.
                        // Kilit anahtarı burada da var (Figma E06): Ayarlar'a girmeden düzen dondurulabilsin.
                        EmptyMenuRow(
                            icon = RubyIcons.Lock,
                            label = stringResource(R.string.home_menu_lock_layout),
                            onClick = { onToggleLock(!layoutLocked) },
                            trailing = {
                                RubySwitch(checked = layoutLocked, onCheckedChange = null)
                            },
                        )
                    }
                }
            }
        }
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
 * Long-press menu for a folder (1×1 or 2×2): rename, toggle 1×1 ↔ 2×2 size, remove from home.
 * Klasör uzun basma menüsü (1×1 veya 2×2): yeniden adlandır, 1×1 ↔ 2×2 boyut değişimi, ekrandan al.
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
    val menuWidthPx = with(density) { 224.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val isLarge = state.spanX >= 2 && state.spanY >= 2

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val anchorCenterX = ((state.anchor.left + state.anchor.right) * 0.5f).roundToInt()
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 156.dp.roundToPx() }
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
                        .width(224.dp)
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
                            EmptyMenuRow(
                                icon = RubyIcons.AspectRatio,
                                label = stringResource(
                                    if (isLarge) R.string.folder_action_size_small else R.string.folder_action_size_large,
                                ),
                                onClick = {
                                    if (isLarge) onResize(1, 1) else onResize(2, 2)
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
 * Open folder card (Figma D): [RubyScrim] + [FolderContainerTransform] growing out of the tapped folder tile,
 * `yuzey2` corner 28 card, tap-to-edit title saving on IME Done, scrollable 4-column app grid,
 * long-press for app menu or drag out to remove from folder onto home.
 *
 * Açık klasör kartı (Figma D): dokunulan klasör kutusunun içinden büyüyen [RubyScrim] + [FolderContainerTransform],
 * köşe 28 `yuzey2` kart, dokununca satır içi düzenlenip Tamam'da kaydedilen başlık, kaydırılabilir
 * 4 sütunlu simge ızgarası, uzun basmada menü ve dışarı sürükleyerek klasörden çıkarma.
 */
@Composable
internal fun HomeFolderOverlay(
    visible: Boolean,
    folder: OpenFolderState,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabels: Boolean,
    badgedPackages: Set<String>,
    layoutLocked: Boolean,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onRename: (String) -> Unit,
    onAppClick: (AppKey) -> Unit,
    onAppLongClick: (AppEntry, MenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val untitled = stringResource(R.string.home_folder_untitled)
    var editing by remember(folder.placedItemId, folder.startEditing) { mutableStateOf(folder.startEditing) }
    var draftName by remember(folder.placedItemId, folder.name) { mutableStateOf(folder.name) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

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

    // Title row and app grid; shared by the container transform and the fallback popup.
    // Başlık satırı ve simge ızgarası; kap dönüşümü ile yedek açılır pencere ortak kullanır.
    val panelContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(18.dp)) {
            // Folder title row: tap to edit inline, save on keyboard Done.
            // Klasör başlık satırı: dokun → satır içi düzenleme, klavye Tamam'da kaydet.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RubyTheme.corners.shape(12.dp))
                    .then(
                        if (!editing && !layoutLocked) {
                            Modifier.clickable(role = Role.Button) { editing = true }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (editing) {
                    BasicTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi,
                        ),
                        cursorBrush = SolidColor(colors.vurgu),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { commitRename() }),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (draftName.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.folder_name_placeholder),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.yazi2,
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!layoutLocked) {
                        Icon(
                            imageVector = RubyIcons.Edit,
                            contentDescription = stringResource(R.string.folder_action_rename),
                            tint = colors.yazi2,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4-column app grid; scrolls internally when a folder holds many apps.
            // 4 sütunlu simge ızgarası; uzun klasörlerde kendi içinde kayar.
            val rows = folder.apps.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                        showLabels = showLabels,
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
        }
    }

    RubyScrim(
        visible = visible,
        onClick = {
            if (editing) commitRename()
            onDismiss()
        },
        alpha = 0.55f,
    )

    val source = folder.anchor
    if (source != null) {
        FolderContainerTransform(
            visible = visible,
            source = source,
            previewApps = folder.apps,
            iconStyle = iconStyle,
            iconShape = iconShape,
            iconCornerPercent = iconCornerPercent,
            onPanelTap = { if (editing) commitRename() },
            onExitFinished = onExitFinished,
            content = panelContent,
        )
        return
    }

    // Fallback without a known tile position (e.g. a folder just created by dragging): plain centred popup.
    // Kutunun konumu bilinmiyorsa (ör. sürükleyerek yeni oluşturulan klasör): ortada düz açılır pencere.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        RubyAnimatedPopup(
            visible = visible,
            transformOrigin = TransformOrigin.Center,
            onExitFinished = onExitFinished,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (editing) commitRename() },
                    ),
                shape = RubyTheme.corners.shape(28.dp),
                color = colors.yuzey2,
                border = BorderStroke(1.dp, colors.kenar),
                shadowElevation = 8.dp,
            ) {
                panelContent()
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
    showLabels: Boolean,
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
        showLabel = showLabels,
        onWallpaper = false,
        iconShape = iconShape,
        cornerPercent = iconCornerPercent,
        iconSize = iconSize,
        badge = hasBadge,
        modifier = Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInRoot()
            anchor = MenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
        },
    )
}

private const val MENU_CLOSE_MS = 130
