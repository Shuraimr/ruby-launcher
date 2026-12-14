// Motion tokens: durations, easing and spring, honouring both the system "remove animations"
// setting and the user's in-app animation speed multiplier.
// Hareket token'ları: süreler, eğri ve yay; hem sistemin "animasyonları kaldır" ayarına hem de
// kullanıcının uygulama içi animasyon hızı çarpanına uyar.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import com.shurai.ruby.core.model.UiStyle
import kotlin.math.roundToInt

/**
 * [animationsEnabled] is false when ANIMATOR_DURATION_SCALE is 0 OR the user chose AnimationSpeed.OFF.
 * Then every spec snaps immediately. When enabled, durations are scaled by [speedMultiplier] (1.5, 1.0 or 0.6),
 * and [uiStyle] switches between springy Expressive motion and standard-easing Classic motion.
 *
 * ANIMATOR_DURATION_SCALE 0 ise veya kullanıcı AnimationSpeed.OFF seçtiyse [animationsEnabled] false olur;
 * her animasyon anında biter. Açıkken süreler [speedMultiplier] (1,5, 1,0 veya 0,6) ile çarpılır ve
 * [uiStyle] yaylı İfadeli hareket ile standart eğrili Klasik hareket arasında seçim yapar.
 */
@Immutable
class RubyMotion(
    val animationsEnabled: Boolean,
    val speedMultiplier: Float = if (animationsEnabled) 1f else 0f,
    val uiStyle: UiStyle = UiStyle.EXPRESSIVE,
) {
    val easing: Easing = FastOutSlowInEasing

    /** Returns the scaled duration in ms, or 0 when animations are disabled. / Ölçeklenmiş süreyi ms cinsinden döner; kapalıysa 0. */
    fun duration(durationMillis: Int): Int {
        if (!animationsEnabled || speedMultiplier <= 0f) return 0
        return (durationMillis * speedMultiplier).roundToInt().coerceAtLeast(1)
    }

    fun <T> tweenSpec(
        durationMillis: Int,
        easing: Easing = this.easing,
    ): FiniteAnimationSpec<T> =
        if (animationsEnabled && speedMultiplier > 0f) {
            tween(durationMillis = duration(durationMillis), easing = easing)
        } else {
            snap()
        }

    /** Context menu / popup enter (180 ms; EaseCikis in Expressive, standard easing in Classic). / Bağlam menüsü açılışı. */
    fun <T> menuEnter(): FiniteAnimationSpec<T> =
        tweenSpec(MENU, if (uiStyle == UiStyle.CLASSIC) FastOutSlowInEasing else EaseCikis)

    /** Context menu / popup exit (130 ms, EaseGiris / standard). / Bağlam menüsü kapanışı. */
    fun <T> menuExit(): FiniteAnimationSpec<T> =
        tweenSpec(CIKIS, if (uiStyle == UiStyle.CLASSIC) FastOutSlowInEasing else EaseGiris)

    /** Bottom sheet enter (280 ms; EaseAc in Expressive, standard easing in Classic). / Alt sayfa açılışı. */
    fun <T> sheetEnter(): FiniteAnimationSpec<T> =
        tweenSpec(SAYFA, if (uiStyle == UiStyle.CLASSIC) FastOutSlowInEasing else EaseAc)

    /** Bottom sheet exit (280×0.65 = 182 ms). / Alt sayfa kapanışı. */
    fun <T> sheetExit(): FiniteAnimationSpec<T> =
        tweenSpec(SAYFA_CIKIS, if (uiStyle == UiStyle.CLASSIC) FastOutSlowInEasing else EaseGiris)

    /** Scrim fade-in (180 ms linear). / Perde açılışı (180 ms doğrusal). */
    fun <T> scrimEnter(): FiniteAnimationSpec<T> = tweenSpec(MENU, LinearEasing)

    /** Scrim fade-out (130 ms linear). / Perde kapanışı (130 ms doğrusal). */
    fun <T> scrimExit(): FiniteAnimationSpec<T> = tweenSpec(CIKIS, LinearEasing)

    /** Reaction bounce (300 ms; EaseYay in Expressive, standard easing in Classic). / Tepki animasyonu. */
    fun <T> popSpec(): FiniteAnimationSpec<T> =
        tweenSpec(POP, if (uiStyle == UiStyle.CLASSIC) FastOutSlowInEasing else EaseYay)

    fun <T> springSpec(): AnimationSpec<T> =
        if (!animationsEnabled || speedMultiplier <= 0f) {
            snap()
        } else if (uiStyle == UiStyle.CLASSIC) {
            // Classic style replaces springs with standard easing curves.
            // Klasik stil yaylar yerine standart easing eğrileri kullanır.
            tweenSpec(ORTA, FastOutSlowInEasing)
        } else {
            val stiffness = when {
                speedMultiplier < 1f -> Spring.StiffnessMedium
                speedMultiplier > 1f -> Spring.StiffnessLow
                else -> Spring.StiffnessMediumLow
            }
            spring(dampingRatio = SPRING_DAMPING, stiffness = stiffness)
        }

    companion object {
        const val HIZLI = 150
        const val ORTA = 250
        const val EKRAN = 320
        const val YAVAS = 400
        const val SPRING_DAMPING = 0.85f

        // Motion language tokens from rubychat (Figma 190:2028 card G).
        // rubychat hareket dili token'ları (Figma 190:2028 kart G).
        const val MENU = 180
        const val CIKIS = 130
        const val SAYFA = 280
        const val SAYFA_CIKIS = 182
        const val POP = 300
        const val MENU_PRESS = 120

        val EaseCikis: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
        val EaseGiris: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
        val EaseAc: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        val EaseYay: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    }
}
