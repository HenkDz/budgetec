package com.budgetec.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `thousands grouping`() {
        assertEquals("41,500", Formatters.formatDzd(41500))
        assertEquals("250", Formatters.formatDzd(250))
        assertEquals("1,000,000", Formatters.formatDzd(1000000))
        assertEquals("0", Formatters.formatDzd(0))
        assertEquals("-850", Formatters.formatDzd(-850))
    }

    @Test
    fun `month key`() {
        assertEquals("2026-08", Formatters.monthKey(2026, 8))
        assertEquals("2026-01", Formatters.monthKey(2026, 1))
    }

    @Test
    fun `month key from epoch`() {
        // 2026-08-02 12:00:00 local time
        val epoch = java.time.LocalDate.of(2026, 8, 2)
            .atTime(12, 0)
            .atZone(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        assertEquals("2026-08", Formatters.monthKeyOf(epoch))
    }

    @Test
    fun `month bounds are inside the month`() {
        val start = Formatters.monthStartMillis("2026-08")
        val end = Formatters.monthEndMillis("2026-08")
        val inMonth = java.time.LocalDate.of(2026, 8, 15)
            .atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        assert(start <= inMonth && inMonth <= end)
        assert(end - start >= 28L * 24 * 3600 * 1000)
    }

    @Test
    fun `month label`() {
        assertEquals("August 2026", Formatters.monthLabel("2026-08"))
    }

    @Test
    fun `date spend keeps the current local time on the selected day`() {
        val zone = java.time.ZoneId.systemDefault()
        val now = java.time.LocalDate.of(2026, 8, 12)
            .atTime(18, 42)
            .atZone(zone)
            .toInstant().toEpochMilli()

        val selected = Formatters.epochAtDateWithCurrentTime(java.time.LocalDate.of(2026, 8, 2), now)
        val local = java.time.Instant.ofEpochMilli(selected).atZone(zone)

        assertEquals(java.time.LocalDate.of(2026, 8, 2), local.toLocalDate())
        assertEquals(java.time.LocalTime.of(18, 42), local.toLocalTime())
    }
}
