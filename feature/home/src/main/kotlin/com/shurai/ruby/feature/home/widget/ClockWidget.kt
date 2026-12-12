// Stateless Clock widget (2×2): analog Canvas dial (no second hand) + day label + next alarm.
// Durumsuz Saat widget'ı (2×2): analog Canvas kadran (saniye ibresi yok) + gün etiketi + sıradaki alarm.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2×2 analog Clock widget (168×184 dp).
 * Redrawn only when hour/minute changes via ACTION_TIME_TICK (no second hand, no idle animation).
 *
 * 2×2 analog Saat widget'ı (168×184 dp).
 * Yalnız saat/dakika ACTION_TIME_TICK ile değişince yeniden çizilir (saniye ibresi ve boşta animasyon yok).
 */
@Composable
fun ClockWidget(
    state: ClockWidgetState,
    onAction: (ClockAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val dialDesc = stringResource(R.string.widget_clock_content_desc)

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onAction(ClockAction.OpenAlarms) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .semantics { contentDescription = dialDesc },
            ) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Dial background and subtle rim / Kadran zemini ve ince çember
                drawCircle(color = colors.yuzey2, radius = radius, center = center)
                drawCircle(
                    color = colors.kenarInce,
                    radius = radius - 0.5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // 12 hour markers: cardinal ticks at 12/3/6/9, subtle dots elsewhere.
                // 12 saat işareti: 12/3/6/9'da çizgi, diğerlerinde ince nokta.
                for (i in 0 until 12) {
                    val angleRad = (i * 30.0 - 90.0) * PI / 180.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    if (i % 3 == 0) {
                        val outer = radius * 0.86f
                        val inner = radius * 0.72f
                        drawLine(
                            color = colors.yazi2,
                            start = Offset(center.x + cosA * inner, center.y + sinA * inner),
                            end = Offset(center.x + cosA * outer, center.y + sinA * outer),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    } else {
                        val pos = radius * 0.80f
                        drawCircle(
                            color = colors.kenar,
                            radius = 1.3.dp.toPx(),
                            center = Offset(center.x + cosA * pos, center.y + sinA * pos),
                        )
                    }
                }

                // Hour hand / Akrep
                val hourAngle = (((state.hour % 12) + state.minute / 60.0) * 30.0 - 90.0) * PI / 180.0
                val hourLength = radius * 0.46f
                drawLine(
                    color = colors.yazi,
                    start = center,
                    end = Offset(
                        center.x + cos(hourAngle).toFloat() * hourLength,
                        center.y + sin(hourAngle).toFloat() * hourLength,
                    ),
                    strokeWidth = 3.8.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Minute hand / Yelkovan
                val minuteAngle = (state.minute * 6.0 - 90.0) * PI / 180.0
                val minuteLength = radius * 0.68f
                drawLine(
                    color = colors.vurgu,
                    start = center,
                    end = Offset(
                        center.x + cos(minuteAngle).toFloat() * minuteLength,
                        center.y + sin(minuteAngle).toFloat() * minuteLength,
                    ),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Center pivot / Merkez pimi
                drawCircle(color = colors.vurgu, radius = 3.6.dp.toPx(), center = center)
                drawCircle(color = colors.yuzey1, radius = 1.4.dp.toPx(), center = center)
            }

            Spacer(Modifier.height(6.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.dayLabel.isNotEmpty()) {
                    Text(
                        text = state.dayLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (state.nextAlarmText != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = RubyIcons.Alarm,
                            contentDescription = null,
                            tint = colors.yazi2,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = state.nextAlarmText,
                            fontSize = 11.sp,
                            color = colors.yazi2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
