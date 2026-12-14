// Pure Kotlin Monday-first month calendar grid builder for the 4×2/4×3 Month Calendar widget.
// Why in core:model: deterministic date math is unit-testable on JVM without Android dependencies.
//
// 4×2/4×3 Ay Takvimi widget'ı için Pazartesi başlangıçlı saf Kotlin ay ızgarası üreticisi.
// Neden core:model'da: kararlı tarih matematiği Android bağımlılığı olmadan JVM'de birim test edilir.
package com.shurai.ruby.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Single cell in a 7-column (Mon..Sun) calendar month matrix; [dayOfMonth] is null for leading/trailing padding.
 * 7 sütunlu (Pzt..Paz) takvim matrisinde tek hücre; baş/son dolgu hücrelerinde [dayOfMonth] null olur.
 */
data class CalendarMonthCell(
    val dayOfMonth: Int?,
    val isToday: Boolean = false,
    val hasEvent: Boolean = false,
    val isWeekend: Boolean = false,
)

object CalendarMonthGrid {
    /**
     * Generates a Monday-first list of 7-cell week rows for [year]/[month].
     * Each row always has 7 elements (index 0 = Monday .. index 6 = Sunday).
     *
     * [year]/[month] için Pazartesi ile başlayan 7 hücreli hafta satırları üretir.
     * Her satırda 7 öğe bulunur (0 = Pazartesi .. 6 = Pazar).
     */
    fun build(
        year: Int,
        month: Int,
        today: LocalDate? = null,
        eventDays: Set<Int> = emptySet(),
    ): List<List<CalendarMonthCell>> {
        val ym = YearMonth.of(year, month)
        val daysInMonth = ym.lengthOfMonth()
        val firstDayOfWeek = ym.atDay(1).dayOfWeek
        // DayOfWeek.value is 1 (MONDAY) .. 7 (SUNDAY), so offset is 0..6.
        // DayOfWeek.value 1 (Pazartesi) .. 7 (Pazar) olduğundan kaydırma 0..6 olur.
        val leadingBlanks = firstDayOfWeek.value - DayOfWeek.MONDAY.value
        val totalSlots = leadingBlanks + daysInMonth
        val rowCount = (totalSlots + 6) / 7

        val todayDay = if (today != null && today.year == year && today.monthValue == month) {
            today.dayOfMonth
        } else {
            null
        }

        val rows = ArrayList<List<CalendarMonthCell>>(rowCount)
        for (row in 0 until rowCount) {
            val cells = ArrayList<CalendarMonthCell>(7)
            for (col in 0 until 7) {
                val slot = row * 7 + col
                val day = slot - leadingBlanks + 1
                val isWeekend = col >= 5
                if (day in 1..daysInMonth) {
                    cells += CalendarMonthCell(
                        dayOfMonth = day,
                        isToday = day == todayDay,
                        hasEvent = day in eventDays,
                        isWeekend = isWeekend,
                    )
                } else {
                    cells += CalendarMonthCell(dayOfMonth = null, isWeekend = isWeekend)
                }
            }
            rows += cells
        }
        return rows
    }
}
