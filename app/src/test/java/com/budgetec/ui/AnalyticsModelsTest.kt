package com.budgetec.ui

import com.budgetec.data.Budget
import com.budgetec.data.Transaction
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.data.TYPE_PURCHASE
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsModelsTest {
    private val zone = ZoneId.systemDefault()

    private fun row(
        date: LocalDate,
        amount: Int,
        type: String = TYPE_PURCHASE,
        category: String? = "Food"
    ) = Transaction(
        id = amount.toLong(),
        type = type,
        amount = amount,
        category = category,
        note = null,
        createdAt = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    )

    @Test
    fun `summary reconciles budget pace categories and cashouts`() {
        val transactions = listOf(
            row(LocalDate.of(2026, 8, 2), 2_000),
            row(LocalDate.of(2026, 8, 3), 1_000),
            row(LocalDate.of(2026, 8, 3), 500, TYPE_CASHOUT, null),
            row(LocalDate.of(2026, 7, 20), 1_000)
        )

        val summary = buildAnalytics(
            yearMonth = "2026-08",
            transactions = transactions,
            budget = Budget("2026-08", 10_000, 0),
            today = LocalDate.of(2026, 8, 10),
            zone = zone
        )

        assertEquals(3_500, summary.outflow)
        assertEquals(3_000, summary.purchases)
        assertEquals(500, summary.cashouts)
        assertEquals(6_500, summary.remaining)
        assertEquals(35f, summary.usedPercent!!, 0.01f)
        assertEquals(3_225, summary.expectedByNow)
        assertEquals(275, summary.paceDelta)
        assertEquals(10_850, summary.projectedOutflow)
        assertEquals(-850, summary.projectedRemaining)
        assertEquals(2, summary.activeDays)
        assertEquals(1_750, summary.averagePerActiveDay)
        assertEquals(31, summary.daily.size)
        assertEquals(1_000, summary.priorMonthOutflow)
        assertEquals(3_000, summary.categories.first { it.label == "Food" }.amount)
        assertEquals(3_500, summary.categories.sumOf { it.amount })
        assertTrue(summary.categories.first().label == "Food")
        assertTrue(summary.categories.any { it.label == "Cashout" && it.amount == 500 })
    }

    @Test
    fun `completed month uses actual total instead of extrapolating`() {
        val summary = buildAnalytics(
            yearMonth = "2026-07",
            transactions = listOf(row(LocalDate.of(2026, 7, 20), 4_000)),
            budget = Budget("2026-07", 10_000, 0),
            today = LocalDate.of(2026, 8, 10),
            zone = zone
        )

        assertEquals(31, summary.daysElapsed)
        assertEquals(4_000, summary.projectedOutflow)
        assertEquals(6_000, summary.projectedRemaining)
        assertTrue(!summary.isCurrentMonth)
    }

    @Test
    fun `rolling history joins budgets with transaction outflow`() {
        val history = buildMonthlyHistory(
            endYearMonth = "2026-08",
            transactions = listOf(
                row(LocalDate.of(2026, 7, 20), 4_000),
                row(LocalDate.of(2026, 8, 2), 2_000)
            ),
            budgets = listOf(
                Budget("2026-07", 5_000, 0),
                Budget("2026-08", 10_000, 0)
            ),
            count = 2,
            zone = zone
        )

        assertEquals(listOf("2026-07", "2026-08"), history.map { it.yearMonth })
        assertEquals(4_000, history[0].outflow)
        assertEquals(1_000, history[0].remaining)
        assertEquals(20f, history[1].usedPercent!!, 0.01f)
    }

    @Test
    fun `category breakdown keeps parent totals and nested purchase rows`() {
        val breakdown = buildCategoryBreakdown(
            yearMonth = "2026-08",
            transactions = listOf(
                row(LocalDate.of(2026, 8, 2), 2_000, category = "Food · Chicken"),
                row(LocalDate.of(2026, 8, 3), 1_000, category = "Food"),
                row(LocalDate.of(2026, 8, 4), 500, category = "Transport"),
                row(LocalDate.of(2026, 8, 5), 250, type = TYPE_CASHOUT, category = null)
            ),
            zone = zone
        )

        val food = breakdown.first { it.label == "Food" }
        val chicken = food.subcategories.first { it.label == "Chicken" }
        val direct = food.subcategories.first { it.label == "Direct spending" }

        assertEquals(3_000, food.amount)
        assertEquals(2_000, chicken.amount)
        assertEquals(1_000, direct.amount)
        assertEquals(1, chicken.rows.size)
        assertEquals(3_750, breakdown.sumOf { it.amount })
        assertEquals(250, breakdown.first { it.label == "Cashout" }.amount)
    }
}
