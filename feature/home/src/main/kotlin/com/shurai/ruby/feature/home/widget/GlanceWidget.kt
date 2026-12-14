// Wallpaper-native "At a glance" widget (H1, 4×1 default, 4×1–4×2 resizable).
// Drawn without a background card directly on the wallpaper with dual-layer dark readability shadows
// (matching WallpaperLabel), showing date, optional next alarm, and optional weather temperature.
//
// Duvar kâğıdı üstünde zeminsiz "Bir bakışta" widget'ı (H1, varsayılan 4×1, 4×1–4×2 boyutlanabilir).
// Kart zemini olmadan iki katmanlı koyu okunurluk gölgesiyle tarih, isteğe bağlı alarm ve hava gösterir.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.GlanceDateFormat
import com.shurai.ruby.core.model.GlanceWidgetOptions
import com.shurai.ruby.core.model.TemperatureConverter
import com.shurai.ruby.core.model.TemperatureUnit
import com.shurai.ruby.feature.home.R

/**
 * Stateless wallpaper-native Glance widget (4×1 or 4×2).
 * Durumsuz, zeminsiz Bir bakışta widget'ı (4×1 veya 4×2).
 */
@Composable
fun GlanceWidget(
    state: GlanceWidgetState,
    onAction: (GlanceAction) -> Unit,
    modifier: Modifier = Modifier,
    options: GlanceWidgetOptions = GlanceWidgetOptions(),
    onWallpaper: Boolean = true,
) {
    val colors = RubyTheme.colors
    val dateText = when (options.dateFormat) {
        GlanceDateFormat.LONG -> state.longDate
        GlanceDateFormat.SHORT -> state.shortDate.ifEmpty { state.longDate }
    }
    val showAlarmLine = options.showAlarm && !state.nextAlarmText.isNullOrBlank()
    val showWeatherLine = options.showWeather && state.weatherTempC != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        if (dateText.isNotEmpty()) {
            GlanceShadowedText(
                text = dateText,
                style = TextStyle(
                    fontSize = 26.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                ),
                onWallpaper = onWallpaper,
                modifier = Modifier
                    .clip(RubyTheme.corners.shape(10.dp))
                    .clickable(role = Role.Button) { onAction(GlanceAction.OpenCalendar) }
                    .padding(vertical = 2.dp),
            )
        }

        if (showAlarmLine || showWeatherLine) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showAlarmLine) {
                    Row(
                        modifier = Modifier
                            .clip(RubyTheme.corners.shape(8.dp))
                            .clickable(role = Role.Button) { onAction(GlanceAction.OpenAlarms) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = RubyIcons.Alarm,
                            contentDescription = null,
                            tint = colors.kritik,
                            modifier = Modifier.size(15.dp),
                        )
                        GlanceShadowedText(
                            text = stringResource(R.string.home_next_alarm, state.nextAlarmText!!),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi2,
                            ),
                            onWallpaper = onWallpaper,
                        )
                    }
                }

                if (showAlarmLine && showWeatherLine) {
                    GlanceShadowedText(
                        text = "·",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.yazi2,
                        ),
                        onWallpaper = onWallpaper,
                    )
                }

                if (showWeatherLine) {
                    val tempInt = TemperatureConverter.toDisplayInt(state.weatherTempC!!, TemperatureUnit.CELSIUS)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        state.weatherKind?.let { kind ->
                            WeatherConditionIcon(
                                kind = kind,
                                modifier = Modifier.size(16.dp),
                                tintPrimary = colors.yazi,
                                tintAccent = colors.uyari,
                            )
                        }
                        GlanceShadowedText(
                            text = "${tempInt}°",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi,
                            ),
                            onWallpaper = onWallpaper,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dual-layer wallpaper shadow text (left-aligned sibling of WallpaperLabel): wide soft dark scrim
 * beneath a tight dark edge for legibility over bright or busy wallpapers without any glow.
 *
 * İki katmanlı duvar kâğıdı gölgeli metin (WallpaperLabel'ın sola yaslı kardeşi): parlama olmadan
 * açık ve karmaşık duvar kâğıtlarında okunurluk için geniş yumuşak koyu perde + dar koyu kenar.
 */
@Composable
private fun GlanceShadowedText(
    text: String,
    style: TextStyle,
    onWallpaper: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!onWallpaper) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }
    val density = LocalDensity.current
    val (wide, tight) = remember(density) {
        with(density) {
            Shadow(Color.Black.copy(alpha = 0.70f), Offset(0f, 1.dp.toPx()), 7.dp.toPx()) to
                Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 0.75.dp.toPx()), 1.5.dp.toPx())
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Text(text = text, style = style.copy(shadow = wide), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = text, style = style.copy(shadow = tight), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
