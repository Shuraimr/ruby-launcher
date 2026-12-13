// Stateless Material 3 Clock widget (2×2): cardless 12-lobe cookie dial in `ton`,
// thick rounded `tonUstu` hour hand, spring-animated `vurgu` minute hand, `vurgu` center dot,
// and short shadowed date label underneath (no second hand).
//
// Durumsuz Material 3 Saat widget'ı (2×2): kart zeminsiz `ton` renkli 12 dilimli çerez kadran,
// kalın yuvarlak uçlu `tonUstu` akrep, yayla dönen ince `vurgu` yelkovan, ortada `vurgu` nokta
// ve altında gölgeli kısa tarih (saniye ibresi yok).
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2×2 Material 3 scalloped-cookie analog Clock widget (168×184 dp, cardless).
 * Minute hand rotates forward with a spring on each minute tick (ACTION_TIME_TICK); no second hand.
 *
 * 2×2 Material 3 çerez biçimli analog Saat widget'ı (168×184 dp, kart zeminsiz).
 * Dakika değişince yelkovan ileri doğru yayla döner (ACTION_TIME_TICK); saniye ibresi yoktur.
 */
@Composable
fun ClockWidget(
    state: ClockWidgetState,
    onAction: (ClockAction) -> Unit,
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

    Column(
        modifier = modifier
            .widgetPressScale()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { onAction(ClockAction.OpenAlarms) },
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .semantics { contentDescription = dialDesc },
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // 12-lobe Material 3 Expressive cookie path: smooth sinusoidal polar contour.
            // 12 dilimli Material 3 Expressive çerez yolu: yumuşak sinüzoidal kutupsal kontur.
            val cookiePath = buildCookie12Path(center = center, outerRadius = radius)
            drawPath(path = cookiePath, color = colors.ton)

            // Hour hand (thick, rounded, tonUstu) / Akrep (kalın, yuvarlak uçlu, tonUstu)
            val hourRad = hourAngleDeg * PI / 180.0
            val hourLen = radius * 0.42f
            drawLine(
                color = colors.tonUstu,
                start = center,
                end = Offset(
                    x = center.x + cos(hourRad).toFloat() * hourLen,
                    y = center.y + sin(hourRad).toFloat() * hourLen,
                ),
                strokeWidth = (radius * 0.145f).coerceIn(6.dp.toPx(), 11.dp.toPx()),
                cap = StrokeCap.Round,
            )

            // Minute hand (slimmer, rounded, vurgu) / Yelkovan (ince, yuvarlak uçlu, vurgu)
            val minuteRad = minuteAngleDeg * PI / 180.0
            val minuteLen = radius * 0.62f
            drawLine(
                color = colors.vurgu,
                start = center,
                end = Offset(
                    x = center.x + cos(minuteRad).toFloat() * minuteLen,
                    y = center.y + sin(minuteRad).toFloat() * minuteLen,
                ),
                strokeWidth = (radius * 0.085f).coerceIn(4.dp.toPx(), 7.dp.toPx()),
                cap = StrokeCap.Round,
            )

            // Center dot in vurgu / Ortada vurgu nokta
            drawCircle(
                color = colors.vurgu,
                radius = (radius * 0.105f).coerceIn(5.dp.toPx(), 8.dp.toPx()),
                center = center,
            )
        }

        if (state.dayLabel.isNotEmpty()) {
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

/**
 * Builds a closed, smooth 12-lobe scalloped cookie [Path] matching Material 3 Expressive's
 * 12-sided cookie shape without requiring `androidx.graphics.shapes`.
 *
 * `androidx.graphics.shapes` gerektirmeden Material 3 Expressive 12 dilimli çerez şekline uyan
 * kapalı ve pürüzsüz bir [Path] üretir.
 */
private fun buildCookie12Path(center: Offset, outerRadius: Float): Path {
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
