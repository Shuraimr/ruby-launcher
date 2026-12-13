// Stateless drag-and-drop visual layers for the home screen:
// top target pills ("Remove" / "Uninstall"), dashed origin/target outlines, empty-cell dots,
// folder creation ring + pill, widget resize handle + size pill, and floating dragged preview.
//
// Ana ekran için durumsuz sürükle-bırak görsel katmanları:
// üst hedef hapları ("Ekrandan al" / "Kaldır"), kesik başlangıç/hedef çerçeveleri, boş hücre noktaları,
// klasör oluşturma halkası + hapı, widget boyut tutamacı + boyut hapı ve yüzen sürüklenen önizleme.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.widget.AgendaWidget
import com.shurai.ruby.feature.home.widget.BatteryWidget
import com.shurai.ruby.feature.home.widget.ClockWidget
import com.shurai.ruby.feature.home.widget.ContactsWidget
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicCompactWidget
import com.shurai.ruby.feature.home.widget.MusicWidget
import com.shurai.ruby.feature.home.widget.QuickWidget

/**
 * Top drag bar shown during active drags: "Remove" pill, plus "Uninstall"/"Disable" pill for apps.
 * Etkin sürükleme boyunca üstte görünen hedefler: "Ekrandan al" ve uygulamalarda "Kaldır"/"Devre dışı".
 */
@Composable
internal fun DragTopTargetsBar(
    item: DraggedItem,
    activeTarget: DragTopTarget?,
    onRemoveBounds: (Rect) -> Unit,
    onUninstallBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isApp = item is DraggedItem.App
    val isSystemApp = (item as? DraggedItem.App)?.isSystemApp == true

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DragTargetPill(
            icon = RubyIcons.RemoveFromHome,
            label = stringResource(R.string.drag_action_remove),
            active = activeTarget == DragTopTarget.REMOVE,
            activeBackground = RubyTheme.colors.ton,
            activeContent = RubyTheme.colors.tonUstu,
            modifier = Modifier.onGloballyPositioned { onRemoveBounds(it.boundsInRoot()) },
        )
        if (isApp) {
            DragTargetPill(
                icon = if (isSystemApp) RubyIcons.Disable else RubyIcons.Delete,
                label = stringResource(
                    if (isSystemApp) R.string.drag_action_disable else R.string.drag_action_uninstall,
                ),
                active = activeTarget == DragTopTarget.UNINSTALL,
                activeBackground = RubyTheme.colors.uyari,
                activeContent = RubyTheme.colors.zemin,
                modifier = Modifier.onGloballyPositioned { onUninstallBounds(it.boundsInRoot()) },
            )
        }
    }
}

@Composable
private fun DragTargetPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeBackground: Color,
    activeContent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val scale by animateFloatAsState(
        targetValue = if (active) 1.06f else 1f,
        animationSpec = motion.tweenSpec(140),
        label = "dragPillScale",
    )
    val bg = if (active) activeBackground else colors.yuzey2
    val fg = if (active) activeContent else colors.yazi
    val border = if (active) activeBackground else colors.kenar

    Surface(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RubyTheme.corners.pill,
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = if (active) 6.dp else 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Dashed drop/origin cell outline: corner 22 dp, 18% fill, dashed 2 dp stroke in `ton` (valid) or `uyari` (invalid).
 * Kesik başlangıç/hedef hücre çerçevesi: köşe 22 dp, %18 dolgu, `ton` (geçerli) ya da `uyari` (sığmıyor) kesik çizgi.
 */
@Composable
internal fun DashedCellFrame(
    valid: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
) {
    val colors = RubyTheme.colors
    val scaledCorner = RubyTheme.corners.dp(cornerRadius)
    val strokeColor = if (valid) colors.ton else colors.uyari
    val fillColor = strokeColor.copy(alpha = 0.18f)

    Canvas(modifier = modifier) {
        val radiusPx = scaledCorner.toPx()
        val strokePx = 2.dp.toPx()
        val inset = strokePx / 2f
        val rectSize = size.copy(
            width = (size.width - strokePx).coerceAtLeast(0f),
            height = (size.height - strokePx).coerceAtLeast(0f),
        )
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(inset, inset),
            size = rectSize,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(inset, inset),
            size = rectSize,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(
                width = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            ),
        )
    }
}

/**
 * Empty grid cell dot shown during drag: 4 dp circle in `yazi` at 28% alpha.
 * Sürükleme sırasında boş hücrelerde görünen 4 dp nokta (`yazi` %28).
 */
@Composable
internal fun EmptyCellDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(RubyTheme.colors.yazi.copy(alpha = 0.28f)),
    )
}

/**
 * Animated folder creation / add-to-folder circle behind the hovered app/folder:
 * scales 0.8 → 1 in 200 ms, `yuzey3` fill + 2 dp `ton` border.
 *
 * Hedef simgenin altında açılan klasör halkası: 200 ms'de 0.8 → 1 büyür, `yuzey3` dolgu + 2 dp `ton` kenar.
 */
@Composable
internal fun FolderDropRing(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    var appeared by remember { mutableStateOf(!motion.animationsEnabled) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.8f,
        animationSpec = motion.tweenSpec(200),
        label = "folderRingScale",
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.yuzey3)
            .border(2.dp, colors.ton, CircleShape),
    )
}

/**
 * Pill shown above the folder target ("Create folder" / "Add to folder").
 * Klasör hedefinin üstünde görünen hap ("Klasör oluştur" / "Klasöre ekle").
 */
@Composable
internal fun FolderDropHintPill(
    kind: FolderDropKind,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = modifier,
        shape = RubyTheme.corners.pill,
        color = colors.ton,
        shadowElevation = 4.dp,
    ) {
        Text(
            text = stringResource(
                if (kind == FolderDropKind.CREATE) R.string.drag_folder_create else R.string.drag_folder_add,
            ),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.tonUstu,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/**
 * Bottom 40×6 dp `ton` widget resize handle inside a 44 dp touch target, plus optional "4 × 2" badge.
 * 44 dp dokunma alanı içinde alt kenardaki 40×6 dp `ton` boyut tutamacı ve isteğe bağlı "4 × 2" hapı.
 */
@Composable
internal fun WidgetResizeHandle(
    spanX: Int,
    spanY: Int,
    showBadge: Boolean,
    valid: Boolean,
    onStartResize: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    var handleTopLeft by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showBadge) {
            WidgetSizeBadge(spanX = spanX, spanY = spanY, valid = valid)
            Spacer(Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 44.dp)
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInRoot()
                    handleTopLeft = Offset(rect.left, rect.top)
                }
                .pointerInput(onStartResize) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        onStartResize(handleTopLeft + down.position)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 6.dp)
                    .clip(RubyTheme.corners.pill)
                    .background(if (valid) colors.ton else colors.uyari),
            )
        }
    }
}

/** "4 × 2" size badge shown while resizing. / Boyutlandırırken görünen "4 × 2" hapı. */
@Composable
internal fun WidgetSizeBadge(
    spanX: Int,
    spanY: Int,
    valid: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = modifier,
        shape = RubyTheme.corners.pill,
        color = if (valid) colors.ton else colors.uyari,
        shadowElevation = 4.dp,
    ) {
        Text(
            text = stringResource(R.string.widget_resize_badge, spanX, spanY),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (valid) colors.tonUstu else colors.zemin,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Floating preview of the dragged item drawn on the top overlay 24 dp above the finger using
 * `graphicsLayer` (no relayout per frame).
 *
 * Sürüklenen öğenin üst katmanda parmağın 24 dp üstünde `graphicsLayer` ile çizilen önizlemesi
 * (kare başına yeniden düzen yok).
 */
@Composable
internal fun FloatingDraggedItemLayer(
    dragState: HomeDragUiState,
    widgetStates: HomeWidgetsUiState,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    cellWidth: Dp,
    cellHeight: Dp,
    colGap: Dp,
    rowGap: Dp,
) {
    if (dragState.widgetResize != null) return
    val density = LocalDensity.current
    val liftUpPx = with(density) { 24.dp.toPx() }
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners

    when (val item = dragState.item) {
        is DraggedItem.App -> {
            val previewSize = iconSize
            val halfPx = with(density) { (previewSize / 2).toPx() }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = dragState.pointerPosition.x - halfPx
                        translationY = dragState.pointerPosition.y - halfPx - liftUpPx
                        scaleX = 1.08f
                        scaleY = 1.08f
                        shadowElevation = 12.dp.toPx()
                    },
            ) {
                AppIconBadge(
                    key = item.entry.key,
                    style = iconStyle,
                    cornerPercent = iconCornerPercent,
                    iconShape = iconShape,
                    size = previewSize,
                )
            }
        }

        is DraggedItem.Folder -> {
            val isBox = item.spanX >= 2 && item.spanY >= 2
            val previewW = if (isBox) (cellWidth * item.spanX + colGap * (item.spanX - 1)) else iconSize
            val previewH = if (isBox) (cellHeight * item.spanY + rowGap * (item.spanY - 1)) else iconSize
            val halfW = with(density) { (previewW / 2).toPx() }
            val halfH = with(density) { (previewH / 2).toPx() }
            val smallPad = iconSize * SMALL_FOLDER_PADDING_RATIO
            val smallGap = iconSize * SMALL_FOLDER_GAP_RATIO
            val smallMini = (iconSize - smallPad * 2 - smallGap) / 2f
            Surface(
                modifier = Modifier
                    .size(width = previewW, height = previewH)
                    .graphicsLayer {
                        translationX = dragState.pointerPosition.x - halfW
                        translationY = dragState.pointerPosition.y - halfH - liftUpPx
                        scaleX = 1.04f
                        scaleY = 1.04f
                        alpha = 0.92f
                        shadowElevation = 12.dp.toPx()
                    },
                shape = if (isBox) corners.shape(32.dp) else iconShape.toComposeShape(iconCornerPercent),
                color = if (isBox) colors.yuzey2.copy(alpha = 0.92f) else colors.yuzey3.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, colors.ton),
            ) {
                FolderPreviewIcons(
                    apps = item.apps.take(4),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = if (isBox) 44.dp else smallMini,
                    gap = if (isBox) 10.dp else smallGap,
                    modifier = Modifier.padding(if (isBox) 14.dp else smallPad),
                )
            }
        }

        is DraggedItem.Widget -> {
            val previewW = (cellWidth * item.spanX + colGap * (item.spanX - 1)).coerceAtLeast(120.dp)
            val previewH = (cellHeight * item.spanY + rowGap * (item.spanY - 1)).coerceAtLeast(72.dp)
            val halfW = with(density) { (previewW / 2).toPx() }
            val halfH = with(density) { (previewH / 2).toPx() }
            Box(
                modifier = Modifier
                    .size(width = previewW, height = previewH)
                    .graphicsLayer {
                        translationX = dragState.pointerPosition.x - halfW
                        translationY = dragState.pointerPosition.y - halfH - liftUpPx
                        scaleX = 0.96f
                        scaleY = 0.96f
                        alpha = 0.9f
                        shadowElevation = 14.dp.toPx()
                    }
                    .border(
                        width = 2.dp,
                        color = if (dragState.isTargetValid) colors.ton else colors.uyari,
                        shape = corners.shape(28.dp),
                    ),
            ) {
                StaticWidgetPreview(kind = item.kind, widgetStates = widgetStates, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
internal fun FolderPreviewIcons(
    apps: List<com.shurai.ruby.core.model.AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    miniSize: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            apps.getOrNull(0)?.let {
                AppIconBadge(it.key, style = iconStyle, cornerPercent = iconCornerPercent, iconShape = iconShape, size = miniSize)
            } ?: Spacer(Modifier.size(miniSize))
            apps.getOrNull(1)?.let {
                AppIconBadge(it.key, style = iconStyle, cornerPercent = iconCornerPercent, iconShape = iconShape, size = miniSize)
            } ?: Spacer(Modifier.size(miniSize))
        }
        if (apps.size > 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                apps.getOrNull(2)?.let {
                    AppIconBadge(it.key, style = iconStyle, cornerPercent = iconCornerPercent, iconShape = iconShape, size = miniSize)
                } ?: Spacer(Modifier.size(miniSize))
                apps.getOrNull(3)?.let {
                    AppIconBadge(it.key, style = iconStyle, cornerPercent = iconCornerPercent, iconShape = iconShape, size = miniSize)
                } ?: Spacer(Modifier.size(miniSize))
            }
        }
    }
}

internal const val SMALL_FOLDER_PADDING_RATIO = 0.11f
internal const val SMALL_FOLDER_GAP_RATIO = 0.07f

@Composable
private fun StaticWidgetPreview(
    kind: WidgetKind,
    widgetStates: HomeWidgetsUiState,
    modifier: Modifier = Modifier,
) {
    when (kind) {
        WidgetKind.MUSIC -> MusicWidget(state = widgetStates.music, onAction = {}, modifier = modifier)
        WidgetKind.MUSIC_COMPACT -> MusicCompactWidget(state = widgetStates.music, onAction = {}, modifier = modifier)
        WidgetKind.AGENDA -> AgendaWidget(state = widgetStates.agenda, onAction = {}, modifier = modifier)
        WidgetKind.CLOCK -> ClockWidget(state = widgetStates.clock, onAction = {}, modifier = modifier)
        WidgetKind.BATTERY -> BatteryWidget(state = widgetStates.battery, onAction = {}, modifier = modifier)
        WidgetKind.QUICK -> QuickWidget(state = widgetStates.quick, onAction = {}, modifier = modifier)
        WidgetKind.CONTACTS -> ContactsWidget(state = widgetStates.contacts, onAction = {}, modifier = modifier)
    }
}
