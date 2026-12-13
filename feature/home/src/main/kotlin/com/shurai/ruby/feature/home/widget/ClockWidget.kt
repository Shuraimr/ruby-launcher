// Stateless Clock widget supporting 3 styles (Cookie analog, Digital, Spoken Word), date toggle,
// 24-hour option and Accent / Text / Wallpaper color modes (G4).
//
// 3 stili (Çerez analog, Dijital, Yazı), tarih anahtarını, 24 saat seçeneğini ve Vurgu / Yazı /
// Duvar kâğıdından renk kiplerini destekleyen durumsuz Saat widget'ı (G4).
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.ClockColorMode
import com.shurai.ruby.core.model.ClockStyle
import com.shurai.ruby.core.model.ClockWidgetOptions
import com.shurai.ruby.core.model.WordClockFormatter
import com.shurai.ruby.feature.home.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-style Clock widget (2×1 up to 4×2, cardless).
 * - [ClockStyle.COOKIE]: Material 3 12-lobe cookie analog dial with spring minute hand.
 * - [ClockStyle.DIGITAL]: Large bold system-font time ("7:00") with day number and weekday/month on the right.
 * - [ClockStyle.WORD]: Spoken time in 5-minute steps ("Saat yedi") with full date underneath.
 *
 * Çok stilli Saat widget'ı (2×1 – 4×2, kart zeminsiz).
 * - [ClockStyle.COOKIE]: Yayla dönen yelkovanlı Material 3 12 dilimli çerez kadran.
 * - [ClockStyle.DIGITAL]: Büyük kalın sistem yazı tipinde saat ("7:00"), sağında gün sayısı ve gün/ay adı.
 * - [ClockStyle.WORD]: 5 dakikalık adımlarla sözle saat ("Saat yedi") ve altında tam tarih.
 */
@Composable
fun ClockWidget(
    state: ClockWidgetState,
    onAction: (ClockAction) -> Unit,
    modifier: Modifier = Modifier,
    options: ClockWidgetOptions = ClockWidgetOptions(),
    wallpaperVibrantColor: Color? = null,
) {
    val colors = RubyTheme.colors
    val primaryColor = when (options.colorMode) {
        ClockColorMode.ACCENT -> colors.vurgu
        ClockColorMode.TEXT -> colors.yazi
        ClockColorMode.WALLPAPER -> wallpaperVibrantColor ?: colors.vurgu
    }

    val clickModifier = modifier
        .widgetPressScale()
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = { onAction(ClockAction.OpenAlarms) },
        )

    when (options.style) {
        ClockStyle.COOKIE -> CookieClockContent(
            state = state,
            showDate = options.showDate,
            accentColor = primaryColor,
            modifier = clickModifier,
        )

        ClockStyle.DIGITAL -> DigitalClockContent(
            state = state,
            options = options,
            primaryColor = primaryColor,
            modifier = clickModifier,
        )

        ClockStyle.WORD -> WordClockContent(
            state = state,
            showDate = options.showDate,
            primaryColor = primaryColor,
            modifier = clickModifier,
        )
    }
}

@Composable
private fun CookieClockContent(
    state: ClockWidgetState,
    showDate: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val dialDesc = stringResource(R.string.widget_clock_content_desc)
    val labelShadow = rememberWidgetWallpaperShadow()

    // Unwrap minute & hour angles monotonically so 59 -> 0 always springs +6° forward instead of
    // spinning backwards 354°.
    // 59 -> 0 geçişinde 354° geri dönmemesi için dakika ve saat açılarını ileri doğru aç.
    val rawMinuteAngle = state.minute * 6f - 90f
    val rawHourAngle = ((state.hour % 12) + state.minute / 60f) * 30f - 90f
    var unwrappedMinuteAngle by remember { mutableFloatStateOf(rawMinuteAngle) }
    var unwrappedHourAngle by remember { mutableFloatStateOf(rawHourAngle) }

    LaunchedEffect(state.minute) {
        val currentMod = ((unwrappedMinuteAngle % 360f) + 360f) % 360f
        val targetMod = ((rawMinuteAngle % 360f) + 360f) % 360f
        var delta = targetMod - currentMod
        if (delta < -180f) delta += 360f
        if (delta > 180f) delta -= 360f
        unwrappedMinuteAngle += delta
    }
    LaunchedEffect(state.hour, state.minute) {
        val currentMod = ((unwrappedHourAngle % 360f) + 360f) % 360f
        val targetMod = ((rawHourAngle % 360f) + 360f) % 360f
        var delta = targetMod - currentMod
        if (delta < -180f) delta += 360f
        if (delta > 180f) delta -= 360f
        unwrappedHourAngle += delta
    }

    val minuteAngleDeg by animateFloatAsState(
        targetValue = unwrappedMinuteAngle,
        animationSpec = motion.springSpec(),
        label = "clockMinuteHand",
    )
    val hourAngleDeg by animateFloatAsState(
        targetValue = unwrappedHourAngle,
        animationSpec = motion.springSpec(),
        label = "clockHourHand",
    )

    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val horizontalLayout = maxHeight < 120.dp && maxWidth > maxHeight * 1.4f
        if (horizontalLayout) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CookieDialCanvas(
                    hourAngleDeg = hourAngleDeg,
                    minuteAngleDeg = minuteAngleDeg,
                    dialColor = colors.ton,
                    hourHandColor = colors.tonUstu,
                    minuteHandColor = accentColor,
                    contentDesc = dialDesc,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                )
                if (showDate && state.dayLabel.isNotEmpty()) {
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = state.dayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi,
                            shadow = labelShadow,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CookieDialCanvas(
                    hourAngleDeg = hourAngleDeg,
                    minuteAngleDeg = minuteAngleDeg,
                    dialColor = colors.ton,
                    hourHandColor = colors.tonUstu,
                    minuteHandColor = accentColor,
                    contentDesc = dialDesc,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                )

                if (showDate && state.dayLabel.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.dayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.yazi,
                            shadow = labelShadow,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CookieDialCanvas(
    hourAngleDeg: Float,
    minuteAngleDeg: Float,
    dialColor: Color,
    hourHandColor: Color,
    minuteHandColor: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.semantics { contentDescription = contentDesc },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        val cookiePath = buildCookie12Path(center = center, outerRadius = radius)
        drawPath(path = cookiePath, color = dialColor)

        val hourRad = hourAngleDeg * PI / 180.0
        val hourLen = radius * 0.42f
        drawLine(
            color = hourHandColor,
            start = center,
            end = Offset(
                x = center.x + cos(hourRad).toFloat() * hourLen,
                y = center.y + sin(hourRad).toFloat() * hourLen,
            ),
            strokeWidth = (radius * 0.145f).coerceIn(4.dp.toPx(), 11.dp.toPx()),
            cap = StrokeCap.Round,
        )

        val minuteRad = minuteAngleDeg * PI / 180.0
        val minuteLen = radius * 0.62f
        drawLine(
            color = minuteHandColor,
            start = center,
            end = Offset(
                x = center.x + cos(minuteRad).toFloat() * minuteLen,
                y = center.y + sin(minuteRad).toFloat() * minuteLen,
            ),
            strokeWidth = (radius * 0.085f).coerceIn(3.dp.toPx(), 7.dp.toPx()),
            cap = StrokeCap.Round,
        )

        drawCircle(
            color = minuteHandColor,
            radius = (radius * 0.105f).coerceIn(3.5.dp.toPx(), 8.dp.toPx()),
            center = center,
        )
    }
}

@Composable
private fun DigitalClockContent(
    state: ClockWidgetState,
    options: ClockWidgetOptions,
    primaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val labelShadow = rememberWidgetWallpaperShadow()
    val use24Hour = options.use24Hour ?: state.is24HourSystem
    val displayHour = if (use24Hour) {
        state.hour
    } else {
        (state.hour % 12).let { if (it == 0) 12 else it }
    }
    val timeText = "$displayHour:${state.minute.toString().padStart(2, '0')}"

    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isWide = maxWidth >= 240.dp
        val isTall = maxHeight >= 130.dp
        val timeFontSp = when {
            isWide && isTall -> 74.sp
            isWide -> 54.sp
            isTall -> 42.sp
            else -> 36.sp
        }
        val dayFontSp = when {
            isWide && isTall -> 28.sp
            isWide -> 22.sp
            else -> 18.sp
        }
        val subFontSp = when {
            isWide && isTall -> 13.sp
            isWide -> 12.sp
            else -> 11.sp
        }
        val weekdayMonth = buildString {
            if (state.weekdayShort.isNotBlank()) append(state.weekdayShort)
            if (state.monthName.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(state.monthName)
            }
        }.ifBlank { state.dayLabel }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = timeText,
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Black,
                    fontSize = timeFontSp,
                    lineHeight = timeFontSp,
                    letterSpacing = (-2).sp,
                    color = primaryColor,
                    shadow = labelShadow,
                ),
                maxLines = 1,
                softWrap = false,
            )
            if (options.showDate) {
                Spacer(Modifier.width(if (isWide) 14.dp else 8.dp))
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = state.dayOfMonth.toString(),
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontWeight = FontWeight.Bold,
                            fontSize = dayFontSp,
                            lineHeight = dayFontSp,
                            color = colors.yazi,
                            shadow = labelShadow,
                        ),
                        maxLines = 1,
                    )
                    if (weekdayMonth.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = weekdayMonth,
                            style = TextStyle(
                                fontFamily = FontFamily.Default,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = subFontSp,
                                lineHeight = (subFontSp.value + 3f).sp,
                                color = colors.yazi2,
                                shadow = labelShadow,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordClockContent(
    state: ClockWidgetState,
    showDate: Boolean,
    primaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val labelShadow = rememberWidgetWallpaperShadow()
    val spokenText = WordClockFormatter.format(state.hour, state.minute)
    val dateLine = state.fullDateLabel.ifBlank { state.dayLabel }

    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val isWide = maxWidth >= 240.dp
        val isTall = maxHeight >= 130.dp
        val titleSp = when {
            isWide && isTall -> 32.sp
            isWide -> 26.sp
            isTall -> 22.sp
            else -> 17.sp
        }
        val dateSp = if (isWide && isTall) 14.sp else 12.sp

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = spokenText,
                    style = TextStyle(
                        fontFamily = FontFamily.Default,
                        fontWeight = FontWeight.Black,
                        fontSize = titleSp,
                        lineHeight = (titleSp.value * 1.15f).sp,
                        color = primaryColor,
                        shadow = labelShadow,
                    ),
                    maxLines = if (isTall) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showDate && dateLine.isNotBlank()) {
                    Spacer(Modifier.height(if (isTall) 6.dp else 3.dp))
                    Text(
                        text = dateLine,
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontWeight = FontWeight.Medium,
                            fontSize = dateSp,
                            color = colors.yazi2,
                            shadow = labelShadow,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Builds a closed, smooth 12-lobe scalloped cookie [Path] matching Material 3 Expressive's
 * 12-sided cookie shape without requiring `androidx.graphics.shapes`.
 *
 * `androidx.graphics.shapes` gerektirmeden Material 3 Expressive 12 dilimli çerez şekline uyan
 * kapalı ve pürüzsüz bir [Path] üretir.
 */
internal fun buildCookie12Path(center: Offset, outerRadius: Float): Path {
    val lobes = 12
    val samples = lobes * 12 // 144 samples -> smooth sub-pixel curve with zero faceting
    val baseRadius = outerRadius * 0.935f
    val amplitude = outerRadius * 0.065f
    return Path().apply {
        for (i in 0 until samples) {
            val theta = (2.0 * PI * i) / samples
            val r = baseRadius + amplitude * cos(lobes * theta).toFloat()
            val x = center.x + r * cos(theta).toFloat()
            val y = center.y + r * sin(theta).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
