// Pure focus timer state math: derives remaining time from a persisted end timestamp so the
// countdown stays exact even if the launcher process dies or sleeps.
//
// Saf odak zamanlayıcısı matematiği: kalan süreyi saklanan bitiş anından hesaplar; böylece
// başlatıcı kapansa veya uyusa bile ekrana dönünce doğru kalan süre gösterilir.
package com.shurai.ruby.core.model

import kotlin.math.ceil

/**
 * Pure persisted state of the focus timer widget.
 * - Idle: [endEpochMs] == null && [pausedRemainingMs] == null
 * - Running: [endEpochMs] != null
 * - Paused: [endEpochMs] == null && [pausedRemainingMs] != null
 */
data class FocusTimerData(
    val durationMinutes: Int = TimerWidgetOptions.DEFAULT_MINUTES,
    val endEpochMs: Long? = null,
    val pausedRemainingMs: Long? = null,
) {
    val durationMs: Long get() = durationMinutes.coerceAtLeast(1) * 60_000L
}

enum class FocusTimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

object TimerMath {
    /**
     * Computes remaining milliseconds at [nowEpochMs]. Never returns negative.
     * [nowEpochMs] anındaki kalan milisaniyeyi hesaplar; asla negatif dönmez.
     */
    fun remainingMs(data: FocusTimerData, nowEpochMs: Long): Long = when {
        data.endEpochMs != null -> (data.endEpochMs - nowEpochMs).coerceAtLeast(0L)
        data.pausedRemainingMs != null -> data.pausedRemainingMs.coerceIn(0L, data.durationMs)
        else -> data.durationMs
    }

    /**
     * Resolves the current phase at [nowEpochMs].
     * [nowEpochMs] anındaki zamanlayıcı aşamasını belirler.
     */
    fun phase(data: FocusTimerData, nowEpochMs: Long): FocusTimerPhase = when {
        data.endEpochMs != null && data.endEpochMs <= nowEpochMs -> FocusTimerPhase.FINISHED
        data.endEpochMs != null -> FocusTimerPhase.RUNNING
        data.pausedRemainingMs != null -> FocusTimerPhase.PAUSED
        else -> FocusTimerPhase.IDLE
    }

    /** Starts or resumes the timer from [nowEpochMs]. / Zamanlayıcıyı [nowEpochMs] anından başlatır veya sürdürür. */
    fun startOrResume(data: FocusTimerData, nowEpochMs: Long): FocusTimerData {
        val currentPhase = phase(data, nowEpochMs)
        val remaining = when (currentPhase) {
            FocusTimerPhase.PAUSED -> (data.pausedRemainingMs ?: data.durationMs).coerceAtLeast(1_000L)
            FocusTimerPhase.IDLE, FocusTimerPhase.FINISHED -> data.durationMs
            FocusTimerPhase.RUNNING -> return data
        }
        return data.copy(
            endEpochMs = nowEpochMs + remaining,
            pausedRemainingMs = null,
        )
    }

    /** Pauses a running timer at [nowEpochMs]. / Çalışan zamanlayıcıyı [nowEpochMs] anında duraklatır. */
    fun pause(data: FocusTimerData, nowEpochMs: Long): FocusTimerData {
        if (data.endEpochMs == null) return data
        val rem = (data.endEpochMs - nowEpochMs).coerceAtLeast(0L)
        return if (rem <= 0L) {
            reset(data)
        } else {
            data.copy(endEpochMs = null, pausedRemainingMs = rem)
        }
    }

    /** Resets the timer back to its full configured duration. / Zamanlayıcıyı tam süreye sıfırlar. */
    fun reset(data: FocusTimerData): FocusTimerData =
        data.copy(endEpochMs = null, pausedRemainingMs = null)

    /**
     * Formats [remainingMs] as `MM:SS` using ceiling seconds so `24:59.2` shows `25:00` until a full
     * second passes, while `0` shows `00:00`.
     *
     * [remainingMs] değerini `MM:SS` biçiminde döndürür; tam saniye geçmeden eksiltmez, `0` için `00:00` verir.
     */
    fun formatMmSs(remainingMs: Long): String {
        val clamped = remainingMs.coerceAtLeast(0L)
        val totalSeconds = ceil(clamped / 1000.0).toLong()
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val mStr = if (minutes < 10L) "0$minutes" else minutes.toString()
        val sStr = if (seconds < 10L) "0$seconds" else seconds.toString()
        return "$mStr:$sStr"
    }

    /** Returns normalized completion progress in 0f..1f. / 0f..1f arası tamamlanma oranını döner. */
    fun progressFraction(data: FocusTimerData, nowEpochMs: Long): Float {
        val total = data.durationMs.coerceAtLeast(1L)
        val rem = remainingMs(data, nowEpochMs)
        return (1f - rem.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}
