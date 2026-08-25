package com.budgetec.ui

import com.budgetec.data.Budget
import com.budgetec.data.Transaction
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.util.Formatters
import java.time.LocalDate
import java.time.ZoneId

/** A category total used by the insights screen and its compact bar chart. */
data class AnalyticsCategory(
    val label: String,
    val amount: Int,
    val share: Float
)

/** A parent category with the rows and child totals needed for the drilldown UI. */
data class AnalyticsCategoryBranch(
    val label: String,
    val amount: Int,
    val share: Float,
    val rows: List<Transaction>,
    val subcategories: List<AnalyticsSubcategory>
)

data class AnalyticsSubcategory(
    val label: String,
    val amount: Int,
    val shareOfParent: Float,
    val rows: List<Transaction>
)

/** One calendar day in the selected month. Zero-spend days are retained so the chart is honest. */
data class AnalyticsDay(
    val date: LocalDate,
    val amount: Int
)

/** One point in the rolling budget-history view. */
data class AnalyticsMonth(
    val yearMonth: String,
    val budget: Int?,
    val outflow: Int,
    val remaining: Int?,
    val usedPercent: Float?
)

/**
 * Reconciled, presentation-ready numbers for one month.
 *
 * `outflow` intentionally includes both purchases and cashouts because that is the same
 * definition used by the existing budget screen. The split fields make that assumption visible
 * instead of hiding cashouts in a single total.
 */
data class AnalyticsSummary(
    val yearMonth: String,
    val budget: Int?,
    val outflow: Int,
    val purchases: Int,
    val cashouts: Int,
    val remaining: Int?,
    val usedPercent: Float?,
    val expectedByNow: Int?,
    val paceDelta: Int?,
    val projectedOutflow: Int?,
    val projectedRemaining: Int?,
    val transactionCount: Int,
    val activeDays: Int,
    val averagePerActiveDay: Int,
    val categories: List<AnalyticsCategory>,
    val daily: List<AnalyticsDay>,
    val weekdayTotals: List<Int>,
    val priorMonthOutflow: Int,
    val priorMonthPurchases: Int,
    val priorMonthTransactionCount: Int,
    val isCurrentMonth: Boolean,
    val daysElapsed: Int,
    val daysInMonth: Int
)

/**
 * Builds all analytics from the same transaction and budget rows used elsewhere in the app.
 * Keeping this calculation pure makes the forecast and reconciliation rules easy to test.
 */
fun buildAnalytics(
    yearMonth: String,
    transactions: List<Transaction>,
    budget: Budget?,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): AnalyticsSummary {
    val monthStart = LocalDate.parse("$yearMonth-01")
    val daysInMonth = monthStart.lengthOfMonth()
    val currentMonth = Formatters.monthKey(today.year, today.monthValue) == yearMonth
    val daysElapsed = when {
        currentMonth -> today.dayOfMonth.coerceIn(1, daysInMonth)
        today.isBefore(monthStart) -> 1
        else -> daysInMonth
    }

    fun rowsForMonth(start: LocalDate): List<Transaction> {
        val startMillis = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = start.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return transactions.filter { it.createdAt >= startMillis && it.createdAt < endMillis }
    }

    fun dayOf(row: Transaction): LocalDate =
        java.time.Instant.ofEpochMilli(row.createdAt).atZone(zone).toLocalDate()

    val monthRows = rowsForMonth(monthStart)
    val outflow = monthRows.sumOf { it.amount }
    val purchases = monthRows.filter { it.type != TYPE_CASHOUT }.sumOf { it.amount }
    val cashouts = monthRows.filter { it.type == TYPE_CASHOUT }.sumOf { it.amount }
    val remaining = budget?.let { it.amount - outflow }
    val usedPercent = budget?.takeIf { it.amount > 0 }?.let { outflow * 100f / it.amount }
    val expectedByNow = budget?.let { (it.amount.toLong() * daysElapsed / daysInMonth).toInt() }
    val paceDelta = expectedByNow?.let { outflow - it }
    val projectedOutflow = if (currentMonth) {
        (outflow.toLong() * daysInMonth / daysElapsed).toInt()
    } else {
        outflow
    }
    val projectedRemaining = budget?.let { it.amount - projectedOutflow }

    val totalsByCategory = monthRows
        .groupBy { row ->
            when {
                row.type == TYPE_CASHOUT -> "Cashout"
                row.category.isNullOrBlank() -> "Uncategorized"
                else -> row.category
            }
        }
        .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }
    val categoryTotal = totalsByCategory.sumOf { it.second }.coerceAtLeast(1)
    val categories = totalsByCategory.map { (label, amount) ->
        AnalyticsCategory(label, amount, amount.toFloat() / categoryTotal)
    }

    val rowsByDate = monthRows.groupBy(::dayOf)
    val daily = (1..daysInMonth).map { day ->
        val date = monthStart.withDayOfMonth(day)
        AnalyticsDay(date, rowsByDate[date].orEmpty().sumOf { it.amount })
    }
    val weekdayTotals = MutableList(7) { 0 }
    daily.forEach { day ->
        // DayOfWeek is Monday=1 ... Sunday=7; the UI starts at Sunday.
        val sundayFirstIndex = day.date.dayOfWeek.value % 7
        weekdayTotals[sundayFirstIndex] += day.amount
    }
    val activeDays = daily.count { it.amount > 0 }
    val averagePerActiveDay = if (activeDays == 0) 0 else outflow / activeDays

    val previousRows = rowsForMonth(monthStart.minusMonths(1))
    val priorMonthOutflow = previousRows.sumOf { it.amount }
    val priorMonthPurchases = previousRows.filter { it.type != TYPE_CASHOUT }.sumOf { it.amount }

    return AnalyticsSummary(
        yearMonth = yearMonth,
        budget = budget?.amount,
        outflow = outflow,
        purchases = purchases,
        cashouts = cashouts,
        remaining = remaining,
        usedPercent = usedPercent,
        expectedByNow = expectedByNow,
        paceDelta = paceDelta,
        projectedOutflow = projectedOutflow,
        projectedRemaining = projectedRemaining,
        transactionCount = monthRows.size,
        activeDays = activeDays,
        averagePerActiveDay = averagePerActiveDay,
        categories = categories,
        daily = daily,
        weekdayTotals = weekdayTotals,
        priorMonthOutflow = priorMonthOutflow,
        priorMonthPurchases = priorMonthPurchases,
        priorMonthTransactionCount = previousRows.size,
        isCurrentMonth = currentMonth,
        daysElapsed = daysElapsed,
        daysInMonth = daysInMonth
    )
}

/**
 * Groups one month's outflow by parent first, then by the stored `Parent · Child` path.
 * Direct parent spends are kept as a visible "Direct spending" child only when that parent
 * also has real subcategories, so no money disappears from the reconciliation.
 */
fun buildCategoryBreakdown(
    yearMonth: String,
    transactions: List<Transaction>,
    zone: ZoneId = ZoneId.systemDefault()
): List<AnalyticsCategoryBranch> {
    val monthStart = LocalDate.parse("$yearMonth-01")
    val startMillis = monthStart.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMillis = monthStart.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val monthRows = transactions
        .filter { it.createdAt >= startMillis && it.createdAt < endMillis }
        .sortedByDescending { it.createdAt }
    val total = monthRows.sumOf { it.amount }.coerceAtLeast(1)

    val byParent = monthRows.groupBy { categoryParent(it) }
    return byParent
        .map { (parent, rows) ->
            val directRows = rows.filter { categoryChild(it) == null }
            val childRows = rows
                .filter { categoryChild(it) != null }
                .groupBy { categoryChild(it).orEmpty() }
                .map { (child, childItems) ->
                    AnalyticsSubcategory(
                        label = child,
                        amount = childItems.sumOf { it.amount },
                        shareOfParent = childItems.sumOf { it.amount }.toFloat() / rows.sumOf { it.amount }.coerceAtLeast(1),
                        rows = childItems.sortedByDescending { it.createdAt }
                    )
                }
                .toMutableList()
            if (directRows.isNotEmpty() && childRows.isNotEmpty()) {
                childRows += AnalyticsSubcategory(
                    label = "Direct spending",
                    amount = directRows.sumOf { it.amount },
                    shareOfParent = directRows.sumOf { it.amount }.toFloat() / rows.sumOf { it.amount }.coerceAtLeast(1),
                    rows = directRows
                )
            }
            AnalyticsCategoryBranch(
                label = parent,
                amount = rows.sumOf { it.amount },
                share = rows.sumOf { it.amount }.toFloat() / total,
                rows = rows,
                subcategories = childRows.sortedByDescending { it.amount }
            )
        }
        .sortedByDescending { it.amount }
}

private fun categoryParent(row: Transaction): String = when {
    row.type == TYPE_CASHOUT -> "Cashout"
    row.category.isNullOrBlank() -> "Uncategorized"
    else -> row.category.orEmpty().substringBefore(" · ")
}

private fun categoryChild(row: Transaction): String? =
    if (row.type == TYPE_CASHOUT || row.category.isNullOrBlank() || !row.category.contains(" · ")) {
        null
    } else {
        row.category.substringAfter(" · ").takeIf { it.isNotBlank() }
    }

/** Builds a compact rolling history so a single good month is not mistaken for a good habit. */
fun buildMonthlyHistory(
    endYearMonth: String,
    transactions: List<Transaction>,
    budgets: List<Budget>,
    count: Int = 6,
    zone: ZoneId = ZoneId.systemDefault()
): List<AnalyticsMonth> {
    val endMonth = LocalDate.parse("$endYearMonth-01")
    val budgetsByMonth = budgets.associateBy { it.yearMonth }
    return (count.coerceAtLeast(1) - 1 downTo 0).map { offset ->
        val month = endMonth.minusMonths(offset.toLong())
        val yearMonth = Formatters.monthKey(month.year, month.monthValue)
        val startMillis = month.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = month.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val outflow = transactions
            .asSequence()
            .filter { it.createdAt >= startMillis && it.createdAt < endMillis }
            .sumOf { it.amount }
        val budget = budgetsByMonth[yearMonth]?.amount
        AnalyticsMonth(
            yearMonth = yearMonth,
            budget = budget,
            outflow = outflow,
            remaining = budget?.let { it - outflow },
            usedPercent = budget?.takeIf { it > 0 }?.let { outflow * 100f / it }
        )
    }
}
