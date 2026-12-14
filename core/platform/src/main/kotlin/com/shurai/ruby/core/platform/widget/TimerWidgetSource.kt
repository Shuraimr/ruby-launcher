// Focus timer widget source: stores endEpochMs/pausedRemainingMs in SharedPreferences so elapsed
// time stays exact across process death, ticks only while subscribed, and schedules a non-exact
// AlarmManager.setAndAllowWhileIdle notification broadcast without requiring exact-alarm permission.
//
// Odak zamanlayıcısı kaynağı: bitiş anını/duraklatılan süreyi SharedPreferences'ta saklar; süreç
// kapansa da doğru kalan süreyi hesaplar, yalnız görünürken sayar ve ek izin istemeden
// AlarmManager.setAndAllowWhileIdle ile bitiş bildirimi zamanlar.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.shurai.ruby.core.model.FocusTimerData
import com.shurai.ruby.core.model.FocusTimerPhase
import com.shurai.ruby.core.model.TimerMath
import com.shurai.ruby.core.model.TimerWidgetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerSnapshot(
    val durationMinutes: Int = TimerWidgetOptions.DEFAULT_MINUTES,
    val remainingMs: Long = TimerWidgetOptions.DEFAULT_MINUTES * 60_000L,
    val phase: FocusTimerPhase = FocusTimerPhase.IDLE,
    val progress: Float = 0f,
    /** Incremented once when the timer reaches zero while the launcher is in the foreground. / Ön planda sıfıra ulaşınca artar. */
    val finishSignal: Int = 0,
)

class TimerWidgetSource(
    private val context: Context,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    private val dataFlow = MutableStateFlow(readData())
    private var lastSignaledEndMs: Long? = null
    private var finishCounter: Int = 0

    val state: StateFlow<TimerSnapshot> = callbackFlow {
        fun emitNow() {
            val data = dataFlow.value
            val now = nowMs()
            val phase = TimerMath.phase(data, now)
            if (phase == FocusTimerPhase.FINISHED && data.endEpochMs != null && data.endEpochMs != lastSignaledEndMs) {
                lastSignaledEndMs = data.endEpochMs
                finishCounter++
                // Broadcast locally so TimerAlertReceiver posts the completion notification if not already fired.
                // Bitiş bildirimini göstermek için yerel yayını tetikle.
                sendFinishedBroadcast()
            }
            trySend(
                TimerSnapshot(
                    durationMinutes = data.durationMinutes,
                    remainingMs = TimerMath.remainingMs(data, now),
                    phase = phase,
                    progress = TimerMath.progressFraction(data, now),
                    finishSignal = finishCounter,
                ),
            )
        }

        emitNow()
        val dataJob = launch {
            dataFlow.collect { emitNow() }
        }
        val tickJob = launch {
            while (true) {
                val data = dataFlow.value
                val phase = TimerMath.phase(data, nowMs())
                if (phase == FocusTimerPhase.RUNNING) {
                    delay(TICK_MS)
                    emitNow()
                } else {
                    delay(IDLE_POLL_MS)
                }
            }
        }
        awaitClose {
            dataJob.cancel()
            tickJob.cancel()
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000L), initialSnapshot())

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun toggleStartPause() {
        val now = nowMs()
        val current = dataFlow.value
        val next = when (TimerMath.phase(current, now)) {
            FocusTimerPhase.RUNNING -> TimerMath.pause(current, now)
            FocusTimerPhase.IDLE, FocusTimerPhase.PAUSED, FocusTimerPhase.FINISHED ->
                TimerMath.startOrResume(current, now)
        }
        saveData(next)
        val end = next.endEpochMs
        if (end != null) {
            scheduleCompletionAlarm(end)
        } else {
            cancelCompletionAlarm()
        }
    }

    fun reset() {
        val next = TimerMath.reset(dataFlow.value)
        saveData(next)
        cancelCompletionAlarm()
    }

    /** Updates configured duration (15/25/45/60 min) and resets if not actively running. */
    fun setDurationMinutes(minutes: Int) {
        val valid = if (minutes in TimerWidgetOptions.PRESET_MINUTES) minutes else TimerWidgetOptions.DEFAULT_MINUTES
        val current = dataFlow.value
        if (current.durationMinutes == valid) return
        val next = if (current.endEpochMs != null) {
            current.copy(durationMinutes = valid)
        } else {
            FocusTimerData(durationMinutes = valid)
        }
        saveData(next)
    }

    fun refresh() {
        dataFlow.value = readData()
    }

    private fun initialSnapshot(): TimerSnapshot {
        val data = readData()
        val now = nowMs()
        return TimerSnapshot(
            durationMinutes = data.durationMinutes,
            remainingMs = TimerMath.remainingMs(data, now),
            phase = TimerMath.phase(data, now),
            progress = TimerMath.progressFraction(data, now),
            finishSignal = finishCounter,
        )
    }

    private fun readData(): FocusTimerData {
        val duration = prefs.getInt(KEY_DURATION_MIN, TimerWidgetOptions.DEFAULT_MINUTES)
        val end = if (prefs.contains(KEY_END_EPOCH_MS)) prefs.getLong(KEY_END_EPOCH_MS, 0L) else null
        val paused = if (prefs.contains(KEY_PAUSED_REM_MS)) prefs.getLong(KEY_PAUSED_REM_MS, 0L) else null
        return FocusTimerData(
            durationMinutes = duration,
            endEpochMs = end?.takeIf { it > 0L },
            pausedRemainingMs = paused?.takeIf { it > 0L },
        )
    }

    private fun saveData(data: FocusTimerData) {
        prefs.edit().apply {
            putInt(KEY_DURATION_MIN, data.durationMinutes)
            data.endEpochMs?.let { putLong(KEY_END_EPOCH_MS, it) } ?: remove(KEY_END_EPOCH_MS)
            data.pausedRemainingMs?.let { putLong(KEY_PAUSED_REM_MS, it) } ?: remove(KEY_PAUSED_REM_MS)
        }.apply()
        dataFlow.value = data
    }

    private fun scheduleCompletionAlarm(triggerAtEpochMs: Long) {
        val pi = alarmPendingIntent() ?: return
        runCatching {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pi)
        }
    }

    private fun cancelCompletionAlarm() {
        val pi = alarmPendingIntent() ?: return
        runCatching { alarmManager?.cancel(pi) }
    }

    private fun sendFinishedBroadcast() {
        runCatching {
            val intent = Intent(ACTION_TIMER_FINISHED).setPackage(context.packageName)
            context.sendBroadcast(intent)
        }
    }

    private fun alarmPendingIntent(): PendingIntent? = runCatching {
        val intent = Intent(ACTION_TIMER_FINISHED).setPackage(context.packageName)
        PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }.getOrNull()

    companion object {
        const val ACTION_TIMER_FINISHED = "com.shurai.ruby.action.TIMER_FINISHED"
        private const val PREFS_NAME = "ruby_focus_timer"
        private const val KEY_DURATION_MIN = "duration_min"
        private const val KEY_END_EPOCH_MS = "end_epoch_ms"
        private const val KEY_PAUSED_REM_MS = "paused_rem_ms"
        private const val ALARM_REQUEST_CODE = 1101
        private const val TICK_MS = 500L
        private const val IDLE_POLL_MS = 2_000L
    }
}
