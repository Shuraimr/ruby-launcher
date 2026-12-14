// Stateless Open-Meteo Weather widget (H3, 2×2 default, 2×1–4×2 resizable):
// handles H5 "Internet off" empty state, coarse location permission prompt, stale offline cache,
// 2×1 compact strip, 2×2 tonal card, and 4×2 5-hour forecast strip with flat RUBY vector icons.
//
// Durumsuz Open-Meteo Hava durumu widget'ı (H3, varsayılan 2×2, 2×1–4×2 boyutlanabilir):
// H5 "İnternet kapalı" boş durumu, yaklaşık konum izni, çevrimdışı önbellek, 2×1 dar şerit,
// 2×2 tonlu kart ve 4×2 5 saatlik şerit destekler; düz RUBY vektör simgeleri kullanır.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.TemperatureConverter
import com.shurai.ruby.core.model.WeatherData
import com.shurai.ruby.core.model.WeatherWidgetOptions
import com.shurai.ruby.core.model.WmoWeatherKind
import com.shurai.ruby.feature.home.R

@Composable
fun WeatherWidget(
    state: WeatherWidgetState,
    onAction: (WeatherAction) -> Unit,
    modifier: Modifier = Modifier,
    options: WeatherWidgetOptions = WeatherWidgetOptions(),
) {
    val colors = RubyTheme.colors

    if (!state.networkEnabled) {
        WeatherInternetOffCard(
            onEnable = { onAction(WeatherAction.EnableNetwork) },
            modifier = modifier,
        )
        return
    }

    if (!state.hasLocationPermission) {
        WeatherPermissionCard(
            onAllow = { onAction(WeatherAction.RequestLocationPermission) },
            modifier = modifier,
        )
        return
    }

    val data = state.data
    WidgetCard(
        modifier = modifier,
        containerColor = colors.ton,
        borderColor = colors.tonUstu.copy(alpha = 0.14f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onAction(WeatherAction.Refresh) },
    ) {
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(
                        if (state.isStale) R.string.widget_weather_stale else R.string.widget_weather_loading,
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            return@WidgetCard
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (state.isStale) 0.72f else 1f),
        ) {
            val isShort = maxHeight < 110.dp
            val isWide = maxWidth >= 230.dp
            when {
                isShort -> WeatherCompactRow(data = data, options = options, isStale = state.isStale)
                isWide -> WeatherWideHourlyLayout(data = data, options = options, isStale = state.isStale)
                else -> WeatherSquareLayout(data = data, options = options, isStale = state.isStale)
            }
        }
    }
}

@Composable
private fun WeatherSquareLayout(
    data: WeatherData,
    options: WeatherWidgetOptions,
    isStale: Boolean,
) {
    val colors = RubyTheme.colors
    val temp = TemperatureConverter.toDisplayInt(data.temperatureC, options.unit)
    val high = TemperatureConverter.toDisplayInt(data.highC, options.unit)
    val low = TemperatureConverter.toDisplayInt(data.lowC, options.unit)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            WeatherConditionIcon(
                kind = data.kind,
                modifier = Modifier.size(38.dp),
                tintPrimary = colors.tonUstu,
                tintAccent = colors.uyari,
            )
            if (data.cityName.isNotBlank()) {
                Text(
                    text = data.cityName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                )
            }
        }

        Column {
            Text(
                text = "${temp}°",
                fontSize = 40.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.tonUstu,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(wmoConditionLabelRes(data.kind)),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.tonUstu.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isStale) {
                    stringResource(R.string.widget_weather_stale)
                } else {
                    stringResource(R.string.widget_weather_high_low, high, low)
                },
                fontSize = 11.sp,
                color = colors.tonUstu.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeatherCompactRow(
    data: WeatherData,
    options: WeatherWidgetOptions,
    isStale: Boolean,
) {
    val colors = RubyTheme.colors
    val temp = TemperatureConverter.toDisplayInt(data.temperatureC, options.unit)

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WeatherConditionIcon(
            kind = data.kind,
            modifier = Modifier.size(32.dp),
            tintPrimary = colors.tonUstu,
            tintAccent = colors.uyari,
        )
        Text(
            text = "${temp}°",
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.tonUstu,
            maxLines = 1,
            softWrap = false,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(wmoConditionLabelRes(data.kind)),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.tonUstu,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = when {
                isStale -> stringResource(R.string.widget_weather_stale)
                data.cityName.isNotBlank() -> data.cityName
                else -> null
            }
            if (sub != null) {
                Text(
                    text = sub,
                    fontSize = 11.sp,
                    color = colors.tonUstu.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WeatherWideHourlyLayout(
    data: WeatherData,
    options: WeatherWidgetOptions,
    isStale: Boolean,
) {
    val colors = RubyTheme.colors
    val temp = TemperatureConverter.toDisplayInt(data.temperatureC, options.unit)
    val high = TemperatureConverter.toDisplayInt(data.highC, options.unit)
    val low = TemperatureConverter.toDisplayInt(data.lowC, options.unit)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top half: current weather summary / Üst yarı: anlık hava özeti
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WeatherConditionIcon(
                    kind = data.kind,
                    modifier = Modifier.size(40.dp),
                    tintPrimary = colors.tonUstu,
                    tintAccent = colors.uyari,
                )
                Text(
                    text = "${temp}°",
                    fontSize = 40.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.tonUstu,
                    maxLines = 1,
                )
                Column {
                    Text(
                        text = stringResource(wmoConditionLabelRes(data.kind)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tonUstu,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.widget_weather_high_low, high, low),
                        fontSize = 12.sp,
                        color = colors.tonUstu.copy(alpha = 0.76f),
                        maxLines = 1,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                if (data.cityName.isNotBlank()) {
                    Text(
                        text = data.cityName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tonUstu.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isStale) {
                    Text(
                        text = stringResource(R.string.widget_weather_stale),
                        fontSize = 11.sp,
                        color = colors.tonUstu.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
        }

        // Subtle divider / İnce ayırıcı
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.tonUstu.copy(alpha = 0.14f)),
        )

        // Bottom half: 5-hour forecast strip / Alt yarı: 5 saatlik tahmin şeridi
        val strip = data.hourly.take(5)
        if (strip.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                strip.forEach { slot ->
                    val slotTemp = TemperatureConverter.toDisplayInt(slot.temperatureC, options.unit)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = slot.hourLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.tonUstu.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        WeatherConditionIcon(
                            kind = slot.kind,
                            modifier = Modifier.size(22.dp),
                            tintPrimary = colors.tonUstu,
                            tintAccent = colors.uyari,
                        )
                        Text(
                            text = "${slotTemp}°",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tonUstu,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherInternetOffCard(
    onEnable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        onClick = onEnable,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.CloudOff,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.widget_weather_internet_off),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.widget_weather_internet_off_action),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.vurgu,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WeatherPermissionCard(
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = RubyIcons.LocationOn,
                    contentDescription = null,
                    tint = colors.vurgu,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.widget_weather_permission_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.widget_weather_permission_body),
                fontSize = 11.sp,
                color = colors.yazi2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                    .clip(RubyTheme.corners.pill)
                    .background(colors.vurgu)
                    .clickable(role = Role.Button, onClick = onAllow)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.widget_action_allow),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.vurguUstu,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Clean flat vector icons for WMO weather kinds (no glow, no gradients).
 * WMO hava durumları için sade düz vektör simgeler (parlama ve gradyan yok).
 */
@Composable
fun WeatherConditionIcon(
    kind: WmoWeatherKind,
    modifier: Modifier = Modifier,
    tintPrimary: Color = RubyTheme.colors.yazi,
    tintAccent: Color = RubyTheme.colors.uyari,
) {
    val cloudColor = tintPrimary.copy(alpha = 0.92f)
    val rainColor = RubyTheme.colors.vurgu

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun drawSun(cx: Float, cy: Float, r: Float) {
            drawCircle(color = tintAccent, radius = r, center = Offset(cx, cy))
        }

        fun drawCloud(left: Float, top: Float, cw: Float, ch: Float, color: Color) {
            val baseY = top + ch
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top + ch * 0.42f),
                size = Size(cw, ch * 0.58f),
                cornerRadius = CornerRadius(ch * 0.29f, ch * 0.29f),
            )
            drawCircle(
                color = color,
                radius = ch * 0.36f,
                center = Offset(left + cw * 0.36f, baseY - ch * 0.48f),
            )
            drawCircle(
                color = color,
                radius = ch * 0.28f,
                center = Offset(left + cw * 0.66f, baseY - ch * 0.38f),
            )
        }

        when (kind) {
            WmoWeatherKind.CLEAR -> {
                drawSun(w * 0.50f, h * 0.50f, minOf(w, h) * 0.34f)
            }

            WmoWeatherKind.PARTLY_CLOUDY -> {
                drawSun(w * 0.34f, h * 0.38f, minOf(w, h) * 0.26f)
                drawCloud(w * 0.20f, h * 0.34f, w * 0.72f, h * 0.52f, cloudColor)
            }

            WmoWeatherKind.OVERCAST -> {
                drawCloud(w * 0.10f, h * 0.24f, w * 0.80f, h * 0.56f, cloudColor)
            }

            WmoWeatherKind.FOG -> {
                drawCloud(w * 0.14f, h * 0.16f, w * 0.72f, h * 0.44f, cloudColor)
                val stroke = (h * 0.08f).coerceAtLeast(2f)
                drawLine(cloudColor.copy(alpha = 0.7f), Offset(w * 0.16f, h * 0.74f), Offset(w * 0.84f, h * 0.74f), stroke, StrokeCap.Round)
                drawLine(cloudColor.copy(alpha = 0.55f), Offset(w * 0.24f, h * 0.88f), Offset(w * 0.76f, h * 0.88f), stroke, StrokeCap.Round)
            }

            WmoWeatherKind.DRIZZLE, WmoWeatherKind.RAIN, WmoWeatherKind.SHOWERS -> {
                drawCloud(w * 0.12f, h * 0.12f, w * 0.76f, h * 0.48f, cloudColor)
                val stroke = (w * 0.075f).coerceAtLeast(2f)
                val drops = if (kind == WmoWeatherKind.DRIZZLE) listOf(0.34f, 0.62f) else listOf(0.28f, 0.50f, 0.72f)
                drops.forEach { rx ->
                    drawLine(
                        color = rainColor,
                        start = Offset(w * rx, h * 0.68f),
                        end = Offset(w * (rx - 0.06f), h * 0.88f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }

            WmoWeatherKind.SNOW -> {
                drawCloud(w * 0.12f, h * 0.12f, w * 0.76f, h * 0.48f, cloudColor)
                val dotR = (w * 0.055f).coerceAtLeast(2f)
                listOf(0.30f, 0.50f, 0.70f).forEachIndexed { i, rx ->
                    val ry = if (i % 2 == 0) 0.76f else 0.86f
                    drawCircle(color = tintPrimary, radius = dotR, center = Offset(w * rx, h * ry))
                }
            }

            WmoWeatherKind.THUNDERSTORM -> {
                drawCloud(w * 0.12f, h * 0.10f, w * 0.76f, h * 0.46f, cloudColor)
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.56f)
                    lineTo(w * 0.38f, h * 0.76f)
                    lineTo(w * 0.52f, h * 0.76f)
                    lineTo(w * 0.44f, h * 0.95f)
                    lineTo(w * 0.64f, h * 0.70f)
                    lineTo(w * 0.50f, h * 0.70f)
                    close()
                }
                drawPath(path = bolt, color = tintAccent)
            }
        }
    }
}

fun wmoConditionLabelRes(kind: WmoWeatherKind): Int = when (kind) {
    WmoWeatherKind.CLEAR -> R.string.wmo_clear
    WmoWeatherKind.PARTLY_CLOUDY -> R.string.wmo_partly_cloudy
    WmoWeatherKind.OVERCAST -> R.string.wmo_overcast
    WmoWeatherKind.FOG -> R.string.wmo_fog
    WmoWeatherKind.DRIZZLE -> R.string.wmo_drizzle
    WmoWeatherKind.RAIN -> R.string.wmo_rain
    WmoWeatherKind.SNOW -> R.string.wmo_snow
    WmoWeatherKind.SHOWERS -> R.string.wmo_showers
    WmoWeatherKind.THUNDERSTORM -> R.string.wmo_thunderstorm
}
