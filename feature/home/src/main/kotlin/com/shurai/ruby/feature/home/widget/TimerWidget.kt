// Stateless Focus Timer widget (H3, 2×1 default, 2×1–2×2 resizable):
// displays tabular MM:SS countdown derived from persisted endEpochMs, play/pause button,
// long-press to reset, and short haptic feedback when finishing in the foreground.
//
// Durumsuz Odak Zamanlayıcısı widget'ı (H3, varsayılan 2×1, 2×1–2×2 boyutlanabilir):
// saklanan bitiş anından hesaplanan MM:SS geri sayımı, oynat/duraklat, uzun basınca sıfırla ve bitiş titreşimi.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.FocusTimerPhase
import com.shurai.ruby.core.model.TimerMath
import com.shurai.ruby.feature.home.R

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimerWidget(
    state: TimerWidgetState,
    onAction: (TimerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val haptics = rememberRubyHaptics()

    var lastHandledFinish by remember { mutableIntStateOf(state.finishSignal) }
    LaunchedEffect(state.finishSignal) {
        if (state.finishSignal > lastHandledFinish) {
            lastHandledFinish = state.finishSignal
            haptics.confirm()
        }
    }

    val timeLabel = TimerMath.formatMmSs(state.remainingMs)
    val isRunning = state.phase == FocusTimerPhase.RUNNING
    val subtitleRes = when (state.phase) {
        FocusTimerPhase.IDLE -> R.string.widget_timer_focus_start
        FocusTimerPhase.RUNNING -> R.string.widget_timer_focus_pause
        FocusTimerPhase.PAUSED -> R.string.widget_timer_focus_paused
        FocusTimerPhase.FINISHED -> R.string.widget_timer_finished
    }
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = motion.springSpec(),
        label = "timerProgress",
    )

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTall = maxHeight >= 130.dp
            if (isTall) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(subtitleRes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.phase == FocusTimerPhase.FINISHED) colors.vurgu else colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = timeLabel,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.yazi,
                        maxLines = 1,
                        softWrap = false,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RubyTheme.corners.pill)
                            .background(colors.yuzey3),
                    ) {
                        if (animatedProgress > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
                                    .clip(RubyTheme.corners.pill)
                                    .background(colors.vurgu),
                            )
                        }
                    }
                    TimerPlayPauseButton(
                        isRunning = isRunning,
                        onToggle = {
                            haptics.tick()
                            onAction(TimerAction.ToggleStartPause)
                        },
                        onReset = {
                            haptics.longPress()
                            onAction(TimerAction.Reset)
                        },
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = timeLabel,
                            fontSize = 23.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.yazi,
                            maxLines = 1,
                            softWrap = false,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(subtitleRes),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.phase == FocusTimerPhase.FINISHED) colors.vurgu else colors.yazi2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TimerPlayPauseButton(
                        isRunning = isRunning,
                        onToggle = {
                            haptics.tick()
                            onAction(TimerAction.ToggleStartPause)
                        },
                        onReset = {
                            haptics.longPress()
                            onAction(TimerAction.Reset)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerPlayPauseButton(
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.vurgu)
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onReset,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isRunning) RubyIcons.Pause else RubyIcons.PlayArrow,
            contentDescription = stringResource(
                if (isRunning) R.string.widget_timer_pause_cd else R.string.widget_timer_start_cd,
            ),
            tint = colors.vurguUstu,
            modifier = Modifier.size(20.dp),
        )
    }
}
