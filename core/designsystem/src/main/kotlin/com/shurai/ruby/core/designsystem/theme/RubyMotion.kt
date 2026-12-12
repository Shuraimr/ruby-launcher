// Motion tokens: durations, easing and spring, honouring both the system "remove animations"
// setting and the user's in-app animation speed multiplier.
// Hareket token'ları: süreler, eğri ve yay; hem sistemin "animasyonları kaldır" ayarına hem de
// kullanıcının uygulama içi animasyon hızı çarpanına uyar.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/**
 * [animationsEnabled] is false when ANIMATOR_DURATION_SCALE is 0 OR the user chose AnimationSpeed.OFF.
 * Then every spec snaps immediately. When enabled, durations are scaled by [speedMultiplier] (1.0 or 0.6).
 *
 * ANIMATOR_DURATION_SCALE 0 ise veya kullanıcı AnimationSpeed.OFF seçtiyse [animationsEnabled] false olur;
 * her animasyon anında biter. Açıkken süreler [speedMultiplier] (1.0 veya 0.6) ile çarpılır.
 */
@Immutable
class RubyMotion(
    val animationsEnabled: Boolean,
    val speedMultiplier: Float = if (animationsEnabled) 1f else 0f,
) {
    val easing: Easing = FastOutSlowInEasing

    /** Returns the scaled duration in ms, or 0 when animations are disabled. / Ölçeklenmiş süreyi ms cinsinden döner; kapalıysa 0. */
    fun duration(durationMillis: Int): Int {
        if (!animationsEnabled || speedMultiplier <= 0f) return 0
        return (durationMillis * speedMultiplier).roundToInt().coerceAtLeast(1)
    }

    fun <T> tweenSpec(durationMillis: Int): FiniteAnimationSpec<T> =
        if (animationsEnabled && speedMultiplier > 0f) {
            tween(durationMillis = duration(durationMillis), easing = easing)
        } else {
            snap()
        }

    fun <T> springSpec(): AnimationSpec<T> =
        if (animationsEnabled && speedMultiplier > 0f) {
            val stiffness = if (speedMultiplier < 1f) {
                Spring.StiffnessMedium
            } else {
                Spring.StiffnessMediumLow
            }
            spring(dampingRatio = SPRING_DAMPING, stiffness = stiffness)
        } else {
            snap()
        }

    companion object {
        const val HIZLI = 150
        const val ORTA = 250
        const val EKRAN = 320
        const val YAVAS = 400
        const val SPRING_DAMPING = 0.85f
    }
}
