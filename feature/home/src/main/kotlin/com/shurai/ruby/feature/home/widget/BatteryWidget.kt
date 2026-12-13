// Stateless Material 3 Battery widget supporting Card (bar) and Ring (circular progress) styles,
// show-percentage toggle (G4), flexible 2×1..4×2 sizing, and non-truncating status header (Bug 3).
//
// Kart (çubuk) ve Halka (dairesel ilerleme) stillerini, yüzde göster anahtarını (G4), 2×1..4×2
// boyutlarını ve kesilmeyen üst satırı (Hata 3) destekleyen durumsuz Pil widget'ı.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyColors
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.BatteryStyle
import com.shurai.ruby.core.model.BatteryWidgetOptions
import com.shurai.ruby.feature.home.R

/**
 * Tonal Battery widget (2×1 up to 4×2).
 * - [BatteryStyle.CARD]: big percentage + 10 dp rounded progress bars. Never truncates the status
 *   text mid-number ("Telefon · 3…"): wraps time to a second line when room allows or shortens cleanly.
 * - [BatteryStyle.RING]: spring-animated circular progress ring(s) with centered percentage/icon.
 *
 * Tonlu Pil widget'ı (2×1 – 4×2).
 * - [BatteryStyle.CARD]: büyük yüzde + 10 dp yuvarlak ilerleme çubuğu. Üst satırı ("Telefon · 3…")
 *   asla kesmez: yer varsa süreyi alt satıra alır, yoksa temiz biçimde kısaltır; yüzde hep görünür.
 * - [BatteryStyle.RING]: ortasında yüzde/simge olan yaylı dairesel ilerleme halkası.
 */
@Composable
fun BatteryWidget(
    state: BatteryWidgetState,
    onAction: (BatteryAction) -> Unit,
    modifier: Modifier = Modifier,
    options: BatteryWidgetOptions = BatteryWidgetOptions(),
) {
    val colors = RubyTheme.colors
    val phoneLabel = stringResource(R.string.widget_battery_phone)
    val statusSuffix: String? = when {
        state.isCharging && state.phoneLevel >= 100 -> stringResource(R.string.widget_battery_full)
        state.isCharging && state.chargeRemainingMinutes != null ->
            stringResource(R.string.widget_battery_short_min, state.chargeRemainingMinutes)
        state.isCharging -> stringResource(R.string.widget_battery_charging)
        else -> null
    }

    WidgetCard(
        modifier = modifier,
        containerColor = colors.ton,
        borderColor = colors.tonUstu.copy(alpha = 0.12f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onAction(BatteryAction.OpenBatterySettings) },
    ) {
        when (options.style) {
            BatteryStyle.CARD -> BatteryCardContent(
                state = state,
                phoneLabel = phoneLabel,
                statusSuffix = statusSuffix,
                showPercent = options.showPercent,
            )

            BatteryStyle.RING -> BatteryRingContent(
                state = state,
                phoneLabel = phoneLabel,
                statusSuffix = statusSuffix,
                showPercent = options.showPercent,
            )
        }
    }
}

@Composable
private fun BatteryCardContent(
    state: BatteryWidgetState,
    phoneLabel: String,
    statusSuffix: String?,
    showPercent: Boolean,
) {
    val colors = RubyTheme.colors
    val bt = state.bluetoothDevice
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isShortRow = maxHeight < 100.dp
        val isWide = maxWidth >= 220.dp
        val availWidthPx = with(density) { maxWidth.toPx() }
        val headerStyle = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.tonUstu.copy(alpha = 0.80f),
        )
        val combinedHeader = if (statusSuffix != null) "$phoneLabel · $statusSuffix" else phoneLabel
        val combinedFitsOneLine = if (statusSuffix == null) {
            true
        } else {
            val singleWidth = if (isShortRow && bt != null && isWide) availWidthPx * 0.52f else availWidthPx
            textMeasurer.measure(text = combinedHeader, style = headerStyle, maxLines = 1).size.width <= singleWidth
        }

        val percentFontSp = when {
            isShortRow -> 28.sp
            maxWidth < 142.dp -> 34.sp
            else -> 40.sp
        }
        val percentLineHeightSp = (percentFontSp.value + 4f).sp

        if (isShortRow) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (combinedFitsOneLine) combinedHeader else phoneLabel,
                        style = headerStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showPercent) {
                        Text(
                            text = "${state.phoneLevel}%",
                            fontSize = percentFontSp,
                            lineHeight = percentLineHeightSp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tonUstu,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    BatteryProgressBar(
                        level = state.phoneLevel,
                        fillColor = batteryFillColor(state.phoneLevel, colors),
                        trackColor = colors.tonUstu.copy(alpha = 0.18f),
                        height = 8.dp,
                    )
                }
                if (bt != null && isWide) {
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = bt.name,
                            style = headerStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (showPercent) {
                            Text(
                                text = "${bt.level}%",
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tonUstu,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        BatteryProgressBar(
                            level = bt.level,
                            fillColor = batteryFillColor(bt.level, colors),
                            trackColor = colors.tonUstu.copy(alpha = 0.18f),
                            height = 8.dp,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = if (bt != null) Arrangement.SpaceBetween else Arrangement.Center,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (combinedFitsOneLine) {
                        Text(
                            text = combinedHeader,
                            style = headerStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        // Never truncate mid-number ("Telefon · 3…"): move status to a second line when
                        // there is no Bluetooth row competing for height, otherwise keep clean "Telefon".
                        // Sayı ortasında kesme ("Telefon · 3…") olmasın: BT satırı yoksa süreyi alt satıra al,
                        // yer darsa temiz "Telefon" göster.
                        Text(
                            text = phoneLabel,
                            style = headerStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (bt == null && statusSuffix != null) {
                            Text(
                                text = statusSuffix,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.tonUstu.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showPercent) {
                        Text(
                            text = "${state.phoneLevel}%",
                            fontSize = percentFontSp,
                            lineHeight = percentLineHeightSp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tonUstu,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }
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
                            style = headerStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (showPercent) {
                            Text(
                                text = "${bt.level}%",
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tonUstu,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                        }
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
}

@Composable
private fun BatteryRingContent(
    state: BatteryWidgetState,
    phoneLabel: String,
    statusSuffix: String?,
    showPercent: Boolean,
) {
    val colors = RubyTheme.colors
    val bt = state.bluetoothDevice

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val isShortRow = maxHeight < 100.dp
        val isWide = maxWidth >= 220.dp

        if (isWide && bt != null) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                BatteryRingGauge(
                    level = state.phoneLevel,
                    label = phoneLabel,
                    isCharging = state.isCharging,
                    showPercent = showPercent,
                    compact = isShortRow,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                BatteryRingGauge(
                    level = bt.level,
                    label = bt.name,
                    isCharging = false,
                    showPercent = showPercent,
                    compact = isShortRow,
                    modifier = Modifier.weight(1f),
                )
            }
        } else if (isShortRow) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BatteryCircleCanvas(
                    level = state.phoneLevel,
                    isCharging = state.isCharging,
                    showPercent = showPercent,
                    strokeWidth = 6.dp,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = phoneLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tonUstu,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val secondary = when {
                        statusSuffix != null -> statusSuffix
                        bt != null -> "${bt.name} · ${bt.level}%"
                        else -> null
                    }
                    if (secondary != null) {
                        Text(
                            text = secondary,
                            fontSize = 11.sp,
                            color = colors.tonUstu.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BatteryCircleCanvas(
                        level = state.phoneLevel,
                        isCharging = state.isCharging,
                        showPercent = showPercent,
                        strokeWidth = 10.dp,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                val footerText = when {
                    bt != null && showPercent -> "${bt.name} · ${bt.level}%"
                    bt != null -> bt.name
                    statusSuffix != null -> "$phoneLabel · $statusSuffix"
                    else -> phoneLabel
                }
                Text(
                    text = footerText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BatteryRingGauge(
    level: Int,
    label: String,
    isCharging: Boolean,
    showPercent: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BatteryCircleCanvas(
            level = level,
            isCharging = isCharging,
            showPercent = showPercent,
            strokeWidth = if (compact) 6.dp else 9.dp,
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f),
        )
        if (!compact) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.tonUstu.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryCircleCanvas(
    level: Int,
    isCharging: Boolean,
    showPercent: Boolean,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val targetFraction = (level / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = motion.springSpec(),
        label = "batteryRingProgress",
    )
    val fillColor = batteryFillColor(level, colors)
    val trackColor = colors.tonUstu.copy(alpha = 0.18f)

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val small = maxWidth < 72.dp
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(
                width = (size.width - strokePx).coerceAtLeast(0f),
                height = (size.height - strokePx).coerceAtLeast(0f),
            )
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedFraction > 0.005f) {
                drawArc(
                    color = fillColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showPercent) {
                Text(
                    text = "$level%",
                    fontSize = if (small) 14.sp else 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.tonUstu,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (isCharging || !showPercent) {
                Icon(
                    imageVector = if (isCharging) RubyIcons.Bolt else RubyIcons.PhoneAndroid,
                    contentDescription = null,
                    tint = if (isCharging) fillColor else colors.tonUstu.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (showPercent) 16.dp else 26.dp),
                )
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
    height: Dp = 10.dp,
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
            .height(height)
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
