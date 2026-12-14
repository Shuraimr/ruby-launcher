// Unified home search pill + niri/DMS-style flowing page indicator sitting right above the dock (Figma 197:3028).
// Why unified: saves vertical space over a separate dots row while morphing smoothly between
// "Search | dots" at rest and a full flowing page indicator during horizontal pager swipes.
//
// Dock'un hemen üstünde duran birleşik arama hapı + niri/DMS tarzı akan sayfa göstergesi (Figma 197:3028).
// Neden birleşik: ayrı nokta satırına göre dikey alan kazandırır; dururken "Ara | noktalar",
// sayfa kaydırırken ise hapın tamamı akan sayfa göstergesine dönüşür.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.feature.home.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Centered 40 dp hug-width pill above the dock:
 * - Left: 18 dp `vurgu` search icon + "Search"/"Ara" (15 sp Medium `yazi`).
 * - Middle (multi-page only): 1×16 dp `kenar` divider.
 * - Right (multi-page only): niri/DMS page indicator dots (5 dp passive `yazi2` 50%, 14×5 dp active `vurgu`).
 *
 * Pressing the search side springs the pill 40 -> 44 dp with `ton`/`tonUstu` and light haptic feedback;
 * tapping opens global search via container transform; long-pressing opens the Recent 4 apps card (D4).
 * Swiping home pages collapses the search side and expands the dots (6 dp, 7 dp gap, 20..42 dp flowing pill),
 * restoring "Search" ~350 ms after scrolling settles.
 *
 * Dock'un üstünde ortalı, içeriğe göre genişleyen 40 dp hap:
 * - Sol: 18 dp `vurgu` büyüteç + "Ara" (15 sp Medium `yazi`).
 * - Orta (çok sayfada): 1×16 dp `kenar` ayraç.
 * - Sağ (çok sayfada): niri/DMS sayfa göstergesi (5 dp pasif `yazi2` %50, 14×5 dp etkin `vurgu`).
 *
 * "Ara" tarafına basınca hap 40 → 44 dp (yay) büyür, `ton`/`tonUstu` olur ve hafif titreşim verir;
 * dokununca kap dönüşümüyle genel aramayı, uzun basınca son kullanılan 4 uygulama kartını (D4) açar.
 * Sayfa kaydırırken "Ara" içeri çekilir, noktalar büyüyüp akar; durduktan ~350 ms sonra "Ara" geri açılır.
 */
@Composable
internal fun HomeSearchPagePill(
    pageCount: Int,
    currentPage: Int,
    pageOffsetFraction: Float,
    isScrolling: Boolean,
    isRecentMenuOpen: Boolean,
    onSearchClick: () -> Unit,
    onRecentHoldStart: () -> Unit,
    onRecentHoldMove: (Offset) -> Unit,
    onRecentHoldRelease: (Offset, Boolean) -> Unit,
    onSelectPage: (Int) -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    previewScrollMode: Boolean = false,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val motion = RubyTheme.motion
    val haptics = rememberRubyHaptics()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current

    val showDots = pageCount > 1
    var isSearchPressed by remember { mutableStateOf(false) }
    var searchRowRootTopLeft by remember { mutableStateOf(Offset.Zero) }

    // Stay in pure page-indicator mode while scrolling and for ~350 ms after settling so rapid
    // consecutive swipes never jitter the "Search" label in and out.
    // Kaydırırken ve durduktan ~350 ms boyunca gösterge kipinde kal; art arda kaydırmada "Ara" titremez.
    var inScrollMode by remember(previewScrollMode) { mutableStateOf(previewScrollMode) }
    val activelyScrolling = showDots && !isRecentMenuOpen &&
        (previewScrollMode || isScrolling || abs(pageOffsetFraction) > 0.01f)
    LaunchedEffect(activelyScrolling, showDots) {
        if (!showDots) {
            inScrollMode = false
        } else if (activelyScrolling) {
            inScrollMode = true
        } else if (inScrollMode) {
            delay(SCROLL_RESTORE_DELAY_MS)
            inScrollMode = false
        }
    }

    val scrollModeProgress by animateFloatAsState(
        targetValue = if (inScrollMode && showDots) 1f else 0f,
        animationSpec = if (previewScrollMode) snap() else motion.tweenSpec(SCROLL_MORPH_MS),
        label = "pillScrollMode",
    )

    val isHighlighted = isSearchPressed || isRecentMenuOpen
    val pillHeight by animateDpAsState(
        targetValue = if (isSearchPressed) PILL_HEIGHT_PRESSED else PILL_HEIGHT_IDLE,
        animationSpec = if (motion.animationsEnabled) {
            spring(dampingRatio = 0.75f, stiffness = 450f)
        } else {
            snap()
        },
        label = "pillPressHeight",
    )

    val backgroundBaseColor by animateColorAsState(
        targetValue = if (isHighlighted) colors.ton else colors.yuzey2,
        animationSpec = motion.tweenSpec(120),
        label = "pillBgColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isHighlighted) colors.tonUstu else colors.vurgu,
        animationSpec = motion.tweenSpec(120),
        label = "pillIconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isHighlighted) colors.tonUstu else colors.yazi,
        animationSpec = motion.tweenSpec(120),
        label = "pillLabelColor",
    )

    val currentOnSearchClick by rememberUpdatedState(onSearchClick)
    val currentOnRecentHoldStart by rememberUpdatedState(onRecentHoldStart)
    val currentOnRecentHoldMove by rememberUpdatedState(onRecentHoldMove)
    val currentOnRecentHoldRelease by rememberUpdatedState(onRecentHoldRelease)
    val currentOnSelectPage by rememberUpdatedState(onSelectPage)
    val currentPageState by rememberUpdatedState(currentPage)
    val pageCountState by rememberUpdatedState(pageCount)

    val swipeThresholdPx = with(density) { PILL_SWIPE_THRESHOLD_DP.dp.toPx() }
    val touchSlopPx = viewConfig.touchSlop

    // Outer slot is fixed at 44 dp so the 40 -> 44 dp press spring never shifts the grid or dock.
    // Dış yuva 44 dp sabit; 40 → 44 dp basma yayı ızgara ve dock'u hiç zıplatmaz.
    Box(
        modifier = modifier.height(PILL_HEIGHT_PRESSED),
        contentAlignment = Alignment.Center,
    ) {
        RubySurface(
            modifier = Modifier
                .height(pillHeight)
                .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
                .pointerInput(showDots, isRecentMenuOpen, swipeThresholdPx) {
                    if (!showDots || isRecentMenuOpen) return@pointerInput
                    var dragAccum = 0f
                    var swiped = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragAccum = 0f
                            swiped = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            dragAccum += dragAmount
                            if (!swiped && abs(dragAccum) >= swipeThresholdPx) {
                                swiped = true
                                isSearchPressed = false
                                change.consume()
                                val total = pageCountState
                                val cur = currentPageState
                                val next = if (dragAccum < 0f) {
                                    (cur + 1).coerceAtMost(total - 1)
                                } else {
                                    (cur - 1).coerceAtLeast(0)
                                }
                                if (next != cur) {
                                    haptics.tick()
                                    currentOnSelectPage(next)
                                }
                            }
                        },
                        onDragEnd = {
                            dragAccum = 0f
                            swiped = false
                        },
                        onDragCancel = {
                            dragAccum = 0f
                            swiped = false
                        },
                    )
                },
            role = SurfaceRole.FOREGROUND,
            shape = corners.pill,
            color = backgroundBaseColor,
            baseAlpha = if (isHighlighted) 1f else 0.88f,
            borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenar.copy(alpha = 0.70f)),
            baseShadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val searchSideVisibleFraction = (1f - scrollModeProgress).coerceIn(0f, 1f)
                if (searchSideVisibleFraction > 0.01f) {
                    // Collapses width smoothly to 0 as scrollModeProgress -> 1 without jumping height.
                    // scrollModeProgress -> 1 olurken yüksekliği değiştirmeden genişliği 0'a çeker.
                    CollapsibleHorizontalBox(
                        fraction = searchSideVisibleFraction,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    searchRowRootTopLeft = coords.positionInRoot()
                                }
                                .graphicsLayer {
                                    alpha = ((searchSideVisibleFraction - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                }
                                // Same-pointer hold-slide-release (F4): short tap opens Search,
                                // holding past long-press opens the vertical Recent Apps menu and
                                // keeps tracking the finger up into rows until release.
                                // Tek parmak basılı tut-kaydır-bırak (F4): kısa dokunuş Aramayı
                                // açar; uzun basınca dikey Son Kullanılanlar menüsü açılır ve
                                // parmak kalkana kadar aynı akışta satırlar izlenir.
                                .pointerInput(viewConfig, touchSlopPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        // Claim the press: otherwise the home screen's own long-press
                                        // (detectTapGestures on the root) fires at the same moment, enters
                                        // edit mode and the recent-apps menu is refused. Only the down is
                                        // consumed, so the pill's horizontal page swipe still works.
                                        // Dokunuşu sahiplen: yoksa ana ekranın kendi uzun basması (kökteki
                                        // detectTapGestures) aynı anda tetiklenip düzenleme modunu açar ve
                                        // son kullanılanlar menüsü reddedilir. Yalnız ilk dokunuş tüketilir;
                                        // hapın yatay sayfa kaydırması çalışmaya devam eder.
                                        down.consume()
                                        isSearchPressed = true
                                        haptics.tick()
                                        var upChange: PointerInputChange? = null
                                        var movedBeforeLongPress = false
                                        var cancelled = false
                                        val finishedBeforeTimeout = withTimeoutOrNull(viewConfig.longPressTimeoutMillis) {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null) {
                                                    cancelled = true
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    upChange = change
                                                    break
                                                }
                                                if (change.isConsumed || (change.position - down.position).getDistance() > touchSlopPx) {
                                                    movedBeforeLongPress = true
                                                    break
                                                }
                                            }
                                            true
                                        } != null

                                        if (!finishedBeforeTimeout) {
                                            // Long-press threshold reached: open menu and keep tracking the finger.
                                            // Uzun basış eşiği geçildi: menüyü aç ve parmağı izlemeyi sürdür.
                                            haptics.longPress()
                                            currentOnRecentHoldStart()
                                            var everMoved = false
                                            var lastRootPos = searchRowRootTopLeft + down.position
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    change?.consume()
                                                    isSearchPressed = false
                                                    currentOnRecentHoldRelease(lastRootPos, everMoved)
                                                    break
                                                }
                                                change.consume()
                                                if (!everMoved && (change.position - down.position).getDistance() > touchSlopPx) {
                                                    everMoved = true
                                                }
                                                lastRootPos = searchRowRootTopLeft + change.position
                                                currentOnRecentHoldMove(lastRootPos)
                                            }
                                        } else {
                                            isSearchPressed = false
                                            val up = upChange
                                            if (!cancelled && !movedBeforeLongPress && up != null && !up.isConsumed) {
                                                val moved = (up.position - down.position).getDistance()
                                                if (moved <= touchSlopPx) {
                                                    up.consume()
                                                    currentOnSearchClick()
                                                }
                                            }
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = RubyIcons.Search,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.home_search_pill_label),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = labelColor,
                                maxLines = 1,
                            )
                            if (showDots) {
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(width = 1.dp, height = 16.dp)
                                        .background(colors.kenar),
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                        }
                    }
                }

                if (showDots) {
                    val pageDesc = stringResource(
                        R.string.home_page_indicator_cd,
                        currentPage.coerceIn(0, pageCount - 1) + 1,
                        pageCount,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .semantics { contentDescription = pageDesc }
                            .clickable(role = Role.Button) {
                                haptics.tick()
                                onSelectPage((currentPage + 1) % pageCount)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        NiriPageDotsCanvas(
                            pageCount = pageCount,
                            currentPage = currentPage,
                            pageOffsetFraction = pageOffsetFraction,
                            scrollModeProgress = scrollModeProgress,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws the niri/DMS-style workspace/page indicator inside the pill:
 * - Idle (`scrollModeProgress = 0`): 5 dp dots, 5 dp gap, 14×5 dp active pill.
 * - Swiping (`scrollModeProgress = 1`): 6 dp dots, 7 dp gap, 20 dp base active pill stretching up to 42 dp
 *   as the leading edge advances to the next page before the trailing edge catches up.
 *
 * Hap içindeki niri/DMS tarzı sayfa göstergesini çizer:
 * - Boşta: 5 dp noktalar, 5 dp aralık, 14×5 dp etkin hap.
 * - Kaydırırken: 6 dp noktalar, 7 dp aralık, 20 dp etkin hap; sürükleme boyunca önce ön kenar ilerleyip
 *   sonra arka kenar yetişerek en çok 42 dp'ye uzar.
 */
@Composable
private fun NiriPageDotsCanvas(
    pageCount: Int,
    currentPage: Int,
    pageOffsetFraction: Float,
    scrollModeProgress: Float,
) {
    val colors = RubyTheme.colors
    val passiveColor = colors.yazi2.copy(alpha = 0.50f)
    val activeColor = colors.vurgu

    val dotDp = lerp(5f, 6f, scrollModeProgress).dp
    val gapDp = lerp(5f, 7f, scrollModeProgress).dp
    val baseActiveDp = lerp(14f, 20f, scrollModeProgress).dp
    val totalWidthDp = dotDp * (pageCount - 1) + baseActiveDp + gapDp * (pageCount - 1)

    Canvas(
        modifier = Modifier
            .width(totalWidthDp)
            .height(dotDp),
    ) {
        val dotPx = dotDp.toPx()
        val gapPx = gapDp.toPx()
        val baseActivePx = baseActiveDp.toPx()
        val maxStretchPx = MAX_ACTIVE_PILL_WIDTH_DP.dp.toPx()
        val stepPx = dotPx + gapPx
        val radius = dotPx * 0.5f

        val pos = (currentPage + pageOffsetFraction).coerceIn(0f, (pageCount - 1).toFloat())
        val baseIndex = floor(pos).toInt().coerceIn(0, pageCount - 1)
        val nextIndex = (baseIndex + 1).coerceAtMost(pageCount - 1)
        val t = (pos - baseIndex).coerceIn(0f, 1f)

        fun activeLeftFor(page: Int): Float = page * stepPx
        fun activeRightFor(page: Int): Float = activeLeftFor(page) + baseActivePx

        // Niri-style asymmetric stretch: right edge leads for t in 0..0.5, left edge catches up in 0.5..1.
        // Symmetric in reverse when swiping left (t goes 1 -> 0: left edge leads first, right edge catches up).
        // Niri tarzı akış: sağa giderken önce sağ kenar ilerler, sonra sol kenar yetişir; sola giderken tam tersi.
        val lead = (t * 2f).coerceIn(0f, 1f)
        val trail = ((t - 0.5f) * 2f).coerceIn(0f, 1f)

        var activeLeft = lerp(activeLeftFor(baseIndex), activeLeftFor(nextIndex), trail)
        var activeRight = lerp(activeRightFor(baseIndex), activeRightFor(nextIndex), lead)

        // Add subtle extra reach during mid-swipe while capping total width at 42 dp and canvas bounds.
        // Geçiş ortasında hafif ek uzama ekle; toplam genişliği en çok 42 dp ve tuval sınırıyla kısıtla.
        val midBoost = kotlin.math.sin(t * kotlin.math.PI).toFloat() * 4.dp.toPx() * scrollModeProgress
        activeLeft = (activeLeft - midBoost * 0.25f).coerceAtLeast(0f)
        activeRight = (activeRight + midBoost * 0.75f).coerceAtMost(size.width)
        if (activeRight - activeLeft > maxStretchPx) {
            val center = (activeLeft + activeRight) * 0.5f
            activeLeft = (center - maxStretchPx * 0.5f).coerceAtLeast(0f)
            activeRight = (activeLeft + maxStretchPx).coerceAtMost(size.width)
        }

        // Draw passive dots at their natural slots around the flowing active pill.
        // Pasif noktaları akan etkin hapın çevresindeki doğal yuvalarına çiz.
        for (i in 0 until pageCount) {
            val dotLeft = when {
                i < baseIndex -> i * stepPx
                i == baseIndex -> activeLeftFor(baseIndex)
                i == nextIndex -> activeRightFor(nextIndex) - dotPx
                else -> baseActivePx + gapPx + (i - 1) * stepPx
            }
            drawCircle(
                color = passiveColor,
                radius = radius,
                center = Offset(dotLeft + radius, radius),
            )
        }

        // Draw the active flowing pill on top so it smoothly merges over the destination dot.
        // Etkin akan hapı üste çiz; hedef noktanın üstünden akıcı biçimde geçer.
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(activeLeft, 0f),
            size = Size((activeRight - activeLeft).coerceAtLeast(dotPx), dotPx),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}

/**
 * Animates horizontal width from natural width down to 0 px smoothly without clipping height.
 * Yüksekliği kesmeden yatay genişliği doğal boydan 0 px'e yumuşakça küçültür.
 */
@Composable
private fun CollapsibleHorizontalBox(
    fraction: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0))
        val width = (placeable.width * fraction.coerceIn(0f, 1f)).roundToInt()
        layout(width, placeable.height) {
            if (width > 0) {
                placeable.placeRelative(0, 0)
            }
        }
    }
}

private val PILL_HEIGHT_IDLE = 40.dp
private val PILL_HEIGHT_PRESSED = 44.dp
private const val MAX_ACTIVE_PILL_WIDTH_DP = 42f
private const val PILL_SWIPE_THRESHOLD_DP = 24f
private const val SCROLL_RESTORE_DELAY_MS = 350L
private const val SCROLL_MORPH_MS = 200
