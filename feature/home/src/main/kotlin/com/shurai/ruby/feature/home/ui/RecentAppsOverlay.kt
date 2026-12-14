// Vertical Recent Apps menu opened above the home Search pill (F4, v6).
// Supports hold-slide-release in a single pointer stream (newest app at bottom closest to finger),
// plus tap-to-open if released without moving. Replaces 07's horizontal RecentAppsOverlay card.
//
// Ana ekrandaki Ara hapının üstünde açılan dikey Son Kullanılanlar menüsü (F4, v6).
// Tek parmak hareketinde basılı tut-kaydır-bırak destekler (en yeni uygulama parmağa en yakın
// alttaki satırda); kıpırdamadan bırakılırsa menü açık kalır ve dokunarak açılır.
package com.shurai.ruby.feature.home.ui

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.feature.home.R
import kotlin.math.roundToInt

/**
 * Plain non-state hit-test map storing each recent app row's resting root coordinates so
 * hold-slide-release tracks accurately from the very first frame of the opening spring.
 *
 * Her son uygulama satırının yerleşik kök sınırlarını tutan düz harita; basılı tut-kaydır-bırak
 * açılış yayının ilk karesinden itibaren şaşmadan satırları algılar.
 */
internal class RecentMenuHitMap {
    var rows: List<Pair<AppEntry, Rect>> = emptyList()

    fun hitIndex(rootPosition: Offset): Int? {
        for (i in rows.indices) {
            if (rows[i].second.contains(rootPosition)) return i
        }
        return null
    }

    fun entryAt(index: Int): Pair<AppEntry, AndroidRect>? {
        val (entry, rect) = rows.getOrNull(index) ?: return null
        return entry to AndroidRect(
            rect.left.roundToInt(),
            rect.top.roundToInt(),
            rect.right.roundToInt(),
            rect.bottom.roundToInt(),
        )
    }
}

/**
 * Vertical Recent Apps popup anchored 12 dp above the home Search pill (F4, v6):
 * 240 dp wide, corner 24, `yuzey2` 97%, 1 dp `kenar` 60% border, growing upward with a spring
 * from bottom-center (`TransformOrigin(0.5f, 1f)`). Shows up to 5 recent apps ordered with the
 * newest app at the bottom row (closest to the finger on the pill).
 *
 * Ana ekrandaki Ara hapının 12 dp üstünde açılan dikey Son Kullanılanlar menüsü (F4, v6):
 * 240 dp genişlik, köşe 24, `yuzey2` %97, 1 dp `kenar` %60 çerçeve; alt-ortadan yayla yukarı
 * büyür. En çok 5 uygulamayı en yeni en altta (hapa ve parmağa en yakın) olacak şekilde dizer.
 */
@Composable
internal fun RecentAppsMenuOverlay(
    visible: Boolean,
    sourceBounds: Rect?,
    apps: List<AppEntry>,
    highlightedIndex: Int?,
    hitMap: RecentMenuHitMap,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    badgedPackages: Set<String>,
    onProgressChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onAppClick: (AppKey, AndroidRect?) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    // Newest app at the bottom so it sits right next to the user's finger on the Search pill.
    // En yeni uygulama en altta; Ara hapındaki parmağa en yakın satırda durur.
    val displayApps = remember(apps) { apps.take(5).reversed() }

    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else if (visible) 1f else 0f) }
    LaunchedEffect(visible, motion.animationsEnabled, motion.speedMultiplier) {
        if (visible) {
            if (motion.animationsEnabled) {
                val stiffness = if (motion.speedMultiplier < 1f) 580f else 420f
                progress.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = stiffness))
            } else {
                progress.snapTo(1f)
            }
        } else {
            if (motion.animationsEnabled) {
                val stiffness = if (motion.speedMultiplier < 1f) 720f else 560f
                progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = stiffness))
            } else {
                progress.snapTo(0f)
            }
            currentOnExitFinished()
        }
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value }.collect { value ->
            currentOnProgressChanged(value.coerceIn(0f, 1f))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Transparent outside-tap catcher (active once the menu is open).
        // Dışarı dokununca menüyü kapatan şeffaf arka alan.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (visible) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        val effectiveRowHeight = surfaces.rowMinHeight(RECENT_ROW_HEIGHT)
        val rowHeightPx = with(density) { effectiveRowHeight.toPx() }
        val bottomPadPx = with(density) { RECENT_MENU_BOTTOM_PAD.toPx() }
        val pillGapPx = with(density) { RECENT_MENU_PILL_GAP.toPx() }
        val screenMarginPx = with(density) { 12.dp.roundToPx() }
        val menuWidthPx = with(density) { RECENT_MENU_WIDTH.roundToPx() }

        Layout(
            content = {
                RubySurface(
                    modifier = Modifier
                        .width(RECENT_MENU_WIDTH)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    role = SurfaceRole.MENU,
                    shape = corners.shape(24.dp),
                    color = colors.yuzey2,
                    baseAlpha = 0.97f,
                    baseShadowElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = RECENT_MENU_BOTTOM_PAD),
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_apps_title),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.yazi2,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                        )

                        if (displayApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(effectiveRowHeight)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_recent_apps_empty),
                                    fontSize = 14.sp,
                                    color = colors.yazi2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            val rowShape = corners.shape(16.dp)
                            displayApps.forEachIndexed { index, entry ->
                                val highlighted = highlightedIndex == index
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(effectiveRowHeight)
                                        .padding(horizontal = 6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(rowShape)
                                            .background(
                                                if (highlighted) colors.ton.copy(alpha = 0.90f) else Color.Transparent,
                                            )
                                            .clickable(role = Role.Button) {
                                                val rect = hitMap.entryAt(index)?.second
                                                onAppClick(entry.key, rect)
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
                                            badge = entry.key.packageName in badgedPackages,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = entry.label,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (highlighted) colors.tonUstu else colors.yazi,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .then(if (visible) Modifier else Modifier.blockRecentMenuTouches()),
        ) { measurables, constraints ->
            val screenW = constraints.maxWidth.coerceAtLeast(1)
            val screenH = constraints.maxHeight.coerceAtLeast(1)
            val clampedMenuW = menuWidthPx.coerceAtMost((screenW - screenMarginPx * 2).coerceAtLeast(1))
            val menuPlaceable = measurables.first().measure(
                Constraints(
                    minWidth = clampedMenuW,
                    maxWidth = clampedMenuW,
                    maxHeight = (screenH - statusTopPx - navBottomPx - 32.dp.roundToPx()).coerceAtLeast(1),
                ),
            )
            val menuW = menuPlaceable.width
            val menuH = menuPlaceable.height

            // Anchor horizontally centered over the Search pill, bottom edge 12 dp above pill top.
            // Yatayda Ara hapıyla ortalı, alt kenarı hapın üst kenarından 12 dp yukarıda konumla.
            val pillRect = sourceBounds?.takeIf { it.width > 1f && it.height > 1f } ?: run {
                val fallbackW = 160.dp.toPx()
                val fallbackH = 40.dp.toPx()
                val bottom = (screenH - navBottomPx - 82.dp.toPx()).coerceAtLeast(fallbackH)
                val left = (screenW - fallbackW) * 0.5f
                Rect(left, bottom - fallbackH, left + fallbackW, bottom)
            }
            val menuLeft = (pillRect.center.x - menuW * 0.5f)
                .roundToInt()
                .coerceIn(screenMarginPx, (screenW - screenMarginPx - menuW).coerceAtLeast(screenMarginPx))
            val minTop = statusTopPx + screenMarginPx
            val maxBottom = (screenH - navBottomPx - screenMarginPx).coerceAtLeast(minTop + menuH)
            val desiredBottom = (pillRect.top - pillGapPx).roundToInt().coerceAtMost(maxBottom)
            val menuTop = (desiredBottom - menuH).coerceAtLeast(minTop)
            val menuBottom = menuTop + menuH

            // Populate resting hit-test rects for all rows immediately (independent of animation scale).
            // Animasyon ölçeğinden bağımsız olarak tüm satırların yerleşik sınırlarını hemen güncelle.
            hitMap.rows = if (displayApps.isEmpty()) {
                emptyList()
            } else {
                val n = displayApps.size
                List(n) { i ->
                    val rowBottom = menuBottom - bottomPadPx - (n - 1 - i) * rowHeightPx
                    val rowTop = rowBottom - rowHeightPx
                    displayApps[i] to Rect(
                        left = menuLeft.toFloat(),
                        top = rowTop,
                        right = (menuLeft + menuW).toFloat(),
                        bottom = rowBottom,
                    )
                }
            }

            layout(screenW, screenH) {
                menuPlaceable.placeWithLayer(menuLeft, menuTop) {
                    val f = progress.value
                    val fc = f.coerceIn(0f, 1f)
                    val s = lerp(0.76f, 1f, f)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    scaleX = s
                    scaleY = s
                    alpha = fc
                }
            }
        }
    }
}

private fun Modifier.blockRecentMenuTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

private val RECENT_MENU_WIDTH = 240.dp
private val RECENT_ROW_HEIGHT = 52.dp
private val RECENT_MENU_PILL_GAP = 12.dp
private val RECENT_MENU_BOTTOM_PAD = 8.dp
