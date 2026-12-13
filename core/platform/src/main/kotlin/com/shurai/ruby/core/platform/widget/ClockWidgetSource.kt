// Analog clock source: ticks once per minute via ACTION_TIME_TICK (no second hand, zero idle loops)
// and reads the next scheduled alarm from AlarmManager.
//
// Analog saat kaynağı: ACTION_TIME_TICK ile dakikada bir güncellenir (saniye ibresi yok, boşta döngü yok)
// ve AlarmManager'dan sıradaki alarmı okur.
package com.shurai.ruby.core.platform.widget

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

data class ClockSnapshot(
    val hour: Int = 10,
    val minute: Int = 10,
    val dayLabel: String = "",
    val nextAlarmText: String? = null,
    val dayOfMonth: Int = 12,
    val weekdayShort: String = "",
    val monthName: String = "",
    val fullDateLabel: String = "",
    val is24HourSystem: Boolean = true,
)

class ClockWidgetSource(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val state: StateFlow<ClockSnapshot> = callbackFlow {
        trySend(readSnapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readSnapshot())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), readSnapshot())

    suspend fun openAlarms() = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(
                Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }

    private fun readSnapshot(): ClockSnapshot {
        val now = LocalDateTime.now()
        val locale = Locale.getDefault()
        val rawDate = now.format(DateTimeFormatter.ofPattern(DATE_PATTERN, locale))
        val dayLabel = rawDate.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        val weekdayShort = now.format(DateTimeFormatter.ofPattern(WEEKDAY_SHORT_PATTERN, locale))
            .trimEnd('.')
            .uppercase(locale)
        val monthName = now.format(DateTimeFormatter.ofPattern(MONTH_PATTERN, locale))
            .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
        val fullDateRaw = now.format(DateTimeFormatter.ofPattern(FULL_DATE_PATTERN, locale))
        val fullDateLabel = fullDateRaw.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        val triggerTime = runCatching { alarmManager?.nextAlarmClock?.triggerTime }.getOrNull()
        val alarmText = triggerTime?.let { millis ->
            DateFormat.getTimeFormat(context).format(Date(millis))
        }
        val is24HourSystem = runCatching { DateFormat.is24HourFormat(context) }.getOrDefault(true)
        return ClockSnapshot(
            hour = now.hour,
            minute = now.minute,
            dayLabel = dayLabel,
            nextAlarmText = alarmText,
            dayOfMonth = now.dayOfMonth,
            weekdayShort = weekdayShort,
            monthName = monthName,
            fullDateLabel = fullDateLabel,
            is24HourSystem = is24HourSystem,
        )
    }

    private companion object {
        const val DATE_PATTERN = "EEE d"
        const val WEEKDAY_SHORT_PATTERN = "EEE"
        const val MONTH_PATTERN = "MMMM"
        const val FULL_DATE_PATTERN = "d MMMM EEEE"
    }
}
