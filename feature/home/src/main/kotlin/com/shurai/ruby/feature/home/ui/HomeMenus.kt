// Home screen overlays: app long-press menu (icon above scrim), empty-space menu, and open folder card.
// Ana ekran katmanları: simge uzun basma menüsü (simge karartmanın üstünde), boş alan menüsü ve açık klasör kartı.
package com.shurai.ruby.feature.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.vm.AppMenuState
import com.shurai.ruby.feature.home.vm.MenuPoint
import com.shurai.ruby.feature.home.vm.OpenFolderState
import com.shurai.ruby.feature.home.vm.ShortcutRow
import com.shurai.ruby.feature.home.vm.WidgetMenuState
import kotlin.math.roundToInt

/**
 * Long-press menu for an app icon. Keeps the pressed icon rendered above the 0.72 flat scrim,
 * opens the 264 dp card above the icon (or below when there is no room), clamped inside screen bounds.
 *
 * Uygulama simgesi uzun basma menüsü. Basılan simgeyi 0.72 düz karartmanın üstünde tutar,
 * 264 dp kartı simgenin üstünde (yer yoksa altında) ekrana sığacak biçimde açar.
 */
@Composable
internal fun HomeAppMenuOverlay(
    state: AppMenuState,
    themedIcons: Boolean,
    iconShape: IconShape,
    iconSize: Dp,
    showLabels: Boolean,
    layoutLocked: Boolean,
    onWallpaper: Boolean,
    onDismiss: () -> Unit,
    onShortcutClick: (AppShortcut) -> Unit,
    onAppInfo: (AppKey) -> Unit,
    onRemove: (Long) -> Unit,
    onUninstallOrDisable: (AppKey, Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 12.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 264.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.zemin.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight

        // Re-render the pressed icon above the scrim at its exact screen coordinates.
        // Basılan simgeyi karartmanın üstünde tam ekran konumunda yeniden çiz.
        Box(
            modifier = Modifier.offset {
                IntOffset(state.anchor.left.roundToInt(), state.anchor.top.roundToInt())
            },
        ) {
            if (state.isDock) {
                AppIconBadge(
                    key = state.entry.key,
                    themed = themedIcons,
                    size = AppIconDefaults.IconSize,
                    iconShape = iconShape,
                )
            } else {
                AppIcon(
                    key = state.entry.key,
                    label = state.entry.label,
                    themed = themedIcons,
                    onClick = onDismiss,
                    showLabel = showLabels,
                    onWallpaper = onWallpaper,
                    iconShape = iconShape,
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
        val menuY = when {
            aboveY >= minY -> aboveY
            belowY <= maxY -> belowY
            else -> aboveY.coerceIn(minY, maxY)
        }
        val menuX = (anchorCenterX - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))

        Surface(
            modifier = Modifier
                .offset { IntOffset(menuX, menuY) }
                .width(264.dp)
                .onSizeChanged { menuSize = it }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(20.dp),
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
                            icon = HomeIcons.RemoveFromHome,
                            label = stringResource(R.string.home_action_remove),
                            onClick = { onRemove(state.placedItemId) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    MenuFooterButton(
                        icon = if (state.isSystemApp) HomeIcons.Disable else RubyIcons.Delete,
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
 * Long-press menu on empty home space: 248 dp card at the touched point, 0.5 flat scrim.
 * Boş ana ekran alanına uzun basma menüsü: dokunulan yerde 248 dp kart, 0.5 düz karartma.
 */
@Composable
internal fun HomeEmptySpaceMenuOverlay(
    point: MenuPoint,
    layoutLocked: Boolean,
    onDismiss: () -> Unit,
    onAddWidget: () -> Unit,
    onWallpaper: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 248.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.zemin.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 164.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val menuX = (point.x.roundToInt() - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))
        val menuY = (point.y.roundToInt() - effectiveH / 2).coerceIn(minY, maxY)

        Surface(
            modifier = Modifier
                .offset { IntOffset(menuX, menuY) }
                .width(248.dp)
                .onSizeChanged { menuSize = it }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(20.dp),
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
            }
        }
    }
}

/**
 * Long-press menu for a placed widget: Remove, plus size toggle (4×2 / 4×1) for Music widgets.
 * Yerleştirilmiş widget uzun basma menüsü: Kaldır, Müzik widget'larında ek olarak boyut değişimi (4×2 / 4×1).
 */
@Composable
internal fun HomeWidgetMenuOverlay(
    state: WidgetMenuState,
    onDismiss: () -> Unit,
    onResize: (Long, WidgetKind) -> Unit,
    onRemove: (Long) -> Unit,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 10.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 220.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val alternateMusicKind = when (state.kind) {
        WidgetKind.MUSIC -> WidgetKind.MUSIC_COMPACT
        WidgetKind.MUSIC_COMPACT -> WidgetKind.MUSIC
        else -> null
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.zemin.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val anchorCenterX = ((state.anchor.left + state.anchor.right) * 0.5f).roundToInt()
        val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
        val effectiveH = if (menuSize.height > 0) menuSize.height else with(density) { 112.dp.roundToPx() }
        val minY = statusTopPx + marginPx
        val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
        val aboveY = state.anchor.top.roundToInt() - gapPx - effectiveH
        val belowY = state.anchor.bottom.roundToInt() + gapPx
        val menuY = when {
            belowY <= maxY -> belowY
            aboveY >= minY -> aboveY
            else -> ((state.anchor.top + state.anchor.bottom) * 0.5f - effectiveH / 2f)
                .roundToInt()
                .coerceIn(minY, maxY)
        }
        val menuX = (anchorCenterX - effectiveW / 2)
            .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))

        Surface(
            modifier = Modifier
                .offset { IntOffset(menuX, menuY) }
                .width(220.dp)
                .onSizeChanged { menuSize = it }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(20.dp),
            color = colors.yuzey2,
            border = BorderStroke(1.dp, colors.kenar),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                if (alternateMusicKind != null) {
                    val labelRes = if (alternateMusicKind == WidgetKind.MUSIC_COMPACT) {
                        R.string.widget_action_size_compact
                    } else {
                        R.string.widget_action_size_large
                    }
                    EmptyMenuRow(
                        icon = RubyIcons.AspectRatio,
                        label = stringResource(labelRes),
                        onClick = { onResize(state.placedItemId, alternateMusicKind) },
                    )
                    HorizontalDivider(thickness = 1.dp, color = colors.kenar)
                }
                EmptyMenuRow(
                    icon = HomeIcons.RemoveFromHome,
                    label = stringResource(R.string.widget_action_remove),
                    onClick = { onRemove(state.placedItemId) },
                )
            }
        }
    }
}

@Composable
private fun EmptyMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Centered folder card: title + 4-column app grid; tapping outside dismisses.
 * Ortada klasör kartı: başlık + 4 sütun simge; dışarı dokununca kapanır.
 */
@Composable
internal fun HomeFolderOverlay(
    folder: OpenFolderState,
    themedIcons: Boolean,
    iconShape: IconShape,
    iconSize: Dp,
    showLabels: Boolean,
    badgedPackages: Set<String>,
    onDismiss: () -> Unit,
    onAppClick: (AppKey) -> Unit,
) {
    val colors = RubyTheme.colors
    val title = folder.name.ifBlank { stringResource(R.string.home_folder_untitled) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.zemin.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(24.dp),
            color = colors.yuzey2,
            border = BorderStroke(1.dp, colors.kenar),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                val rows = folder.apps.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        AppIcon(
                                            key = entry.key,
                                            label = entry.label,
                                            themed = themedIcons,
                                            onClick = { onAppClick(entry.key) },
                                            showLabel = showLabels,
                                            onWallpaper = false,
                                            iconShape = iconShape,
                                            iconSize = iconSize,
                                            badge = entry.key.packageName in badgedPackages,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
