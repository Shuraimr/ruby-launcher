// Stateless Material 3 Battery widget (2×2): `ton` container, big `tonUstu` percentage,
// spring-animated 10 dp rounded progress bars (`tonUstu` 18% track, `vurgu` fill), and optional
// Bluetooth headset battery row underneath.
//
// Durumsuz Material 3 Pil widget'ı (2×2): `ton` zemin, büyük `tonUstu` yüzde, yayla akan 10 dp
// yuvarlak çubuklar (iz `tonUstu` %18, dolgu `vurgu`) ve altta varsa Bluetooth kulaklık satırı.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

/**
 * 2×2 Material 3 tonal Battery widget (168×184 dp).
 * - Container: `ton`, 28 dp rounded corners.
 * - Top: "Phone · 35 min" (12 sp `tonUstu` 80%), big percentage (40 sp SemiBold `tonUstu`),
 *   10 dp rounded progress bar (`tonUstu` 18% track, `vurgu` fill — `uyari`/`kritik` when low).
 * - Bottom (when connected): headset name, 22 sp SemiBold percentage, same 10 dp bar.
 * - Progress bars flow with a spring animation whenever levels change.
 *
 * 2×2 Material 3 tonlu Pil widget'ı (168×184 dp).
 * - Zemin: `ton`, 28 dp köşe.
 * - Üst: "Telefon · 35 dk" (12 sp `tonUstu` %80), büyük yüzde (40 sp SemiBold `tonUstu`),
 *   10 dp yuvarlak çubuk (iz `tonUstu` %18, dolgu `vurgu` — düşük seviyede `uyari`/`kritik`).
 * - Alt (bağlıysa): kulaklık adı, 22 sp SemiBold yüzde, aynı 10 dp çubuk.
 * - Değer değişince çubuklar yay animasyonuyla akar.
 */
@Composable
fun BatteryWidget(
    state: BatteryWidgetState,
    onAction: (BatteryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val bt = state.bluetoothDevice
    val phoneLabel = stringResource(R.string.widget_battery_phone)
    val headerText = when {
        state.isCharging && state.phoneLevel >= 100 ->
            "$phoneLabel · ${stringResource(R.string.widget_battery_full)}"
        state.isCharging && state.chargeRemainingMinutes != null ->
            "$phoneLabel · ${stringResource(R.string.widget_battery_short_min, state.chargeRemainingMinutes)}"
        state.isCharging ->
            "$phoneLabel · ${stringResource(R.string.widget_battery_charging)}"
        else -> phoneLabel
    }

    WidgetCard(
        modifier = modifier,
        containerColor = colors.ton,
        borderColor = colors.tonUstu.copy(alpha = 0.12f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = { onAction(BatteryAction.OpenBatterySettings) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = if (bt != null) Arrangement.SpaceBetween else Arrangement.Center,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = headerText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${state.phoneLevel}%",
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.tonUstu,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                BatteryProgressBar(
                    level = state.phoneLevel,
                    fillColor = batteryFillColor(state.phoneLevel, colors),
                    trackColor = colors.tonUstu.copy(alpha = 0.18f),
                )
            }

            if (bt != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = bt.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tonUstu.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${bt.level}%",
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tonUstu,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    BatteryProgressBar(
                        level = bt.level,
                        fillColor = batteryFillColor(bt.level, colors),
                        trackColor = colors.tonUstu.copy(alpha = 0.18f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryProgressBar(
    level: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val motion = RubyTheme.motion
    val targetFraction = (level / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = motion.springSpec(),
        label = "batteryBarProgress",
    )
    val pillShape = RubyTheme.corners.pill
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(pillShape)
            .background(trackColor),
    ) {
        if (animatedFraction > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFraction)
                    .clip(pillShape)
                    .background(fillColor),
            )
        }
    }
}

private fun batteryFillColor(level: Int, colors: RubyColors): Color = when {
    level <= 20 -> colors.kritik
    level <= 35 -> colors.uyari
    else -> colors.vurgu
}
