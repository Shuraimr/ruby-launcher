// Shared haptic feedback helper honouring the user's HapticsLevel setting (OFF / LIGHT / STRONG).
// Why centralized: every interactive surface in RUBY calls rememberRubyHaptics() instead of raw
// LocalHapticFeedback so turning haptics off or changing strength works everywhere at once.
//
// Kullanıcının HapticsLevel ayarına (Kapalı / Hafif / Belirgin) uyan ortak dokunma titreşimi yardımcısı.
// Neden merkezî: RUBY'deki tüm etkileşimler ham LocalHapticFeedback yerine rememberRubyHaptics() kullanır;
// titreşimi kapatmak veya şiddetini değiştirmek tek seferde her yerde geçerli olur.
package com.shurai.ruby.core.designsystem.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.shurai.ruby.core.model.HapticsLevel

enum class RubyHapticKind {
    TICK,
    LONG_PRESS,
    CONFIRM,
}

@Stable
class RubyHaptics internal constructor(
    private val view: View,
    private val composeHaptics: HapticFeedback,
    private val level: HapticsLevel,
) {
    /** Triggers haptic feedback at the user's chosen strength; no-op when OFF. / Seçilen düzeyde titreşim verir; kapalıyken boş. */
    fun perform(kind: RubyHapticKind, overrideLevel: HapticsLevel = level) {
        when (overrideLevel) {
            HapticsLevel.OFF -> Unit

            HapticsLevel.LIGHT -> when (kind) {
                RubyHapticKind.TICK -> composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                RubyHapticKind.LONG_PRESS -> view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                RubyHapticKind.CONFIRM -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }

            HapticsLevel.STRONG -> when (kind) {
                RubyHapticKind.TICK -> view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                RubyHapticKind.LONG_PRESS -> composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                RubyHapticKind.CONFIRM -> view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            }
        }
    }

    fun tick(overrideLevel: HapticsLevel = level) = perform(RubyHapticKind.TICK, overrideLevel)

    fun longPress(overrideLevel: HapticsLevel = level) = perform(RubyHapticKind.LONG_PRESS, overrideLevel)

    fun confirm(overrideLevel: HapticsLevel = level) = perform(RubyHapticKind.CONFIRM, overrideLevel)
}

@Composable
fun rememberRubyHaptics(): RubyHaptics {
    val view = LocalView.current
    val composeHaptics = LocalHapticFeedback.current
    val level = RubyTheme.hapticsLevel
    return remember(view, composeHaptics, level) {
        RubyHaptics(view = view, composeHaptics = composeHaptics, level = level)
    }
}
