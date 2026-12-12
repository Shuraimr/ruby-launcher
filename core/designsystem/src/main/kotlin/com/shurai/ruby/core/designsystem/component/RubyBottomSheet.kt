// Shared in-tree bottom sheet matching rubychat's motion language (Figma 190:2028 card G):
// 280 ms soft landing, 1:1 finger drag with proportional scrim fade, nestedScroll handoff when inner
// content is at the top, velocity/distance dismiss threshold, BackHandler, and navigation bar insets.
//
// rubychat hareket diline uyan ortak ağaç içi alt sayfa (Figma 190:2028 kart G):
// 280 ms yumuşak iniş, perdeyi mesafeyle solduran 1:1 parmak sürüklemesi, iç kaydırma en üstteyken
// nestedScroll devri, hız/mesafe kapanış eşiği, BackHandler ve içeride gezinme çubuğu boşluğu.
package com.shurai.ruby.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val SHEET_DISMISS_FRACTION = 0.30f
private const val SHEET_FLING_VELOCITY_PX_PER_MS = 0.5f
private const val SHEET_MIN_FLING_DRAG_DP = 24f
private const val SHEET_DRAG_CLOSE_MIN_MS = 100
private const val SHEET_DRAG_CLOSE_MAX_MS = 200
private val SheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Animated dismiss trigger provided inside [RubyBottomSheet] content so close buttons or item picks
 * play the full slide-out animation before invoking `onDismissRequest`, even under legacy `if (open)` callers.
 *
 * [RubyBottomSheet] içeriğine verilen animasyonlu kapatma tetikleyicisi; kapat düğmesi ya da seçenek
 * tıklaması, eski `if (open)` çağırıcılarında bile önce tam kapanış animasyonunu oynatıp sonra
 * `onDismissRequest` çağırır.
 */
val LocalRubyBottomSheetDismiss = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Bottom sheet: slides up, drag-to-dismiss from the handle/header area, scrim included, system back closes.
 * Alt sayfa: alttan kayar, tutamaç/başlıktan sürüklenerek kapanır, perde dâhil, sistem geri tuşu kapatır.
 */
@Composable
fun RubyBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.5f,
    dragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = RubyTheme.motion
    val currentMotion by rememberUpdatedState(motion)
    val currentVisible by rememberUpdatedState(visible)
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var mounted by remember { mutableStateOf(visible) }
    var closing by remember { mutableStateOf(false) }
    var needsReset by remember { mutableStateOf(false) }
    if (visible && !mounted) {
        mounted = true
        closing = false
        needsReset = true
    }

    val openProgress = remember {
        Animatable(if (visible && !motion.animationsEnabled) 1f else 0f)
    }
    val scrimProgress = remember {
        Animatable(if (visible && !motion.animationsEnabled) 1f else 0f)
    }
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }

    val minFlingDistancePx = with(density) { SHEET_MIN_FLING_DRAG_DP.dp.toPx() }

    LaunchedEffect(visible) {
        val m = currentMotion
        if (visible) {
            closing = false
            if (!m.animationsEnabled) {
                needsReset = false
                openProgress.snapTo(1f)
                scrimProgress.snapTo(1f)
            } else {
                if (needsReset) {
                    needsReset = false
                    openProgress.snapTo(0f)
                    scrimProgress.snapTo(0f)
                }
                coroutineScope {
                    launch { openProgress.animateTo(1f, m.sheetEnter()) }
                    launch { scrimProgress.animateTo(1f, m.scrimEnter()) }
                }
            }
        } else if (mounted) {
            closing = true
            if (openProgress.value > 0.001f || scrimProgress.value > 0.001f) {
                if (!m.animationsEnabled) {
                    openProgress.snapTo(0f)
                    scrimProgress.snapTo(0f)
                } else {
                    coroutineScope {
                        launch { openProgress.animateTo(0f, m.sheetExit()) }
                        launch { scrimProgress.animateTo(0f, m.scrimExit()) }
                    }
                }
            }
            mounted = false
            closing = false
        }
    }

    if (!mounted) return

    val isInteractive = visible && !closing

    val requestClose: () -> Unit = remember(scope) {
        {
            if (!closing && currentVisible) {
                closing = true
                scope.launch {
                    val m = currentMotion
                    if (!m.animationsEnabled) {
                        openProgress.snapTo(0f)
                        scrimProgress.snapTo(0f)
                    } else {
                        coroutineScope {
                            launch { openProgress.animateTo(0f, m.sheetExit()) }
                            launch { scrimProgress.animateTo(0f, m.scrimExit()) }
                        }
                    }
                    currentOnDismiss()
                }
            }
        }
    }

    fun applyDragDelta(deltaPx: Float): Float {
        if (!currentVisible || closing) return 0f
        val h = sheetHeightPx.coerceAtLeast(1f)
        val currentDragPx = (1f - openProgress.value) * h
        val nextDragPx = (currentDragPx + deltaPx).coerceIn(0f, h)
        val consumed = nextDragPx - currentDragPx
        if (consumed != 0f) {
            val nextOpen = (1f - nextDragPx / h).coerceIn(0f, 1f)
            // UNDISPATCHED updates Animatable synchronously on the input frame so the sheet tracks 1:1.
            // UNDISPATCHED Animatable'ı giriş karesinde anında günceller; sayfa parmağı 1:1 izler.
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                openProgress.snapTo(nextOpen)
                scrimProgress.snapTo(nextOpen)
            }
        }
        return consumed
    }

    suspend fun settleAfterDrag(velocityPxPerSec: Float) {
        if (!currentVisible || closing) return
        val h = sheetHeightPx.coerceAtLeast(1f)
        val currentOpen = openProgress.value
        if (currentOpen >= 0.999f) return

        val draggedPx = (1f - currentOpen) * h
        val velocityPxPerMs = velocityPxPerSec / 1000f
        val passedDistance = (1f - currentOpen) > SHEET_DISMISS_FRACTION
        val passedVelocity = velocityPxPerMs > SHEET_FLING_VELOCITY_PX_PER_MS && draggedPx >= minFlingDistancePx
        val m = currentMotion

        if (passedDistance || passedVelocity) {
            closing = true
            if (!m.animationsEnabled) {
                openProgress.snapTo(0f)
                scrimProgress.snapTo(0f)
            } else {
                val remainingPx = currentOpen * h
                val rawDurationMs = if (velocityPxPerMs > 0.1f) {
                    (remainingPx / velocityPxPerMs)
                        .roundToInt()
                        .coerceIn(SHEET_DRAG_CLOSE_MIN_MS, SHEET_DRAG_CLOSE_MAX_MS)
                } else {
                    (RubyMotion.SAYFA_CIKIS * currentOpen)
                        .roundToInt()
                        .coerceIn(SHEET_DRAG_CLOSE_MIN_MS, SHEET_DRAG_CLOSE_MAX_MS)
                }
                val spec = m.tweenSpec<Float>(rawDurationMs, RubyMotion.EaseGiris)
                coroutineScope {
                    launch { openProgress.animateTo(0f, spec) }
                    launch { scrimProgress.animateTo(0f, spec) }
                }
            }
            currentOnDismiss()
        } else {
            if (!m.animationsEnabled) {
                openProgress.snapTo(1f)
                scrimProgress.snapTo(1f)
            } else {
                val springSpec = m.springSpec<Float>()
                coroutineScope {
                    launch { openProgress.animateTo(1f, springSpec) }
                    launch { scrimProgress.animateTo(1f, springSpec) }
                }
            }
        }
    }

    BackHandler(enabled = isInteractive) {
        requestClose()
    }

    val draggableState = rememberDraggableState { deltaPx ->
        applyDragDelta(deltaPx)
    }

    val nestedScrollConnection = remember(scope, minFlingDistancePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && openProgress.value < 0.999f) {
                    return Offset(0f, applyDragDelta(available.y))
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Only start pulling the sheet down once inner scrollable content reaches its top.
                // İç kaydırılabilir içerik en üstteyken sayfayı aşağı çekmeye başla.
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    return Offset(0f, applyDragDelta(available.y))
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (openProgress.value < 0.999f && currentVisible && !closing) {
                    settleAfterDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (openProgress.value < 0.999f && currentVisible && !closing) {
                    settleAfterDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val colors = RubyTheme.colors
    val scrimInteraction = remember { MutableInteractionSource() }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim tied to scrimProgress in draw phase (tracks drag distance 1:1 while pulling).
        // Çizim aşamasında scrimProgress'e bağlı perde (sürüklerken mesafeyle orantılı solar).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = scrimProgress.value * scrimAlpha
                }
                .background(colors.zemin)
                .then(
                    if (isInteractive) {
                        Modifier.clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            onClick = requestClose,
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        // Stationary drag & nestedScroll host so graphicsLayer translation never shifts touch deltas.
        // Sabit sürükleme/nestedScroll konağı; graphicsLayer kaydırması dokunma farklarını bozmaz.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .nestedScroll(nestedScrollConnection)
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    enabled = isInteractive,
                    onDragStopped = { velocity ->
                        scope.launch { settleAfterDrag(velocity) }
                    },
                ),
        ) {
            CompositionLocalProvider(LocalRubyBottomSheetDismiss provides requestClose) {
                RubySheetSurface(
                    dragHandle = dragHandle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            sheetHeightPx = size.height.toFloat().coerceAtLeast(1f)
                        }
                        .graphicsLayer {
                            translationY = size.height * (1f - openProgress.value)
                        }
                        .blockTouchesWhen(!isInteractive)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    content = content,
                )
            }
        }
    }
}

/**
 * Stateless bottom sheet rendered at a fixed [openProgress] (1f = open, 0.6f = dragged 40% down,
 * 0f = closed) and [scrimProgress] (0f..1f) for deterministic screenshot tests.
 *
 * Kararlı ekran görüntüsü testleri için sabit [openProgress] (1f = açık, 0.6f = %40 aşağı çekilmiş,
 * 0f = kapalı) ve [scrimProgress] (0f..1f) değerleriyle çizilen durumsuz alt sayfa.
 */
@Composable
fun RubyBottomSheetFrame(
    openProgress: Float,
    modifier: Modifier = Modifier,
    scrimProgress: Float = openProgress,
    scrimAlpha: Float = 0.5f,
    dragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val open = openProgress.coerceIn(0f, 1f)
    Box(modifier = modifier.fillMaxSize()) {
        RubyScrimFrame(
            progress = scrimProgress,
            alpha = scrimAlpha,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            RubySheetSurface(
                dragHandle = dragHandle,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = size.height * (1f - open)
                    },
                content = content,
            )
        }
    }
}

@Composable
private fun RubySheetSurface(
    dragHandle: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = modifier,
        shape = SheetTopShape,
        color = colors.yuzey1,
        border = BorderStroke(1.dp, colors.kenarInce),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            if (dragHandle) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(colors.kenar),
                    )
                }
            }
            content()
        }
    }
}
