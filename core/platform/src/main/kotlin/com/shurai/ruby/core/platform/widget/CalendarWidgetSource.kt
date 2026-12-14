// Calendar agenda source (7-day strip + next 2 events) backed by CalendarContract.Instances.
// Listens via ContentObserver + time broadcasts ONLY while subscribed (WhileSubscribed(5000)).
//
// CalendarContract.Instances destekli takvim ajanda kaynağı (7 günlük şerit + sıradaki 2 etkinlik).
// Yalnız abonesi varken (WhileSubscribed(5000)) ContentObserver + zaman yayınlarıyla dinler.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

data class CalendarDayInfo(
    val dayOfWeekShort: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val eventCount: Int,
    val dayStartMillis: Long,
)

data class CalendarEventInfo(
    val eventId: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String?,
    val calendarColorArgb: Int,
    val startsInMinutes: Int?,
    val meetingUrl: String?,
)

data class CalendarSnapshot(
    val hasPermission: Boolean = false,
    val days: List<CalendarDayInfo> = emptyList(),
    val upcomingEvents: List<CalendarEventInfo> = emptyList(),
    val currentYear: Int = 2026,
    val currentMonth: Int = 12,
    val todayDayOfMonth: Int = 14,
    val monthEventDays: Set<Int> = emptySet(),
)

class CalendarWidgetSource(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<CalendarSnapshot> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())

        fun reload() {
            scope.launch { trySend(readSnapshot()) }
        }

        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) = reload()
        }
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) = reload()
        }

        var observerRegistered = false
        fun ensureObserver() {
            if (!observerRegistered && hasPermission()) {
                val ok = runCatching {
                    context.contentResolver.registerContentObserver(
                        CalendarContract.Events.CONTENT_URI,
                        true,
                        observer,
                    )
                    context.contentResolver.registerContentObserver(
                        CalendarContract.Instances.CONTENT_URI,
                        true,
                        observer,
                    )
                    true
                }.getOrDefault(false)
                observerRegistered = ok
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, timeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        ensureObserver()
        reload()

        val refreshJob = launch {
            refreshTriggers.collect {
                ensureObserver()
                reload()
            }
        }

        awaitClose {
            refreshJob.cancel()
            if (observerRegistered) {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
            runCatching { context.unregisterReceiver(timeReceiver) }
        }
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), CalendarSnapshot())

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    suspend fun openDay(dayStartMillis: Long) = withContext(Dispatchers.IO) {
        val uri = Uri.parse("content://com.android.calendar/time/$dayStartMillis")
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                val fallback = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
        Unit
    }

    suspend fun openEvent(eventId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }

    suspend fun openMeetingUrl(url: String) = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }

    private fun readSnapshot(): CalendarSnapshot {
        val zone = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val today = LocalDate.now(zone)
        if (!hasPermission()) {
            return CalendarSnapshot(
                hasPermission = false,
                currentYear = today.year,
                currentMonth = today.monthValue,
                todayDayOfMonth = today.dayOfMonth,
            )
        }

        val nowMs = System.currentTimeMillis()
        val firstOfMonth = today.withDayOfMonth(1)
        val firstOfNextMonth = firstOfMonth.plusMonths(1)
        val agendaEndDate = today.plusDays(DAYS_COUNT.toLong())
        val queryStartDate = if (firstOfMonth.isBefore(today)) firstOfMonth else today
        val queryEndDate = if (firstOfNextMonth.isAfter(agendaEndDate)) firstOfNextMonth else agendaEndDate
        val startMs = queryStartDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = queryEndDate.atStartOfDay(zone).toInstant().toEpochMilli()

        val countsByDate = HashMap<LocalDate, Int>(DAYS_COUNT)
        val monthEventDays = HashSet<Int>(31)
        val upcoming = ArrayList<CalendarEventInfo>()

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().apply {
            ContentUris.appendId(this, startMs)
            ContentUris.appendId(this, endMs)
        }.build()

        runCatching {
            context.contentResolver.query(
                uri,
                PROJECTION,
                "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} IS NULL OR " +
                    "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ?",
                arrayOf(CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString()),
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idxEventId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxLocation = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val idxDesc = cursor.getColumnIndex(CalendarContract.Instances.DESCRIPTION)
                val idxDisplayColor = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val idxCalColor = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)

                while (cursor.moveToNext()) {
                    val eventId = if (idxEventId >= 0) cursor.getLong(idxEventId) else continue
                    val title = if (idxTitle >= 0) cursor.getString(idxTitle).orEmpty().trim() else ""
                    if (title.isEmpty()) continue
                    val begin = if (idxBegin >= 0) cursor.getLong(idxBegin) else continue
                    val end = if (idxEnd >= 0) cursor.getLong(idxEnd) else begin
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) != 0
                    val location = if (idxLocation >= 0) cursor.getString(idxLocation)?.trim()?.ifEmpty { null } else null
                    val desc = if (idxDesc >= 0) cursor.getString(idxDesc) else null
                    val color = when {
                        idxDisplayColor >= 0 && !cursor.isNull(idxDisplayColor) -> cursor.getInt(idxDisplayColor)
                        idxCalColor >= 0 && !cursor.isNull(idxCalColor) -> cursor.getInt(idxCalColor)
                        else -> DEFAULT_EVENT_COLOR
                    }

                    // All-day instances are stored at UTC midnight by Android's calendar provider.
                    // Tam günlük etkinlikler Android takvim sağlayıcısında UTC gece yarısı olarak saklanır.
                    val eventDate = if (allDay) {
                        Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
                    } else {
                        Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
                    }
                    if (!eventDate.isBefore(today) && eventDate.isBefore(agendaEndDate)) {
                        countsByDate[eventDate] = (countsByDate[eventDate] ?: 0) + 1
                    }
                    if (eventDate.year == today.year && eventDate.monthValue == today.monthValue) {
                        monthEventDays += eventDate.dayOfMonth
                    }

                    val isOngoingOrFuture = if (allDay) {
                        !eventDate.isBefore(today)
                    } else {
                        end > nowMs
                    }
                    if (isOngoingOrFuture && upcoming.size < MAX_UPCOMING_EVENTS) {
                        val deltaMs = begin - nowMs
                        val startsInMinutes = if (!allDay && deltaMs in 1..TWO_HOURS_MS) {
                            ceil(deltaMs / 60_000.0).toInt().coerceAtLeast(1)
                        } else {
                            null
                        }
                        val meetingUrl = extractMeetingUrl(desc, location)
                        upcoming += CalendarEventInfo(
                            eventId = eventId,
                            title = title,
                            startMillis = begin,
                            endMillis = end,
                            allDay = allDay,
                            location = location,
                            calendarColorArgb = color,
                            startsInMinutes = startsInMinutes,
                            meetingUrl = meetingUrl,
                        )
                    }
                }
            }
        }

        val days = (0 until DAYS_COUNT).map { offset ->
            val date = today.plusDays(offset.toLong())
            val rawShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            val shortName = rawShort.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }.take(3)
            CalendarDayInfo(
                dayOfWeekShort = shortName,
                dayOfMonth = date.dayOfMonth,
                isToday = offset == 0,
                eventCount = countsByDate[date] ?: 0,
                dayStartMillis = date.atStartOfDay(zone).toInstant().toEpochMilli(),
            )
        }

        return CalendarSnapshot(
            hasPermission = true,
            days = days,
            upcomingEvents = upcoming,
            currentYear = today.year,
            currentMonth = today.monthValue,
            todayDayOfMonth = today.dayOfMonth,
            monthEventDays = monthEventDays,
        )
    }

    private fun extractMeetingUrl(description: String?, location: String?): String? {
        val combined = listOfNotNull(location, description).joinToString(" ")
        if (combined.isBlank()) return null
        val match = URL_REGEX.findAll(combined).firstOrNull { result ->
            val lower = result.value.lowercase(Locale.ROOT)
            MEETING_HOSTS.any { host -> host in lower }
        }
        return match?.value?.trimEnd('.', ',', ';', ')', ']')
    }

    private companion object {
        const val DAYS_COUNT = 7
        const val MAX_UPCOMING_EVENTS = 4
        const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L
        const val DEFAULT_EVENT_COLOR = 0xFF5ED8C6.toInt()

        val URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
        val MEETING_HOSTS = listOf(
            "meet.google.com",
            "zoom.us",
            "teams.microsoft.com",
            "teams.live.com",
            "meet.jit.si",
            "webex.com",
        )

        val PROJECTION = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_COLOR,
        )
    }
}
