// Motion tokens: durations, easing and spring, honouring the system "remove animations" setting.
// Hareket token'ları: süreler, eğri ve yay; sistemin "animasyonları kaldır" ayarına uyar.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * animationsEnabled = false when ANIMATOR_DURATION_SCALE is 0. Then every spec snaps, because
 * Compose does not read that system setting on its own.
 *
 * ANIMATOR_DURATION_SCALE 0 ise animationsEnabled = false. O zaman her animasyon anında biter,
 * çünkü Compose bu sistem ayarını kendiliğinden okumaz.
 */
@Immutable
class RubyMotion(val animationsEnabled: Boolean) {
    val easing: Easing = FastOutSlowInEasing

    fun <T> tweenSpec(durationMillis: Int): AnimationSpec<T> =
        if (animationsEnabled) tween(durationMillis = durationMillis, easing = easing) else snap()

    fun <T> springSpec(): AnimationSpec<T> =
        if (animationsEnabled) {
            spring(dampingRatio = SPRING_DAMPING, stiffness = Spring.StiffnessMediumLow)
        } else {
            snap()
        }

    companion object {
        const val HIZLI = 150
        const val ORTA = 250
        const val YAVAS = 400
        const val SPRING_DAMPING = 0.85f
    }
}
