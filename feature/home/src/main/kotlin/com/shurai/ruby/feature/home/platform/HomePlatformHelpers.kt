// Home-only "at a glance" source (date + next alarm). Shared lookups live in core:platform's AppSystemExtras.
// Yalnız ana ekrana özgü "bir bakışta" kaynağı (tarih + sonraki alarm). Ortak sorgular core:platform'daki
// AppSystemExtras'ta.
package com.shurai.ruby.feature.home.platform

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.text.format.DateFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/** Snapshot shown in the Glance widget. / Bir bakışta widget'ında gösterilen özet. */
data class AtAGlanceInfo(
    val formattedDate: String = "",
    val shortDate: String = "",
    val nextAlarmText: String? = null,
)

/**
 * Observes date and next-alarm changes via system broadcasts rather than ticking every minute.
 * Why: zero idle work on the home screen (avoids waking up or redrawing every minute).
 *
 * Tarih ve sıradaki alarm değişimlerini dakikada bir değil sistem yayınlarıyla izler.
 * Neden: ana ekranda boşta sıfır iş (her dakika uyanma ya da yeniden çizim olmaz).
 */
class HomeAtAGlanceSource(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    val info: Flow<AtAGlanceInfo> = callbackFlow {
        trySend(readSnapshot())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(readSnapshot())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            // Throws only if the receiver is already gone; nothing left to clean up then.
            // Yalnız alıcı zaten kaldırılmışsa hata verir; o zaman temizlenecek bir şey kalmamıştır.
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun readSnapshot(): AtAGlanceInfo {
        val locale = Locale.getDefault()
        val today = LocalDate.now()
        val rawDate = today.format(DateTimeFormatter.ofPattern(DATE_PATTERN, locale))
        val formattedDate = rawDate.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        val rawShort = today.format(DateTimeFormatter.ofPattern(SHORT_DATE_PATTERN, locale))
        val shortDate = rawShort.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        val triggerTime = runCatching { alarmManager?.nextAlarmClock?.triggerTime }.getOrNull()
        val alarmText = triggerTime?.let { millis ->
            DateFormat.getTimeFormat(context).format(Date(millis))
        }
        return AtAGlanceInfo(
            formattedDate = formattedDate,
            shortDate = shortDate,
            nextAlarmText = alarmText,
        )
    }

    private companion object {
        const val DATE_PATTERN = "EEEE, d MMMM"
        const val SHORT_DATE_PATTERN = "d MMM EEE"
    }
}
