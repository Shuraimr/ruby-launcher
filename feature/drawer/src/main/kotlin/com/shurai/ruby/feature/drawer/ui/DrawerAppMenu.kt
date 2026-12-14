// Long-press menu for drawer app icons: matches the home menu style, with "Add to home" (hidden when full).
// Scales/fades from the pressed icon's center via RubyScrim + RubyAnimatedPopup and keeps content
// retained through exit so dismissal animates smoothly.
//
// Çekmece uygulama simgeleri için uzun basma menüsü: ana ekran menüsüyle aynı stil, doluysa gizlenen
// "Ana ekrana ekle". Basılan simgenin merkezinden RubyScrim + RubyAnimatedPopup ile ölçeklenir ve
// kapanış animasyonu bitene dek içeriği korur.
package com.shurai.ruby.feature.drawer.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.RubyAnimatedPopup
import com.shurai.ruby.core.designsystem.component.RubyPopupFrame
import com.shurai.ruby.core.designsystem.component.RubyScrim
import com.shurai.ruby.core.designsystem.component.RubyScrimFrame
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.component.rememberRetained
import com.shurai.ruby.core.designsystem.component.rubyMenuPressHighlight
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.feature.drawer.R
import com.shurai.ruby.feature.drawer.vm.DrawerAppMenuState
import com.shurai.ruby.feature.drawer.vm.DrawerShortcutRow
import kotlin.math.roundToInt

private const val DRAWER_MENU_SCRIM_ALPHA = 0.72f

@Composable
internal fun DrawerAppMenuOverlay(
    state: DrawerAppMenuState?,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabels: Boolean,
    canAddToHome: Boolean,
    onDismiss: () -> Unit,
    onShortcutClick: (AppShortcut) -> Unit,
    onAppInfo: (AppKey) -> Unit,
    onAddToHome: (AppKey) -> Unit,
    onUninstallOrDisable: (AppKey, Boolean) -> Unit,
) {
    val retained = rememberRetained(state) ?: return
    var dismissing by remember(state) { mutableStateOf(false) }
    var overlayMounted by remember { mutableStateOf(state != null) }
    if (state != null && !overlayMounted) {
        overlayMounted = true
    }
    if (!overlayMounted && state == null) return

    val isVisible = state != null && !dismissing
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 12.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 264.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler(enabled = isVisible) {
        dismissing = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight

        RubyScrim(
            visible = isVisible,
            onClick = { dismissing = true },
            alpha = DRAWER_MENU_SCRIM_ALPHA,
        )

        if (overlayMounted) {
            Box(
                modifier = Modifier.offset {
                    IntOffset(retained.anchor.left.roundToInt(), retained.anchor.top.roundToInt())
                },
            ) {
                AppIcon(
                    key = retained.entry.key,
                    label = retained.entry.label,
                    style = iconStyle,
                    onClick = { if (isVisible) dismissing = true },
                    showLabel = showLabels,
                    onWallpaper = false,
                    iconShape = iconShape,
                    cornerPercent = iconCornerPercent,
                    iconSize = iconSize,
                )
            }
        }

        val placement = computeDrawerMenuPlacement(
            state = retained,
            menuSize = menuSize,
            menuWidthPx = menuWidthPx,
            estimatedHeightPx = with(density) { 120.dp.roundToPx() },
            screenW = screenW,
            screenH = screenH,
            statusTopPx = statusTopPx,
            navBottomPx = navBottomPx,
            gapPx = gapPx,
            marginPx = marginPx,
        )

        RubyAnimatedPopup(
            visible = isVisible,
            transformOrigin = placement.transformOrigin,
            modifier = Modifier.offset { IntOffset(placement.menuX, placement.menuY) },
            onExitFinished = {
                overlayMounted = false
                if (dismissing) {
                    onDismiss()
                }
            },
        ) {
            DrawerAppMenuCard(
                state = retained,
                canAddToHome = canAddToHome,
                onSizeChanged = { menuSize = it },
                onShortcutClick = onShortcutClick,
                onAppInfo = onAppInfo,
                onAddToHome = onAddToHome,
                onUninstallOrDisable = onUninstallOrDisable,
            )
        }
    }
}

/**
 * Stateless drawer app menu snapshot at an explicit open [progress] (0f..1f) for screenshot tests.
 * Ekran görüntüsü testleri için açık açılış ilerlemesiyle ([progress] 0f..1f) durumsuz çekmece menüsü.
 */
@Composable
fun DrawerAppMenuPreview(
    state: DrawerAppMenuState,
    progress: Float,
    iconStyle: IconStyle = IconStyle.DEPTH,
    iconShape: IconShape = IconShape.ROUNDED,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    iconSize: Dp = 56.dp,
    showLabels: Boolean = true,
    canAddToHome: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 12.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val menuWidthPx = with(density) { 264.dp.roundToPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight

        RubyScrimFrame(
            progress = progress,
            alpha = DRAWER_MENU_SCRIM_ALPHA,
        )

        Box(
            modifier = Modifier.offset {
                IntOffset(state.anchor.left.roundToInt(), state.anchor.top.roundToInt())
            },
        ) {
            AppIcon(
                key = state.entry.key,
                label = state.entry.label,
                style = iconStyle,
                onClick = {},
                showLabel = showLabels,
                onWallpaper = false,
                iconShape = iconShape,
                cornerPercent = iconCornerPercent,
                iconSize = iconSize,
            )
        }

        val placement = computeDrawerMenuPlacement(
            state = state,
            menuSize = menuSize,
            menuWidthPx = menuWidthPx,
            estimatedHeightPx = with(density) { 120.dp.roundToPx() },
            screenW = screenW,
            screenH = screenH,
            statusTopPx = statusTopPx,
            navBottomPx = navBottomPx,
            gapPx = gapPx,
            marginPx = marginPx,
        )

        RubyPopupFrame(
            progress = progress,
            transformOrigin = placement.transformOrigin,
            modifier = Modifier.offset { IntOffset(placement.menuX, placement.menuY) },
        ) {
            DrawerAppMenuCard(
                state = state,
                canAddToHome = canAddToHome,
                onSizeChanged = { menuSize = it },
                onShortcutClick = {},
                onAppInfo = {},
                onAddToHome = {},
                onUninstallOrDisable = { _, _ -> },
            )
        }
    }
}

private data class DrawerMenuPlacement(
    val menuX: Int,
    val menuY: Int,
    val transformOrigin: TransformOrigin,
)

private fun computeDrawerMenuPlacement(
    state: DrawerAppMenuState,
    menuSize: IntSize,
    menuWidthPx: Int,
    estimatedHeightPx: Int,
    screenW: Int,
    screenH: Int,
    statusTopPx: Int,
    navBottomPx: Int,
    gapPx: Int,
    marginPx: Int,
): DrawerMenuPlacement {
    val anchorCenterX = (state.anchor.left + state.anchor.right) * 0.5f
    val anchorCenterY = (state.anchor.top + state.anchor.bottom) * 0.5f
    val effectiveW = if (menuSize.width > 0) menuSize.width else menuWidthPx
    val effectiveH = if (menuSize.height > 0) menuSize.height else estimatedHeightPx
    val minY = statusTopPx + marginPx
    val maxY = (screenH - navBottomPx - marginPx - effectiveH).coerceAtLeast(minY)
    val aboveY = state.anchor.top.roundToInt() - gapPx - effectiveH
    val belowY = state.anchor.bottom.roundToInt() + gapPx
    val menuY = when {
        aboveY >= minY -> aboveY
        belowY <= maxY -> belowY
        else -> aboveY.coerceIn(minY, maxY)
    }
    val menuX = (anchorCenterX.roundToInt() - effectiveW / 2)
        .coerceIn(marginPx, (screenW - marginPx - effectiveW).coerceAtLeast(marginPx))
    // Root the scale origin at the pressed icon's center relative to the menu card.
    // Ölçek kökünü menü kartına göre basılan simgenin merkezine hizala.
    val pivotX = ((anchorCenterX - menuX) / effectiveW.toFloat()).coerceIn(0f, 1f)
    val pivotY = ((anchorCenterY - menuY) / effectiveH.toFloat()).coerceIn(0f, 1f)
    return DrawerMenuPlacement(
        menuX = menuX,
        menuY = menuY,
        transformOrigin = TransformOrigin(pivotX, pivotY),
    )
}

@Composable
private fun DrawerAppMenuCard(
    state: DrawerAppMenuState,
    canAddToHome: Boolean,
    onSizeChanged: (IntSize) -> Unit,
    onShortcutClick: (AppShortcut) -> Unit,
    onAppInfo: (AppKey) -> Unit,
    onAddToHome: (AppKey) -> Unit,
    onUninstallOrDisable: (AppKey, Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    RubySurface(
        modifier = Modifier
            .width(264.dp)
            .onSizeChanged(onSizeChanged)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        role = SurfaceRole.MENU,
        shape = RubyTheme.corners.shape(20.dp),
        color = colors.yuzey2,
        baseShadowElevation = 6.dp,
    ) {
        Column {
            if (state.shortcuts.isNotEmpty()) {
                state.shortcuts.forEach { row ->
                    DrawerShortcutItem(
                        row = row,
                        onClick = { onShortcutClick(row.shortcut) },
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = colors.kenar)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                DrawerMenuButton(
                    icon = RubyIcons.Info,
                    label = stringResource(DesignR.string.action_app_info),
                    onClick = { onAppInfo(state.entry.key) },
                    modifier = Modifier.weight(1f),
                )
                if (canAddToHome) {
                    DrawerMenuButton(
                        icon = RubyIcons.Add,
                        label = stringResource(R.string.drawer_action_add_home),
                        onClick = { onAddToHome(state.entry.key) },
                        modifier = Modifier.weight(1f),
                    )
                }
                DrawerMenuButton(
                    icon = if (state.isSystemApp) RubyIcons.Disable else RubyIcons.Delete,
                    label = stringResource(
                        if (state.isSystemApp) R.string.drawer_action_disable else DesignR.string.action_uninstall,
                    ),
                    onClick = { onUninstallOrDisable(state.entry.key, state.isSystemApp) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DrawerShortcutItem(
    row: DrawerShortcutRow,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = surfaces.rowMinHeight(48.dp))
            .rubyMenuPressHighlight(onClick = onClick)
            .padding(horizontal = surfaces.spacing(14.dp), vertical = surfaces.spacing(8.dp)),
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
private fun DrawerMenuButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    Column(
        modifier = modifier
            .heightIn(min = surfaces.rowMinHeight(60.dp))
            .rubyMenuPressHighlight(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = surfaces.spacing(8.dp)),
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
