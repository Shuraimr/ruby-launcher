// Global UI corner radius tokens driven by CornerStyle, Settings.cornerStrength (0..100) and UiStyle.
// Why centralized: 50 + MATERIAL + EXPRESSIVE reproduces today's exact Material shapes, lower values
// sharpen down to 0 dp, higher values soften further, and FIXED applies one uniform radius everywhere.
//
// CornerStyle, Settings.cornerStrength (0..100) ve UiStyle ile sürülen genel arayüz köşe token'ları.
// Neden merkezî: 50 + MATERIAL + EXPRESSIVE bugünkü Material biçimlerini birebir korur, düşük değerler
// 0 dp'ye kadar keskinleştirir, yüksek değerler daha da yuvarlar, FIXED her yüzeyde aynı yarıçapı uygular.
package com.shurai.ruby.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.UiStyle
import kotlin.math.roundToInt

private const val CLASSIC_CORNER_MULTIPLIER = 0.75f
private const val MAX_FIXED_CORNER_DP = 32f

/**
 * Pure corner radius calculation shared by [RubyCorners] and unit tests.
 * - [cornerStrength] == 0 always yields 0 dp (fully sharp).
 * - [CornerStyle.MATERIAL]: 0..50 maps 0x..1.0x (50 = today's exact Material shapes), 50..100 maps 1.0x..1.5x.
 * - [CornerStyle.FIXED]: uniform radius across all non-zero surfaces (0 -> 0 dp, 50 -> 16 dp, 100 -> 32 dp).
 * - [UiStyle.CLASSIC]: multiplies the resulting radius by 0.75x for slightly tighter corners.
 *
 * [RubyCorners] ve birim testlerin paylaştığı saf köşe yarıçapı hesabı.
 * - [cornerStrength] == 0 her zaman 0 dp döner (tam keskin).
 * - [CornerStyle.MATERIAL]: 0..50 aralığı 0x..1,0x (50 = bugünkü Material biçimleri), 50..100 aralığı 1,0x..1,5x.
 * - [CornerStyle.FIXED]: sıfırdan büyük tüm yüzeylerde tek tip yarıçap (0 -> 0 dp, 50 -> 16 dp, 100 -> 32 dp).
 * - [UiStyle.CLASSIC]: biraz daha küçük köşeler için sonucu 0,75x ile çarpar.
 */
fun computeCornerRadiusDp(
    baseDp: Float,
    cornerStyle: CornerStyle,
    cornerStrength: Int,
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
): Float {
    val strength = cornerStrength.coerceIn(Settings.MIN_CORNER_STRENGTH, Settings.MAX_CORNER_STRENGTH)
    if (baseDp <= 0f || strength == 0) return 0f
    val styleFactor = if (uiStyle == UiStyle.CLASSIC) CLASSIC_CORNER_MULTIPLIER else 1f
    val raw = when (cornerStyle) {
        CornerStyle.MATERIAL -> {
            val scale = if (strength <= 50) {
                strength / 50f
            } else {
                1f + ((strength - 50) / 50f) * 0.5f
            }
            baseDp * scale
        }

        CornerStyle.FIXED -> {
            (strength / 100f) * MAX_FIXED_CORNER_DP
        }
    }
    return (raw * styleFactor).coerceAtLeast(0f)
}

@Immutable
class RubyCorners(
    val cornerStyle: CornerStyle = CornerStyle.MATERIAL,
    cornerStrength: Int = Settings.DEFAULT_CORNER_STRENGTH,
    val uiStyle: UiStyle = UiStyle.EXPRESSIVE,
) {
    val cornerStrength: Int = cornerStrength.coerceIn(
        Settings.MIN_CORNER_STRENGTH,
        Settings.MAX_CORNER_STRENGTH,
    )

    /** Effective scale factor relative to Material defaults (1.0f at strength 50 + EXPRESSIVE). / Material varsayılanına göre etkin ölçek. */
    val scale: Float = computeCornerRadiusDp(100f, CornerStyle.MATERIAL, this.cornerStrength, uiStyle) / 100f

    fun dp(base: Dp): Dp = computeCornerRadiusDp(
        baseDp = base.value,
        cornerStyle = cornerStyle,
        cornerStrength = cornerStrength,
        uiStyle = uiStyle,
    ).dp

    fun shape(base: Dp): Shape = RoundedCornerShape(dp(base))

    fun shape(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp,
    ): Shape = RoundedCornerShape(
        topStart = dp(topStart),
        topEnd = dp(topEnd),
        bottomEnd = dp(bottomEnd),
        bottomStart = dp(bottomStart),
    )

    val pill: Shape = when {
        this.cornerStrength == 0 -> RoundedCornerShape(0.dp)
        cornerStyle == CornerStyle.FIXED -> RoundedCornerShape(dp(24.dp))
        else -> {
            val styleFactor = if (uiStyle == UiStyle.CLASSIC) CLASSIC_CORNER_MULTIPLIER else 1f
            val percent = (this.cornerStrength.coerceAtMost(50) * styleFactor).roundToInt().coerceIn(0, 50)
            RoundedCornerShape(percent = percent)
        }
    }

    override fun equals(other: Any?): Boolean =
        other is RubyCorners &&
            other.cornerStyle == cornerStyle &&
            other.cornerStrength == cornerStrength &&
            other.uiStyle == uiStyle

    override fun hashCode(): Int {
        var result = cornerStyle.hashCode()
        result = 31 * result + cornerStrength
        result = 31 * result + uiStyle.hashCode()
        return result
    }
}

/**
 * Maps Material 3 default corner sizes (4/8/12/16/28 dp) through [RubyCorners.dp] so stock M3
 * surfaces (dialogs, dropdown menus) match RUBY's corner style and strength.
 *
 * Material 3 varsayılan köşe boyutlarını (4/8/12/16/28 dp) [RubyCorners.dp] üzerinden eşler;
 * böylece hazır M3 bileşenleri (iletişim kutusu, açılır menü) RUBY köşe stiline ve gücüne uyar.
 */
internal fun RubyCorners.toMaterialShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(dp(4.dp)),
    small = RoundedCornerShape(dp(8.dp)),
    medium = RoundedCornerShape(dp(12.dp)),
    large = RoundedCornerShape(dp(16.dp)),
    extraLarge = RoundedCornerShape(dp(28.dp)),
)
