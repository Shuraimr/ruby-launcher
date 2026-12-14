// Unit tests for CalendarMonthGrid: December 2026 Monday-first layout, 31 days, today and event dots.
// CalendarMonthGrid birim testleri: Aralık 2026 Pazartesi başlangıcı, 31 gün, bugün ve etkinlik noktaları.
package com.shurai.ruby.core.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthGridTest {

    @Test
    fun december2026StartsMondayFirstWith31DaysAndCorrectOffsets() {
        val today = LocalDate.of(2026, 12, 14) // Monday / Pazartesi
        val eventDays = setOf(3, 9, 14, 18, 25)
        val rows = CalendarMonthGrid.build(
            year = 2026,
            month = 12,
            today = today,
            eventDays = eventDays,
        )

        // Dec 1, 2026 is Tuesday -> 1 leading blank (Monday) + 31 days = 32 slots -> 5 week rows.
        // 1 Aralık 2026 Salı -> 1 baş boşluk (Pazartesi) + 31 gün = 32 hücre -> 5 hafta satırı.
        assertEquals(5, rows.size)
        for (row in rows) {
            assertEquals(7, row.size)
        }

        // First row: [null (Mon), 1 (Tue), 2 (Wed), 3 (Thu), 4 (Fri), 5 (Sat), 6 (Sun)].
        assertNull(rows[0][0].dayOfMonth)
        assertEquals(1, rows[0][1].dayOfMonth)
        assertEquals(6, rows[0][6].dayOfMonth)
        assertTrue(rows[0][5].isWeekend)
        assertTrue(rows[0][6].isWeekend)
        assertFalse(rows[0][1].isWeekend)

        // Dec 14, 2026 is Monday -> row 2, column 0, marked today and hasEvent.
        assertEquals(14, rows[2][0].dayOfMonth)
        assertTrue(rows[2][0].isToday)
        assertTrue(rows[2][0].hasEvent)

        // Dec 31, 2026 is Thursday -> row 4, column 3; trailing Fri..Sun are null.
        assertEquals(31, rows[4][3].dayOfMonth)
        assertNull(rows[4][4].dayOfMonth)
        assertNull(rows[4][5].dayOfMonth)
        assertNull(rows[4][6].dayOfMonth)

        // Exactly days 1..31 appear in ascending order.
        val allDays = rows.flatten().mapNotNull { it.dayOfMonth }
        assertEquals((1..31).toList(), allDays)

        // Exactly the requested event days carry hasEvent = true, and only Dec 14 carries isToday = true.
        val markedEvents = rows.flatten().filter { it.hasEvent }.mapNotNull { it.dayOfMonth }.toSet()
        assertEquals(eventDays, markedEvents)
        val markedToday = rows.flatten().filter { it.isToday }.mapNotNull { it.dayOfMonth }
        assertEquals(listOf(14), markedToday)
    }

    @Test
    fun todayInDifferentMonthDoesNotHighlightAnyCell() {
        val rows = CalendarMonthGrid.build(
            year = 2026,
            month = 12,
            today = LocalDate.of(2026, 11, 14),
        )
        assertTrue(rows.flatten().none { it.isToday })
    }
}
