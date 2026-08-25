package com.budgetec.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.absoluteValue

object Formatters {
    private val MONTH_LABEL = DateTimeFormatter.ofPattern("MMMM yyyy")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")
    private val DAY = DateTimeFormatter.ofPattern("EEE, MMM d")

    /** Manual grouping — locale-independent and deterministic. 41500 -> "41,500". */
    fun formatDzd(amount: Int): String {
        val value = amount.toLong()
        val sign = if (value < 0) "-" else ""
        val digits = value.absoluteValue.toString()
        return sign + digits.reversed().chunked(3).joinToString(",").reversed()
    }

    fun monthKey(year: Int, month: Int): String = "%04d-%02d".format(year, month)

    fun monthKeyOf(epochMillis: Long): String {
        val d = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        return monthKey(d.year, d.monthValue)
    }

    /** "2026-08" -> "August 2026" */
    fun monthLabel(yearMonth: String): String =
        LocalDate.parse("$yearMonth-01").format(MONTH_LABEL)

    fun monthStartMillis(yearMonth: String): Long =
        LocalDate.parse("$yearMonth-01").atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** First millisecond of the next month (exclusive upper bound). */
    fun monthEndMillis(yearMonth: String): Long =
        LocalDate.parse("$yearMonth-01").plusMonths(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun timeOf(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(TIME)

    fun dayOf(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(DAY)

    fun dayStartMillis(epochMillis: Long): Long =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun dayEndMillis(epochMillis: Long): Long =
        dayStartMillis(epochMillis) + 24L * 3600 * 1000

    /** Keep the current local clock time while placing a new spend on [date]. */
    fun epochAtDateWithCurrentTime(date: LocalDate, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = ZoneId.systemDefault()
        val currentTime = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalTime()
        return date.atTime(currentTime).atZone(zone).toInstant().toEpochMilli()
    }
}
