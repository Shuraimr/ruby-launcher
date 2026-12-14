// Unit tests for focus timer remaining-time calculation, pause/resume, expiry and MM:SS formatting.
// Odak zamanlayıcısının kalan süre hesabı, duraklatma/sürdürme, bitiş ve MM:SS biçimleme birim testleri.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerMathTest {

    @Test
    fun idleTimerReportsFullDurationAndZeroProgress() {
        val idle = FocusTimerData(durationMinutes = 25)
        assertEquals(FocusTimerPhase.IDLE, TimerMath.phase(idle, nowEpochMs = 1_000L))
        assertEquals(25 * 60_000L, TimerMath.remainingMs(idle, nowEpochMs = 1_000L))
        assertEquals("25:00", TimerMath.formatMmSs(TimerMath.remainingMs(idle, 1_000L)))
        assertEquals(0f, TimerMath.progressFraction(idle, 1_000L), 0.001f)
    }

    @Test
    fun runningTimerComputesRemainingFromPersistedEndEpochAcrossProcessDeath() {
        val startMs = 1_000_000L
        val running = TimerMath.startOrResume(FocusTimerData(durationMinutes = 25), nowEpochMs = startMs)
        assertEquals(startMs + 25 * 60_000L, running.endEpochMs)
        assertNull(running.pausedRemainingMs)

        // 10 minutes and 15 seconds later.
        // 10 dakika 15 saniye sonra.
        val laterMs = startMs + (10 * 60 + 15) * 1_000L
        assertEquals(FocusTimerPhase.RUNNING, TimerMath.phase(running, laterMs))
        assertEquals((14 * 60 + 45) * 1_000L, TimerMath.remainingMs(running, laterMs))
        assertEquals("14:45", TimerMath.formatMmSs(TimerMath.remainingMs(running, laterMs)))
    }

    @Test
    fun expiredTimerClampsToZeroAndEntersFinishedPhase() {
        val startMs = 500_000L
        val running = TimerMath.startOrResume(FocusTimerData(durationMinutes = 15), nowEpochMs = startMs)
        val afterEndMs = startMs + 16 * 60_000L

        assertEquals(FocusTimerPhase.FINISHED, TimerMath.phase(running, afterEndMs))
        assertEquals(0L, TimerMath.remainingMs(running, afterEndMs))
        assertEquals("00:00", TimerMath.formatMmSs(TimerMath.remainingMs(running, afterEndMs)))
        assertEquals(1f, TimerMath.progressFraction(running, afterEndMs), 0.001f)
    }

    @Test
    fun pauseAndResumePreservesRemainingTime() {
        val startMs = 100_000L
        val running = TimerMath.startOrResume(FocusTimerData(durationMinutes = 25), nowEpochMs = startMs)

        val pausedAt = startMs + 5 * 60_000L
        val paused = TimerMath.pause(running, nowEpochMs = pausedAt)
        assertEquals(FocusTimerPhase.PAUSED, TimerMath.phase(paused, pausedAt + 60_000L))
        assertEquals(20 * 60_000L, TimerMath.remainingMs(paused, pausedAt + 60_000L))

        val resumedAt = pausedAt + 120_000L
        val resumed = TimerMath.startOrResume(paused, nowEpochMs = resumedAt)
        assertEquals(FocusTimerPhase.RUNNING, TimerMath.phase(resumed, resumedAt))
        assertEquals(resumedAt + 20 * 60_000L, resumed.endEpochMs)
        assertEquals(19 * 60_000L, TimerMath.remainingMs(resumed, resumedAt + 60_000L))

        val reset = TimerMath.reset(resumed)
        assertEquals(FocusTimerPhase.IDLE, TimerMath.phase(reset, resumedAt))
        assertEquals(25 * 60_000L, TimerMath.remainingMs(reset, resumedAt))
    }

    @Test
    fun formatMmSsUsesCeilingSecondsAndZeroPadding() {
        assertEquals("00:00", TimerMath.formatMmSs(0L))
        assertEquals("00:00", TimerMath.formatMmSs(-500L))
        assertEquals("00:01", TimerMath.formatMmSs(1L))
        assertEquals("04:59", TimerMath.formatMmSs(298_500L))
        assertEquals("25:00", TimerMath.formatMmSs(25 * 60_000L))
        assertEquals("60:00", TimerMath.formatMmSs(60 * 60_000L))
    }
}
