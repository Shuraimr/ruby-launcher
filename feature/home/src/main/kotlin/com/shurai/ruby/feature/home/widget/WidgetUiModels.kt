// Immutable UI states, actions and snapshot mappers for all RUBY built-in widgets.
// Why separate from core:platform snapshots: keeps Compose ImageBitmap/Color types out of core:platform
// and lets screenshot tests instantiate pure fake states without Android services.
//
// Tüm yerleşik RUBY widget'ları için değişmez arayüz durumları, eylemler ve dönüştürücüler.
// Neden core:platform anlık görüntülerinden ayrı: Compose ImageBitmap/Color tipleri core:platform'a
// girmez ve ekran görüntüsü testleri Android servisi olmadan saf sahte durumlar kurabilir.
package com.shurai.ruby.feature.home.widget

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.ruby.core.model.FocusTimerPhase
import com.shurai.ruby.core.model.TimerWidgetOptions
import com.shurai.ruby.core.model.WeatherData
import com.shurai.ruby.core.model.WmoWeatherKind
import com.shurai.ruby.core.platform.widget.BatterySnapshot
import com.shurai.ruby.core.platform.widget.CalendarSnapshot
import com.shurai.ruby.core.platform.widget.ClockSnapshot
import com.shurai.ruby.core.platform.widget.ContactsSnapshot
import com.shurai.ruby.core.platform.widget.MusicSnapshot
import com.shurai.ruby.core.platform.widget.PhotoWidgetSnapshot
import com.shurai.ruby.core.platform.widget.QuickSnapshot
import com.shurai.ruby.core.platform.widget.StorageSnapshot
import com.shurai.ruby.core.platform.widget.TimerSnapshot
import com.shurai.ruby.core.platform.widget.WeatherSnapshot
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class MusicWidgetState(
    val hasPermission: Boolean = false,
    val hasActiveTrack: Boolean = false,
    /** True when showing the persisted last-played track while no session is active (G3). / Etkin oturum yokken son çalınan parça gösteriliyorsa true (G3). */
    val isRecent: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artwork: ImageBitmap? = null,
    val artSurfaceColor: Color? = null,
    val artAccentColor: Color? = null,
    val artOnSurfaceColor: Color? = null,
    val artOnAccentColor: Color? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val sourceAppLabel: String? = null,
    val sourceAppIcon: ImageBitmap? = null,
    val outputDeviceName: String? = null,
    val isExternalOutput: Boolean = false,
    val canShuffle: Boolean = false,
    val isShuffleOn: Boolean = false,
    val hasLikeAction: Boolean = false,
    val isLiked: Boolean = false,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

sealed interface MusicAction {
    data object PlayPause : MusicAction
    data object Next : MusicAction
    data object Previous : MusicAction
    data object ToggleShuffle : MusicAction
    data object ToggleLike : MusicAction
    data object OpenSourceApp : MusicAction
    data object OpenOutputSwitcher : MusicAction
    data object RequestPermission : MusicAction
}

@Immutable
data class AgendaDayItem(
    val dayOfWeekShort: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val eventCount: Int,
    val dayStartMillis: Long,
)

@Immutable
data class AgendaEventItem(
    val eventId: Long,
    val title: String,
    val timeRangeText: String,
    val allDay: Boolean,
    val location: String?,
    val calendarColor: Color,
    val startsInMinutes: Int?,
    val meetingUrl: String?,
)

@Immutable
data class AgendaWidgetState(
    val hasPermission: Boolean = false,
    val days: List<AgendaDayItem> = emptyList(),
    val upcomingEvents: List<AgendaEventItem> = emptyList(),
)

sealed interface AgendaAction {
    data object RequestPermission : AgendaAction
    data class OpenDay(val dayStartMillis: Long) : AgendaAction
    data class OpenEvent(val eventId: Long) : AgendaAction
    data class JoinMeeting(val url: String) : AgendaAction
}

@Immutable
data class ClockWidgetState(
    val hour: Int = 10,
    val minute: Int = 10,
    val dayLabel: String = "",
    val nextAlarmText: String? = null,
    val dayOfMonth: Int = 12,
    val weekdayShort: String = "CMT",
    val monthName: String = "Aralık",
    val fullDateLabel: String = "12 Aralık Cumartesi",
    val is24HourSystem: Boolean = true,
)

sealed interface ClockAction {
    data object OpenAlarms : ClockAction
}

@Immutable
data class BluetoothBatteryUi(
    val name: String,
    val level: Int,
)

@Immutable
data class BatteryWidgetState(
    val phoneLevel: Int = 100,
    val isCharging: Boolean = false,
    val chargeRemainingMinutes: Int? = null,
    val bluetoothDevice: BluetoothBatteryUi? = null,
)

sealed interface BatteryAction {
    data object OpenBatterySettings : BatteryAction
}

@Immutable
data class QuickWidgetState(
    val torchAvailable: Boolean = true,
    val torchOn: Boolean = false,
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val wifiSsid: String? = null,
    val bluetoothEnabled: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val dndPolicyGranted: Boolean = false,
    val dndOn: Boolean = false,
)

sealed interface QuickAction {
    data object ToggleTorch : QuickAction
    data object OpenWifiPanel : QuickAction
    data object OpenBluetoothSettings : QuickAction
    data object ToggleDnd : QuickAction
}

@Immutable
data class StarredContactUi(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String?,
    val photo: ImageBitmap? = null,
    val hasUnread: Boolean = false,
)

@Immutable
data class ContactsWidgetState(
    val hasPermission: Boolean = false,
    val contacts: List<StarredContactUi> = emptyList(),
)

sealed interface ContactsAction {
    data object RequestPermission : ContactsAction
    data class Dial(val phoneNumber: String) : ContactsAction
    data class Sms(val phoneNumber: String) : ContactsAction
    data class OpenContact(val id: Long, val lookupKey: String) : ContactsAction
    data object OpenContactsApp : ContactsAction
}

@Immutable
data class GlanceWidgetState(
    val longDate: String = "",
    val shortDate: String = "",
    val nextAlarmText: String? = null,
    val weatherTempC: Double? = null,
    val weatherKind: WmoWeatherKind? = null,
)

sealed interface GlanceAction {
    data object OpenCalendar : GlanceAction
    data object OpenAlarms : GlanceAction
}

@Immutable
data class WeatherWidgetState(
    val networkEnabled: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val data: WeatherData? = null,
    val isStale: Boolean = false,
    val isLoading: Boolean = false,
)

sealed interface WeatherAction {
    data object EnableNetwork : WeatherAction
    data object RequestLocationPermission : WeatherAction
    data object Refresh : WeatherAction
}

@Immutable
data class PhotoWidgetState(
    val photoPath: String? = null,
    val photoVersion: Long = 0L,
    val totalCount: Int = 0,
    val yearsAgoToday: Int? = null,
    /** Direct bitmap override for deterministic screenshot tests without disk files. / Ekran görüntüsü testleri için doğrudan bitmap. */
    val previewBitmap: ImageBitmap? = null,
)

sealed interface PhotoAction {
    data object PickPhotos : PhotoAction
}

@Immutable
data class CalendarMonthWidgetState(
    val hasPermission: Boolean = false,
    val year: Int = 2026,
    val month: Int = 12,
    val todayDayOfMonth: Int = 14,
    val eventDays: Set<Int> = emptySet(),
)

sealed interface NoteAction {
    data class OpenEditor(val placedItemId: Long, val currentText: String) : NoteAction
}

@Immutable
data class TimerWidgetState(
    val durationMinutes: Int = TimerWidgetOptions.DEFAULT_MINUTES,
    val remainingMs: Long = TimerWidgetOptions.DEFAULT_MINUTES * 60_000L,
    val phase: FocusTimerPhase = FocusTimerPhase.IDLE,
    val progress: Float = 0f,
    val finishSignal: Int = 0,
)

sealed interface TimerAction {
    data object ToggleStartPause : TimerAction
    data object Reset : TimerAction
}

@Immutable
data class StorageWidgetState(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

sealed interface StorageAction {
    data object OpenStorageSettings : StorageAction
}

@Immutable
data class HomeWidgetsUiState(
    val glance: GlanceWidgetState = GlanceWidgetState(),
    val music: MusicWidgetState = MusicWidgetState(),
    val agenda: AgendaWidgetState = AgendaWidgetState(),
    val calendarMonth: CalendarMonthWidgetState = CalendarMonthWidgetState(),
    val clock: ClockWidgetState = ClockWidgetState(),
    val weather: WeatherWidgetState = WeatherWidgetState(),
    val photo: PhotoWidgetState = PhotoWidgetState(),
    val battery: BatteryWidgetState = BatteryWidgetState(),
    val timer: TimerWidgetState = TimerWidgetState(),
    val storage: StorageWidgetState = StorageWidgetState(),
    val quick: QuickWidgetState = QuickWidgetState(),
    val contacts: ContactsWidgetState = ContactsWidgetState(),
)

fun MusicSnapshot.toUiState(): MusicWidgetState = MusicWidgetState(
    hasPermission = hasPermission,
    hasActiveTrack = hasActiveTrack,
    isRecent = isRecent,
    title = title,
    artist = artist,
    album = album,
    artwork = artwork?.takeUnless { it.isRecycled }?.asImageBitmap(),
    artSurfaceColor = artColors?.let { Color(it.surfaceArgb) },
    artAccentColor = artColors?.let { Color(it.accentArgb) },
    artOnSurfaceColor = artColors?.let { Color(it.onSurfaceArgb) },
    artOnAccentColor = artColors?.let { Color(it.onAccentArgb) },
    durationMs = durationMs,
    positionMs = positionMs,
    isPlaying = isPlaying,
    sourceAppLabel = sourceAppLabel,
    sourceAppIcon = sourceAppIcon?.takeUnless { it.isRecycled }?.asImageBitmap(),
    outputDeviceName = outputDevice?.name,
    isExternalOutput = outputDevice?.isExternal == true,
    canShuffle = canShuffle,
    isShuffleOn = isShuffleOn,
    hasLikeAction = hasLikeAction,
    isLiked = isLiked,
)

fun CalendarSnapshot.toUiState(): AgendaWidgetState {
    val zone = ZoneId.systemDefault()
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    return AgendaWidgetState(
        hasPermission = hasPermission,
        days = days.map { day ->
            AgendaDayItem(
                dayOfWeekShort = day.dayOfWeekShort,
                dayOfMonth = day.dayOfMonth,
                isToday = day.isToday,
                eventCount = day.eventCount,
                dayStartMillis = day.dayStartMillis,
            )
        },
        upcomingEvents = upcomingEvents.map { ev ->
            val range = if (ev.allDay) {
                ""
            } else {
                val start = Instant.ofEpochMilli(ev.startMillis).atZone(zone).format(formatter)
                val end = Instant.ofEpochMilli(ev.endMillis).atZone(zone).format(formatter)
                "$start – $end"
            }
            AgendaEventItem(
                eventId = ev.eventId,
                title = ev.title,
                timeRangeText = range,
                allDay = ev.allDay,
                location = ev.location,
                calendarColor = Color(ev.calendarColorArgb),
                startsInMinutes = ev.startsInMinutes,
                meetingUrl = ev.meetingUrl,
            )
        },
    )
}

fun ClockSnapshot.toUiState(): ClockWidgetState = ClockWidgetState(
    hour = hour,
    minute = minute,
    dayLabel = dayLabel,
    nextAlarmText = nextAlarmText,
    dayOfMonth = dayOfMonth,
    weekdayShort = weekdayShort,
    monthName = monthName,
    fullDateLabel = fullDateLabel,
    is24HourSystem = is24HourSystem,
)

fun BatterySnapshot.toUiState(): BatteryWidgetState = BatteryWidgetState(
    phoneLevel = phoneLevel,
    isCharging = isCharging,
    chargeRemainingMinutes = chargeRemainingMinutes,
    bluetoothDevice = bluetoothDevice?.let { BluetoothBatteryUi(it.name, it.level) },
)

fun QuickSnapshot.toUiState(): QuickWidgetState = QuickWidgetState(
    torchAvailable = torchAvailable,
    torchOn = torchOn,
    wifiEnabled = wifiEnabled,
    wifiConnected = wifiConnected,
    wifiSsid = wifiSsid,
    bluetoothEnabled = bluetoothEnabled,
    bluetoothDeviceName = bluetoothDeviceName,
    dndPolicyGranted = dndPolicyGranted,
    dndOn = dndOn,
)

fun ContactsSnapshot.toUiState(): ContactsWidgetState = ContactsWidgetState(
    hasPermission = hasPermission,
    contacts = contacts.map { contact ->
        StarredContactUi(
            id = contact.id,
            lookupKey = contact.lookupKey,
            displayName = contact.displayName,
            phoneNumber = contact.phoneNumber,
            photo = contact.photo?.takeUnless { it.isRecycled }?.asImageBitmap(),
            hasUnread = contact.hasUnread,
        )
    },
)

fun CalendarSnapshot.toMonthUiState(): CalendarMonthWidgetState = CalendarMonthWidgetState(
    hasPermission = hasPermission,
    year = currentYear,
    month = currentMonth,
    todayDayOfMonth = todayDayOfMonth,
    eventDays = monthEventDays,
)

fun WeatherSnapshot.toUiState(): WeatherWidgetState = WeatherWidgetState(
    networkEnabled = networkEnabled,
    hasLocationPermission = hasLocationPermission,
    data = data,
    isStale = isStale,
    isLoading = isLoading,
)

fun PhotoWidgetSnapshot.toUiState(): PhotoWidgetState = PhotoWidgetState(
    photoPath = photoPath,
    photoVersion = photoVersion,
    totalCount = totalCount,
    yearsAgoToday = yearsAgoToday,
)

fun TimerSnapshot.toUiState(): TimerWidgetState = TimerWidgetState(
    durationMinutes = durationMinutes,
    remainingMs = remainingMs,
    phase = phase,
    progress = progress,
    finishSignal = finishSignal,
)

fun StorageSnapshot.toUiState(): StorageWidgetState = StorageWidgetState(
    usedBytes = usedBytes,
    totalBytes = totalBytes,
)

fun AtAGlanceInfo.toGlanceWidgetState(weather: WeatherWidgetState): GlanceWidgetState {
    val activeData = if (weather.networkEnabled) weather.data else null
    return GlanceWidgetState(
        longDate = formattedDate,
        shortDate = shortDate.ifEmpty { formattedDate },
        nextAlarmText = nextAlarmText,
        weatherTempC = activeData?.temperatureC,
        weatherKind = activeData?.kind,
    )
}
