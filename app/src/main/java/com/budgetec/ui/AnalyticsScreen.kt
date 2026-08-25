package com.budgetec.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.budgetec.data.AppRepository
import com.budgetec.util.Formatters
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class AnalyticsLevel { Healthy, Watch, Over, Neutral }

private data class AnalyticsStatus(
    val level: AnalyticsLevel,
    val label: String,
    val detail: String
)

@Composable
fun AnalyticsScreen(
    repository: AppRepository,
    onNavigate: (Screen) -> Unit
) {
    val today = remember { LocalDate.now() }
    val currentMonth = remember { Formatters.monthKeyOf(System.currentTimeMillis()) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    val transactions by repository.allTransactions.collectAsState(initial = emptyList())
    val budget by repository.budgetFor(selectedMonth).collectAsState(initial = null)
    val budgets by repository.allBudgets.collectAsState(initial = emptyList())
    val summary = remember(selectedMonth, transactions, budget, today) {
        buildAnalytics(selectedMonth, transactions, budget, today)
    }
    val monthlyHistory = remember(selectedMonth, transactions, budgets) {
        buildMonthlyHistory(selectedMonth, transactions, budgets)
    }
    val categoryBreakdown = remember(selectedMonth, transactions) {
        buildCategoryBreakdown(selectedMonth, transactions)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Analytics",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Judge your pace, patterns, and next move",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { selectedMonth = shiftMonth(selectedMonth, -1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            IconButton(
                enabled = selectedMonth < currentMonth,
                onClick = { selectedMonth = shiftMonth(selectedMonth, 1) }
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Text(
            text = Formatters.monthLabel(selectedMonth),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )

        AnalyticsHeroCard(summary)
        Spacer(Modifier.height(10.dp))
        AnalyticsMetricGrid(summary)
        Spacer(Modifier.height(10.dp))
        PaceCard(summary)
        Spacer(Modifier.height(10.dp))
        DailySpendCard(summary)
        Spacer(Modifier.height(10.dp))
        CategoryBreakdownCard(summary, categoryBreakdown)
        Spacer(Modifier.height(10.dp))
        MonthlyHistoryCard(monthlyHistory)
        Spacer(Modifier.height(10.dp))
        WeekdayPatternCard(summary)
        Spacer(Modifier.height(10.dp))
        ComparisonCard(summary)
        Spacer(Modifier.height(10.dp))
        ReadoutCard(summary, categoryBreakdown)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onNavigate(Screen.History) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open transaction history")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AnalyticsHeroCard(summary: AnalyticsSummary) {
    val status = analyticsStatus(summary)
    val statusColor = when (status.level) {
        AnalyticsLevel.Healthy -> MaterialTheme.colorScheme.primary
        AnalyticsLevel.Watch -> MaterialTheme.colorScheme.tertiary
        AnalyticsLevel.Over -> MaterialTheme.colorScheme.error
        AnalyticsLevel.Neutral -> MaterialTheme.colorScheme.secondary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.14f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        status.label,
                        color = statusColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        status.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        money(summary.outflow),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("budget outflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (summary.budget == null) {
                Text(
                    "Set a budget to unlock pace and forecast judgments. Outflow is still tracked below.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Budget ${money(summary.budget)}", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${summary.usedPercent?.roundToInt() ?: 0}% used",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { ((summary.usedPercent ?: 0f) / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.18f)
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${money(summary.remaining)} remaining",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${summary.daysElapsed}/${summary.daysInMonth} days elapsed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Budget outflow = purchases + cashouts, matching the Budget screen.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalyticsMetricGrid(summary: AnalyticsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Outflow", money(summary.outflow), "all budget outflow", Modifier.weight(1f))
            MetricCard("Transactions", summary.transactionCount.toString(), "${summary.activeDays} active days", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Purchases", money(summary.purchases), "goods and services", Modifier.weight(1f))
            MetricCard("Cashouts", money(summary.cashouts), "cash withdrawals", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, caption: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PaceCard(summary: AnalyticsSummary) {
    SectionCard(title = "Pace & forecast", subtitle = "Actual spending compared with the time available") {
        if (summary.budget == null) {
            Text("No budget is set for this month, so a pace verdict cannot be calculated.")
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PaceValue("Spent", money(summary.outflow))
                PaceValue("Expected by now", money(summary.expectedByNow))
                PaceValue("Projected", money(summary.projectedOutflow))
            }
            Spacer(Modifier.height(10.dp))
            val delta = summary.paceDelta ?: 0
            Text(
                text = if (delta > 0) {
                    "${money(delta)} ahead of the even daily pace."
                } else if (delta < 0) {
                    "${money(-delta)} behind the even daily pace."
                } else {
                    "Exactly on the even daily pace."
                },
                color = if (delta > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (summary.isCurrentMonth) {
                    "Projection assumes the current daily outflow continues through month-end."
                } else {
                    "This month is complete; projected outflow equals actual outflow."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun PaceValue(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

@Composable
private fun DailySpendCard(summary: AnalyticsSummary) {
    SectionCard(
        title = "Daily outflow",
        subtitle = "${summary.activeDays} active days · ${money(summary.averagePerActiveDay)} average on a spending day"
    ) {
        val barColor = MaterialTheme.colorScheme.primary
        val futureColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
        val targetColor = MaterialTheme.colorScheme.tertiary
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 8.dp)
        ) {
            val maxAmount = maxOf(
                1f,
                summary.daily.maxOfOrNull { it.amount }?.toFloat() ?: 0f,
                summary.budget?.toFloat()?.div(summary.daysInMonth) ?: 0f
            )
            val slotWidth = size.width / summary.daily.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.68f).coerceAtLeast(2f)
            summary.budget?.let { budget ->
                val target = budget.toFloat() / summary.daysInMonth
                val y = size.height - (target / maxAmount * size.height)
                drawLine(
                    color = targetColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f)
                )
            }
            summary.daily.forEachIndexed { index, day ->
                if (day.amount > 0) {
                    val barHeight = (day.amount / maxAmount * size.height).coerceAtLeast(3f)
                    val x = index * slotWidth + (slotWidth - barWidth) / 2f
                    val isFuture = summary.isCurrentMonth && day.date.dayOfMonth > summary.daysElapsed
                    drawRoundRect(
                        color = if (isFuture) futureColor else barColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(summary.daysInMonth / 2).coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(summary.daysInMonth.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (summary.budget != null) {
            Text(
                "Dashed line = even daily budget pace",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    summary: AnalyticsSummary,
    breakdown: List<AnalyticsCategoryBranch>
) {
    var expandedCategory by remember(summary.yearMonth) { mutableStateOf<String?>(null) }
    var selectedSubcategory by remember(summary.yearMonth) { mutableStateOf<String?>(null) }
    val selectedBranch = breakdown.firstOrNull { it.label == expandedCategory }
    val selectedChild = selectedBranch?.subcategories?.firstOrNull { it.label == selectedSubcategory }
    val filteredRows = selectedChild?.rows ?: selectedBranch?.rows.orEmpty()

    SectionCard(
        title = "Where it went",
        subtitle = "Tap a category for its subcategories and the exact purchases behind it"
    ) {
        if (breakdown.isEmpty()) {
            Text("No categorized outflow in this month yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            breakdown.forEach { branch ->
                val isExpanded = branch.label == expandedCategory
                CategoryBranchCard(
                    branch = branch,
                    expanded = isExpanded,
                    selectedSubcategory = if (isExpanded) selectedSubcategory else null,
                    onCategoryClick = {
                        if (isExpanded) {
                            expandedCategory = null
                            selectedSubcategory = null
                        } else {
                            expandedCategory = branch.label
                            selectedSubcategory = null
                        }
                    },
                    onSubcategoryClick = { child ->
                        selectedSubcategory = if (selectedSubcategory == child) null else child
                    }
                )
                if (isExpanded) {
                    FilteredPurchaseList(
                        branch = branch,
                        selectedChild = selectedChild,
                        rows = filteredRows,
                        onClearChild = { selectedSubcategory = null }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun CategoryBranchCard(
    branch: AnalyticsCategoryBranch,
    expanded: Boolean,
    selectedSubcategory: String?,
    onCategoryClick: () -> Unit,
    onSubcategoryClick: (String) -> Unit
) {
    val accent = categoryColor(branch.label)
    Card(
        onClick = onCategoryClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) accent.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        )
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .background(accent, RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(branch.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (branch.subcategories.isEmpty()) {
                            "${branch.rows.size} ${if (branch.rows.size == 1) "purchase" else "purchases"}"
                        } else {
                            "${branch.subcategories.size} subcategories · ${branch.rows.size} purchases"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(money(branch.amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(percent(branch.share), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (expanded) "Collapse ${branch.label}" else "Expand ${branch.label}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { branch.share.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f)
            )
            AnimatedVisibility(visible = expanded) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = accent.copy(alpha = 0.22f))
                    if (branch.subcategories.isEmpty()) {
                        Text(
                            "No subcategories recorded yet. The purchases below are direct ${branch.label} spending.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 9.dp)
                        )
                    } else {
                        Text(
                            "Subcategories",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 9.dp, bottom = 2.dp)
                        )
                        branch.subcategories.forEach { child ->
                            SubcategoryRow(
                                child = child,
                                parentLabel = branch.label,
                                selected = selectedSubcategory == child.label,
                                accent = accent,
                                onClick = { onSubcategoryClick(child.label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubcategoryRow(
    child: AnalyticsSubcategory,
    parentLabel: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.66f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(child.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${child.rows.size} ${if (child.rows.size == 1) "purchase" else "purchases"} · ${percent(child.shareOfParent)} of $parentLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(money(child.amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (selected) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (selected) "Show all subcategory purchases" else "Filter purchases to ${child.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilteredPurchaseList(
    branch: AnalyticsCategoryBranch,
    selectedChild: AnalyticsSubcategory?,
    rows: List<com.budgetec.data.Transaction>,
    onClearChild: () -> Unit
) {
    val title = selectedChild?.label ?: branch.label
    val total = rows.sumOf { it.amount }
    Column(Modifier.padding(top = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Detailed purchases", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${rows.size} entries · ${money(total)} · filtered to $title",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedChild != null) {
                TextButton(onClick = onClearChild) { Text("All ${branch.label}") }
            }
        }
        Spacer(Modifier.height(4.dp))
        if (rows.isEmpty()) {
            Text("No purchases in this filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            rows.forEach { row -> AnalyticsPurchaseRow(row) }
        }
    }
}

@Composable
private fun AnalyticsPurchaseRow(row: com.budgetec.data.Transaction) {
    val isCashout = row.type == com.budgetec.data.TYPE_CASHOUT
    val accent = if (isCashout) MaterialTheme.colorScheme.tertiary else categoryColor(row.category.orEmpty())
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(34.dp)
                .background(accent, RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                row.note?.takeIf { it.isNotBlank() } ?: if (isCashout) "Cashout" else (row.category ?: "Uncategorized"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${Formatters.dayOf(row.createdAt)} · ${Formatters.timeOf(row.createdAt)}${if (row.note.isNullOrBlank()) "" else " · ${row.category ?: "Uncategorized"}"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(money(row.amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MonthlyHistoryCard(history: List<AnalyticsMonth>) {
    val visible = history.filter { it.budget != null || it.outflow > 0 }
    SectionCard(title = "Budget history", subtitle = "The last six months put today in context") {
        if (visible.isEmpty()) {
            Text("No budget or outflow history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val scaleMax = visible
                .maxOfOrNull { maxOf(it.outflow, it.budget ?: 0) }
                ?.coerceAtLeast(1)
                ?: 1
            visible.forEach { month ->
                val monthParts = Formatters.monthLabel(month.yearMonth).split(" ")
                val overBudget = month.budget != null && month.outflow > month.budget
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.width(68.dp)) {
                        Text(monthParts.firstOrNull().orEmpty(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(monthParts.getOrNull(1).orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(money(month.outflow), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                month.budget?.let { "budget ${money(it)}" } ?: "no budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((month.outflow.toFloat() / scaleMax).coerceIn(0f, 1f))
                                    .background(
                                        if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                            )
                        }
                    }
                }
            }
            Text(
                "Red means the recorded outflow exceeded that month's budget.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun WeekdayPatternCard(summary: AnalyticsSummary) {
    val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val maxAmount = summary.weekdayTotals.maxOrNull()?.coerceAtLeast(1) ?: 1
    val bestIndex = summary.weekdayTotals.indices.maxByOrNull { summary.weekdayTotals[it] }
    val worstIndex = summary.weekdayTotals.indices.minByOrNull { summary.weekdayTotals[it] }
    SectionCard(title = "Weekly pattern", subtitle = "Which days tend to cost you more") {
        summary.weekdayTotals.forEachIndexed { index, amount ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                Text(names[index], modifier = Modifier.width(40.dp), style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(
                    progress = { amount.toFloat() / maxAmount },
                    modifier = Modifier.weight(1f),
                    color = if (amount == 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(money(amount), modifier = Modifier.width(78.dp), style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        }
        if (summary.outflow > 0 && bestIndex != null && worstIndex != null) {
            Text(
                "Highest: ${names[bestIndex]} · lowest: ${names[worstIndex]}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ComparisonCard(summary: AnalyticsSummary) {
    SectionCard(title = "Compared with last month", subtitle = "A simple reality check against your previous total") {
        if (summary.priorMonthTransactionCount == 0 && summary.outflow == 0) {
            Text("There is not enough history for a comparison yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (summary.priorMonthOutflow == 0) {
            Text("Last month has no recorded outflow; this month is ${money(summary.outflow)}.")
        } else {
            val delta = summary.outflow - summary.priorMonthOutflow
            val deltaPercent = (delta.toFloat() * 100f / summary.priorMonthOutflow).roundToInt()
            Text(
                text = if (delta > 0) {
                    "${money(delta)} more than last month (+$deltaPercent%)."
                } else if (delta < 0) {
                    "${money(-delta)} less than last month (${deltaPercent}%)."
                } else {
                    "Exactly the same total as last month."
                },
                color = if (delta > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "This month ${money(summary.outflow)} · last month ${money(summary.priorMonthOutflow)} · purchases last month ${money(summary.priorMonthPurchases)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReadoutCard(
    summary: AnalyticsSummary,
    breakdown: List<AnalyticsCategoryBranch>
) {
    val top = breakdown.firstOrNull()
    val insight = when {
        summary.budget == null -> "Set a monthly budget first. Once it exists, this page can judge pace and forecast risk instead of only reporting totals."
        summary.transactionCount == 0 -> "No outflow is recorded yet. You have the full budget available, but the forecast will become meaningful after a few spending days."
        summary.projectedRemaining != null && summary.projectedRemaining < 0 -> "At the current daily pace, you are projected to finish ${money(-summary.projectedRemaining)} over budget. Reduce your average spending day or revisit the budget."
        summary.paceDelta != null && summary.paceDelta > maxOf(500, (summary.budget ?: 0) / 20) -> "You are spending faster than the calendar allows. A short pause in discretionary spending would bring the month back toward plan."
        top != null && top.share >= 0.45f -> "${top.label} is ${percent(top.share)} of your outflow. That concentration is the clearest place to look for a practical saving target."
        else -> "Your current outflow is within the planned pace. Keep watching the daily bars and the projected month-end total as the month progresses."
    }
    SectionCard(title = "Decision readout", subtitle = "A plain-language interpretation of the numbers") {
        Text(insight, style = MaterialTheme.typography.bodyMedium)
        if (summary.budget != null && summary.projectedRemaining != null) {
            Text(
                "Projected month-end balance: ${money(summary.projectedRemaining)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp), content = {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            content()
        })
    }
}

private fun analyticsStatus(summary: AnalyticsSummary): AnalyticsStatus {
    val budget = summary.budget ?: return AnalyticsStatus(
        AnalyticsLevel.Neutral,
        "No budget set",
        "Totals are visible, but pace cannot be judged until this month has a budget."
    )
    if (summary.outflow > budget) {
        return AnalyticsStatus(
            AnalyticsLevel.Over,
            "Over budget",
            "Recorded outflow is ${money(summary.outflow - budget)} above the plan."
        )
    }
    if (summary.projectedRemaining != null && summary.projectedRemaining < 0) {
        return AnalyticsStatus(
            AnalyticsLevel.Watch,
            "At risk",
            "Current pace points to a ${money(-summary.projectedRemaining)} overage by month-end."
        )
    }
    if (summary.paceDelta != null && summary.paceDelta > maxOf(500, budget / 20)) {
        return AnalyticsStatus(
            AnalyticsLevel.Watch,
            "Watch your pace",
            "Outflow is ${money(summary.paceDelta)} ahead of the even daily plan."
        )
    }
    return AnalyticsStatus(
        AnalyticsLevel.Healthy,
        "On track",
        "Your recorded outflow is within the budget pace for this point in the month."
    )
}

private fun shiftMonth(yearMonth: String, amount: Long): String =
    LocalDate.parse("$yearMonth-01").plusMonths(amount).let { Formatters.monthKey(it.year, it.monthValue) }

private fun money(amount: Int?): String = amount?.let { "${Formatters.formatDzd(it)} DZD" } ?: "—"

private fun percent(value: Float): String = "${value.times(100).roundToInt()}%"
