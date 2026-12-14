// Shared animated overlay primitives: retained state for exit animations, flat scrim,
// origin-rooted popup scale/fade, and neutral 120 ms press highlight for menu rows.
// Why graphicsLayer + Animatable: runs transforms and alpha in the draw phase without relayout
// or idle frames, and honors RubyTheme.motion speed and reduced-motion settings everywhere.
//
// Ortak animasyonlu katman bileşenleri: kapanış animasyonu için son değer tutucu, düz perde,
// kökten ölçeklenen/solan açılır menü ve menü satırları için 120 ms nötr basma vurgusu.
// Neden graphicsLayer + Animatable: dönüşüm ve saydamlığı yeniden yerleşimsiz çizim aşamasında
// yürütür, boşta kare üretmez ve her yerde RubyTheme.motion hız/kapalı ayarlarına uyar.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val POPUP_ENTER_SCALE = 0.92f
private const val POPUP_EXIT_SCALE = 0.96f

// Plain holder avoids SnapshotState writes during composition while always reflecting the latest non-null value.
// Düz tutucu composition sırasında SnapshotState yazımından kaçınır ve hep son boş olmayan değeri saklar.
private class RetainedRef<T : Any>(var value: T?)

/**
 * Keeps the last non-null value so content can animate out after state becomes null.
 * Durum null olduktan sonra içeriğin kapanış animasyonunu oynatabilmesi için son boş olmayan değeri saklar.
 */
@Composable
fun <T : Any> rememberRetained(value: T?): T? {
    val holder = remember { RetainedRef(value) }
    if (value != null) {
        holder.value = value
    }
    return value ?: holder.value
}

/**
 * Full-screen flat backdrop scrim (0 -> [alpha] in 180 ms linear, exit in 130 ms linear).
 * Unmounts when fully hidden and ignores clicks while closing so double-taps cannot fire twice.
 *
 * Tam ekran düz karartma perdesi (0 -> [alpha] 180 ms doğrusal, kapanış 130 ms doğrusal).
 * Tamamen gizliyken ağaçtan kalkar, kapanırken tıklama almaz.
 */
@Composable
fun RubyScrim(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 0.5f,
) {
    val motion = RubyTheme.motion
    val currentMotion by rememberUpdatedState(motion)
    val currentOnClick by rememberUpdatedState(onClick)

    var mounted by remember { mutableStateOf(visible) }
    var needsReset by remember { mutableStateOf(false) }
    if (visible && !mounted) {
        mounted = true
        needsReset = true
    }

    val progress = remember {
        Animatable(if (visible && !motion.animationsEnabled) 1f else 0f)
    }

    LaunchedEffect(visible) {
        val m = currentMotion
        if (visible) {
            if (!m.animationsEnabled) {
                needsReset = false
                progress.snapTo(1f)
            } else {
                if (needsReset) {
                    needsReset = false
                    progress.snapTo(0f)
                }
                progress.animateTo(1f, m.scrimEnter())
            }
        } else if (mounted) {
            if (!m.animationsEnabled) {
                progress.snapTo(0f)
            } else {
                progress.animateTo(0f, m.scrimExit())
            }
            mounted = false
        }
    }

    if (!mounted) return

    val colors = RubyTheme.colors
    val effectiveAlpha = RubyTheme.surfaces.effectiveScrimAlpha(alpha)
    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = progress.value * effectiveAlpha
            }
            .background(colors.zemin)
            .then(
                if (visible) {
                    Modifier.clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = { currentOnClick() },
                    )
                } else {
                    Modifier
                },
            ),
    )
}

/**
 * Popup content that scales/fades from [transformOrigin]; stays composed until the exit animation ends.
 * Enter: scale 0.92 -> 1, alpha 0 -> 1 (180 ms, EaseCikis).
 * Exit: scale 1 -> 0.96, alpha 1 -> 0 (130 ms, EaseGiris); touches are blocked while closing.
 *
 * [transformOrigin] kökünden ölçeklenip beliren açılır içerik; kapanış animasyonu bitene dek ağaçta kalır.
 * Açılış: ölçek 0.92 -> 1, saydamlık 0 -> 1 (180 ms, EaseCikis).
 * Kapanış: ölçek 1 -> 0.96, saydamlık 1 -> 0 (130 ms, EaseGiris); kapanırken dokunma alınmaz.
 */
@Composable
fun RubyAnimatedPopup(
    visible: Boolean,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
    onExitFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val motion = RubyTheme.motion
    val currentMotion by rememberUpdatedState(motion)
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)

    var mounted by remember { mutableStateOf(visible) }
    var needsReset by remember { mutableStateOf(false) }
    if (visible && !mounted) {
        mounted = true
        needsReset = true
    }

    val scale = remember {
        Animatable(if (visible && !motion.animationsEnabled) 1f else POPUP_ENTER_SCALE)
    }
    val alpha = remember {
        Animatable(if (visible && !motion.animationsEnabled) 1f else 0f)
    }

    LaunchedEffect(visible) {
        val m = currentMotion
        if (visible) {
            if (!m.animationsEnabled) {
                needsReset = false
                scale.snapTo(1f)
                alpha.snapTo(1f)
            } else {
                if (needsReset) {
                    needsReset = false
                    scale.snapTo(POPUP_ENTER_SCALE)
                    alpha.snapTo(0f)
                }
                val spec = m.menuEnter<Float>()
                coroutineScope {
                    launch { scale.animateTo(1f, spec) }
                    launch { alpha.animateTo(1f, spec) }
                }
            }
        } else if (mounted) {
            if (!m.animationsEnabled) {
                scale.snapTo(POPUP_EXIT_SCALE)
                alpha.snapTo(0f)
            } else {
                val spec = m.menuExit<Float>()
                coroutineScope {
                    launch { scale.animateTo(POPUP_EXIT_SCALE, spec) }
                    launch { alpha.animateTo(0f, spec) }
                }
            }
            mounted = false
            currentOnExitFinished()
        }
    }

    if (!mounted) return

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                this.transformOrigin = transformOrigin
            }
            .blockTouchesWhen(!visible),
    ) {
        content()
    }
}

/**
 * Stateless scrim rendered at a fixed [progress] (0f..1f) for deterministic screenshot tests.
 * Kararlı ekran görüntüsü testleri için sabit [progress] (0f..1f) değerinde çizilen durumsuz perde.
 */
@Composable
fun RubyScrimFrame(
    progress: Float,
    modifier: Modifier = Modifier,
    alpha: Float = 0.5f,
) {
    val p = progress.coerceIn(0f, 1f)
    val colors = RubyTheme.colors
    val effectiveAlpha = RubyTheme.surfaces.effectiveScrimAlpha(alpha)
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = p * effectiveAlpha
            }
            .background(colors.zemin),
    )
}

/**
 * Stateless popup transform at an explicit enter [progress] (0f..1f) for deterministic screenshot tests.
 * At progress = 0.5f: scale = 0.96f, alpha = 0.5f.
 *
 * Kararlı ekran görüntüsü testleri için açık açılış ilerlemesiyle ([progress] 0f..1f) durumsuz menü dönüşümü.
 * progress = 0.5f iken ölçek = 0.96f, saydamlık = 0.5f olur.
 */
@Composable
fun RubyPopupFrame(
    progress: Float,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val p = progress.coerceIn(0f, 1f)
    val s = POPUP_ENTER_SCALE + (1f - POPUP_ENTER_SCALE) * p
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = s
            scaleY = s
            alpha = p
            this.transformOrigin = transformOrigin
        },
    ) {
        content()
    }
}

/**
 * Neutral 120 ms `yuzey3` press highlight for menu rows (replacing Material ripple for visual consistency),
 * drawn in the draw phase without recomposing the row.
 *
 * Menü satırları için 120 ms nötr `yuzey3` basma vurgusu (tutarlı görünüm için Material dalgası yerine);
 * satırı yeniden oluşturmadan çizim aşamasında boyar.
 */
@Composable
fun Modifier.rubyMenuPressHighlight(
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role = Role.Button,
): Modifier {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val highlightAlpha = animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = motion.tweenSpec(RubyMotion.MENU_PRESS, RubyMotion.EaseCikis),
        label = "menu_press_highlight",
    )
    return this
        .drawBehind {
            val a = highlightAlpha.value
            if (a > 0f) {
                drawRect(color = colors.yuzey3.copy(alpha = a))
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/**
 * Consumes every pointer event in the Initial pass while [block] is true so closing overlays
 * can never trigger a second click on child items.
 *
 * [block] true iken tüm dokunma olaylarını Initial aşamasında tüketir; kapanan katmanlardaki
 * alt öğelerde ikinci tıklama tetiklenmez.
 */
internal fun Modifier.blockTouchesWhen(block: Boolean): Modifier =
    if (!block) {
        this
    } else {
        this.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }
