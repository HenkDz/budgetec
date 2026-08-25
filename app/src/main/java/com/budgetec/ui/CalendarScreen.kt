package com.budgetec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetec.data.AppRepository
import com.budgetec.util.Formatters
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val WeekDayLabels = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
private val DayLabelFormat = DateTimeFormatter.ofPattern("EEEE, MMM d")

@Composable
fun CalendarScreen(repository: AppRepository, onAddSpend: (LocalDate) -> Unit) {
    val currentYm = remember { Formatters.monthKeyOf(System.currentTimeMillis()) }
    var ym by remember { mutableStateOf(currentYm) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    val allTx by repository.allTransactions.collectAsState(initial = emptyList())

    val monthTx = allTx.filter {
        it.createdAt in Formatters.monthStartMillis(ym) until Formatters.monthEndMillis(ym)
    }
    val dayTotals = monthTx
        .groupBy { dayOfMonth(it.createdAt) }
        .mapValues { (_, txs) -> txs.sumOf { it.amount } }

    val firstOfMonth = LocalDate.parse("$ym-01")
    val daysInMonth = firstOfMonth.lengthOfMonth()
    // Week starts on Sunday: DayOfWeek.SUNDAY=7 -> offset 0, MONDAY=1 -> offset 1, ...
    val leadingBlanks = firstOfMonth.dayOfWeek.value % 7
    val cells = List(leadingBlanks) { 0 } + (1..daysInMonth).toList()
    val today = LocalDate.now()

    LaunchedEffect(ym) {
        selectedDay = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Calendar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ym = previousMonth(ym) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                text = Formatters.monthLabel(ym),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = { if (ym < currentYm) ym = nextMonth(ym) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        // Week header
        Row(Modifier.fillMaxWidth()) {
            WeekDayLabels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // Day grid: chunks of 7
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                week.forEach { day ->
                    if (day == 0) {
                        Box(Modifier.weight(1f).padding(2.dp))
                    } else {
                        val date = firstOfMonth.withDayOfMonth(day)
                        val isToday = date == today
                        val isSelected = date == selectedDay
                        val total = dayTotals[day] ?: 0
                        DayCell(
                            day = day,
                            total = total,
                            isToday = isToday,
                            isSelected = isSelected,
                            onClick = {
                                selectedDay = if (isSelected) null else date
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                // pad trailing cells of the last week
                repeat(7 - week.size) {
                    Box(Modifier.weight(1f).padding(2.dp))
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        val selectedDate = selectedDay
        if (selectedDate == null) {
            Text(
                "Tap a day to inspect it or add a spend",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val selectedTx = monthTx.filter { dayOfMonth(it.createdAt) == selectedDate.dayOfMonth }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = selectedDate.format(DayLabelFormat),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${Formatters.formatDzd(selectedTx.sumOf { it.amount })} DZD spent",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onAddSpend(selectedDate) },
                    enabled = !selectedDate.isAfter(today),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Add spend") }
            }
            Spacer(Modifier.height(8.dp))
            if (selectedTx.isEmpty()) {
                Text(
                    if (selectedDate.isAfter(today)) "Future days cannot have spends yet" else "No spends this day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                selectedTx.forEach { tx -> TransactionRow(tx) }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    total: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (isToday) 26.dp else 22.dp)
                .clip(CircleShape)
                .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$day",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
        if (total > 0) {
            Text(
                text = Formatters.formatDzd(total),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        } else {
            Spacer(Modifier.height(11.dp))
        }
    }
}

private fun dayOfMonth(epochMillis: Long): Int =
    java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .dayOfMonth

private fun previousMonth(yearMonth: String): String {
    val d = LocalDate.parse("$yearMonth-01").minusMonths(1)
    return Formatters.monthKey(d.year, d.monthValue)
}

private fun nextMonth(yearMonth: String): String {
    val d = LocalDate.parse("$yearMonth-01").plusMonths(1)
    return Formatters.monthKey(d.year, d.monthValue)
}
