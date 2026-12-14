// Stateless Month Calendar widget (H3, 4×2 default, 4×2–4×3 resizable):
// displays localized month name + year, Monday-first 7-column grid, today highlighted in a `vurgu`
// pill, and small dots on days with calendar events (reusing CalendarWidgetSource & READ_CALENDAR).
//
// Durumsuz Ay Takvimi widget'ı (H3, varsayılan 4×2, 4×2–4×3 boyutlanabilir):
// ay adı ve yıl, Pazartesi başlangıçlı 7 sütunlu ızgara, bugün `vurgu` hapında ve etkinlikli günlerde nokta.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.CalendarMonthGrid
import com.shurai.ruby.feature.home.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarMonthWidget(
    state: CalendarMonthWidgetState,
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
    val corners = RubyTheme.corners
    val locale = Locale.getDefault()

    val monthName = remember(state.month, locale) {
        val raw = Month.of(state.month.coerceIn(1, 12)).getDisplayName(TextStyle.FULL_STANDALONE, locale)
        raw.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
    }
    val weekdayHeaders = remember(locale) {
        val mondayFirst = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.SUNDAY,
        )
        mondayFirst.map { dow ->
            val raw = dow.getDisplayName(TextStyle.SHORT, locale).trimEnd('.')
            val clean = if (locale.language.equals("tr", ignoreCase = true)) {
                when (dow) {
                    DayOfWeek.MONDAY -> "Pt"
                    DayOfWeek.TUESDAY -> "Sa"
                    DayOfWeek.WEDNESDAY -> "Ça"
                    DayOfWeek.THURSDAY -> "Pe"
                    DayOfWeek.FRIDAY -> "Cu"
                    DayOfWeek.SATURDAY -> "Ct"
                    DayOfWeek.SUNDAY -> "Pz"
                }
            } else {
                raw.take(2)
            }
            clean.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
        }
    }

    val todayDate = remember(state.year, state.month, state.todayDayOfMonth) {
        runCatching { LocalDate.of(state.year, state.month, state.todayDayOfMonth) }.getOrNull()
    }
    val weeks = remember(state.year, state.month, todayDate, state.eventDays) {
        CalendarMonthGrid.build(
            year = state.year,
            month = state.month,
            today = todayDate,
            eventDays = state.eventDays,
        )
    }

    val todayMillis = remember(todayDate) {
        (todayDate ?: LocalDate.now()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onAction(AgendaAction.OpenDay(todayMillis)) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Month + Year header / Ay adı ve yıl başlığı
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = monthName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = state.year.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi2,
                    maxLines = 1,
                )
            }

            // Weekday labels (Monday first) / Haftanın günleri (Pazartesi başlangıçlı)
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { label ->
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi2,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Day matrix / Gün matrisi
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        week.forEach { cell ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cell.dayOfMonth != null) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .then(
                                                    if (cell.isToday) {
                                                        Modifier
                                                            .size(width = 24.dp, height = 18.dp)
                                                            .clip(corners.pill)
                                                            .background(colors.vurgu)
                                                    } else {
                                                        Modifier.height(18.dp)
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = cell.dayOfMonth.toString(),
                                                fontSize = 11.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    cell.isToday -> colors.vurguUstu
                                                    cell.isWeekend -> colors.yazi2
                                                    else -> colors.yazi
                                                },
                                                maxLines = 1,
                                            )
                                        }
                                        if (cell.hasEvent) {
                                            Spacer(Modifier.height(1.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(3.5.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.vurgu),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
