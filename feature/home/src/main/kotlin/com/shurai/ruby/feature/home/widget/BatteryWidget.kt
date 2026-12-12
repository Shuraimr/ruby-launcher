// Stateless Battery widget (2×2): phone ring (plus optional Bluetooth ring) with yellow->red low levels.
// Durumsuz Pil widget'ı (2×2): telefon halkası (ve isteğe bağlı Bluetooth halkası), sarı->kırmızı düşük düzeyler.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

/**
 * 2×2 Battery widget (168×184 dp).
 * - Phone only (no connected BT device with battery): one larger centered ring + charge time label.
 * - Phone + Bluetooth device: two side-by-side rings with icons and short labels.
 * - Below 20% uses the red `kritik` token; 21..35% uses amber `uyari`; above uses `vurgu`.
 *
 * 2×2 Pil widget'ı (168×184 dp).
 * - Yalnız telefon (pili okunan bağlı BT aygıtı yok): ortada tek büyük halka + şarj süresi etiketi.
 * - Telefon + Bluetooth aygıtı: yan yana iki halka, simgeler ve kısa etiketler.
 * - %20 altı kırmızı `kritik` token'ını, %21..35 sarı `uyari`'yı, üstü `vurgu`'yu kullanır.
 */
@Composable
fun BatteryWidget(
    state: BatteryWidgetState,
    onAction: (BatteryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val bt = state.bluetoothDevice

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        onClick = { onAction(BatteryAction.OpenBatterySettings) },
    ) {
        if (bt == null) {
            SingleBatteryContent(state = state, colors = colors)
        } else {
            DualBatteryContent(state = state, bt = bt, colors = colors)
        }
    }
}

@Composable
private fun SingleBatteryContent(
    state: BatteryWidgetState,
    colors: RubyColors,
) {
    val ringColor = batteryRingColor(state.phoneLevel, colors)
    val subtitle = when {
        state.isCharging && state.phoneLevel >= 100 -> stringResource(R.string.widget_battery_full)
        state.isCharging && state.chargeRemainingMinutes != null ->
            stringResource(R.string.widget_battery_full_in_min, state.chargeRemainingMinutes)
        state.isCharging -> stringResource(R.string.widget_battery_charging)
        else -> stringResource(R.string.widget_battery_phone)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center,
        ) {
            BatteryRing(
                level = state.phoneLevel,
                ringColor = ringColor,
                trackColor = colors.yuzey3,
                strokeWidth = 9.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.isCharging) {
                    Icon(
                        imageVector = RubyIcons.Bolt,
                        contentDescription = null,
                        tint = ringColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = "${state.phoneLevel}%",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.yazi,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = subtitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DualBatteryContent(
    state: BatteryWidgetState,
    bt: BluetoothBatteryUi,
    colors: RubyColors,
) {
    val phoneSub = when {
        state.isCharging && state.chargeRemainingMinutes != null ->
            stringResource(R.string.widget_battery_short_min, state.chargeRemainingMinutes)
        state.isCharging -> stringResource(R.string.widget_battery_charging)
        else -> stringResource(R.string.widget_battery_phone)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallBatteryItem(
                level = state.phoneLevel,
                icon = if (state.isCharging) RubyIcons.Bolt else RubyIcons.PhoneAndroid,
                label = phoneSub,
                colors = colors,
                modifier = Modifier.weight(1f),
            )
            SmallBatteryItem(
                level = bt.level,
                icon = RubyIcons.Headphones,
                label = bt.name,
                colors = colors,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SmallBatteryItem(
    level: Int,
    icon: ImageVector,
    label: String,
    colors: RubyColors,
    modifier: Modifier = Modifier,
) {
    val ringColor = batteryRingColor(level, colors)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(62.dp),
            contentAlignment = Alignment.Center,
        ) {
            BatteryRing(
                level = level,
                ringColor = ringColor,
                trackColor = colors.yuzey3,
                strokeWidth = 6.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ringColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$level%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.yazi,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BatteryRing(
    level: Int,
    ringColor: Color,
    trackColor: Color,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val fraction = (level / 100f).coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
        if (fraction > 0f) {
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }
}

private fun batteryRingColor(level: Int, colors: RubyColors): Color = when {
    level <= 20 -> colors.kritik
    level <= 35 -> colors.uyari
    else -> colors.vurgu
}
