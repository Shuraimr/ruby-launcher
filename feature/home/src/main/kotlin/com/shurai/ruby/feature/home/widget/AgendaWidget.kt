// Stateless Calendar / Agenda widget (4×2): 7-day strip with event dots + next 2 upcoming events.
// Durumsuz Takvim / Ajanda widget'ı (4×2): etkinlik noktalı 7 günlük şerit + sıradaki 2 etkinlik.
package com.shurai.ruby.feature.home.widget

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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

/**
 * 4×2 Agenda widget (344×184 dp).
 * Top: 7-day horizontal strip (today highlighted in `ton`, up to 3 event dots per day).
 * Bottom: next 2 events with calendar color stripe, time/location, "in X min" badge (≤ 2 h) or "Join" button.
 *
 * 4×2 Ajanda widget'ı (344×184 dp).
 * Üst: 7 günlük yatay şerit (bugün `ton` ile vurgulu, gün başına en çok 3 etkinlik noktası).
 * Alt: takvim rengi şeritli sıradaki 2 etkinlik; saat/konum, "X dk sonra" rozeti (≤ 2 sa) veya "Katıl" düğmesi.
 */
@Composable
fun AgendaWidget(
    state: AgendaWidgetState,
    onAction: (AgendaAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasPermission) {
        WidgetPermissionCard(
            icon = RubyIcons.CalendarToday,
            title = stringResource(R.string.widget_agenda_permission_title),
            description = stringResource(R.string.widget_agenda_permission_body),
            onAllow = { onAction(AgendaAction.RequestPermission) },
            modifier = modifier,
        )
        return
    }

    val colors = RubyTheme.colors
    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 7-day strip / 7 günlük şerit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                state.days.forEach { day ->
                    key(day.dayStartMillis) {
                        DayCell(
                            day = day,
                            onClick = { onAction(AgendaAction.OpenDay(day.dayStartMillis)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Upcoming events (up to 2) / Sıradaki etkinlikler (en çok 2)
            if (state.upcomingEvents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.widget_agenda_empty),
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                // Show only as many events as fully fit, so a short card never shows a half-cut row.
                // Kart kısa kaldığında yarısı kesik satır görünmesin diye yalnız tam sığan kadar etkinlik gösterilir.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp),
                ) {
                  val fitting = ((maxHeight + EVENT_GAP) / (EVENT_ROW_HEIGHT + EVENT_GAP)).toInt().coerceIn(1, 4)
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(EVENT_GAP),
                  ) {
                    state.upcomingEvents.take(fitting).forEach { event ->
                        key(event.eventId, event.timeRangeText) {
                            AgendaEventRow(
                                event = event,
                                onEventClick = { onAction(AgendaAction.OpenEvent(event.eventId)) },
                                onJoinClick = { url -> onAction(AgendaAction.JoinMeeting(url)) },
                            )
                        }
                    }
                  }
                }
            }
        }
    }
}

// Row height of one event (44 dp touch target) and the gap between rows.
// Bir etkinlik satırının yüksekliği (44 dp dokunma hedefi) ve satırlar arası boşluk.
private val EVENT_ROW_HEIGHT = 48.dp
private val EVENT_GAP = 6.dp

@Composable
private fun DayCell(
    day: AgendaDayItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val bgColor = if (day.isToday) colors.ton else colors.yuzey3.copy(alpha = 0.65f)
    val labelColor = if (day.isToday) colors.tonUstu.copy(alpha = 0.8f) else colors.yazi2
    val numberColor = if (day.isToday) colors.tonUstu else colors.yazi
    val dotColor = if (day.isToday) colors.vurgu else colors.yazi2

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .clip(RubyTheme.corners.shape(14.dp))
            .background(bgColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = day.dayOfWeekShort,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = day.dayOfMonth.toString(),
            fontSize = 14.sp,
            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
            color = numberColor,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.height(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dotCount = day.eventCount.coerceIn(0, 3)
            repeat(dotCount) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
private fun AgendaEventRow(
    event: AgendaEventItem,
    onEventClick: () -> Unit,
    onJoinClick: (String) -> Unit,
) {
    val colors = RubyTheme.colors
    val allDayLabel = stringResource(R.string.widget_agenda_all_day)
    val timeText = if (event.allDay) allDayLabel else event.timeRangeText
    val subtitle = if (!event.location.isNullOrBlank()) {
        "$timeText · ${event.location}"
    } else {
        timeText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RubyTheme.corners.shape(14.dp))
            .background(colors.yuzey3)
            .clickable(role = Role.Button, onClick = onEventClick)
            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(RubyTheme.corners.pill)
                .background(event.calendarColor),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (event.meetingUrl != null) {
            Spacer(Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 32.dp)
                    .clip(RubyTheme.corners.pill)
                    .background(colors.vurgu)
                    .clickable(role = Role.Button) { onJoinClick(event.meetingUrl) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = RubyIcons.Videocam,
                    contentDescription = null,
                    tint = colors.vurguUstu,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.widget_agenda_join),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.vurguUstu,
                    maxLines = 1,
                )
            }
        } else if (event.startsInMinutes != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RubyTheme.corners.pill)
                    .background(colors.ton)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.widget_agenda_in_minutes, event.startsInMinutes),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu,
                    maxLines = 1,
                )
            }
        }
    }
}
