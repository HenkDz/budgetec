package com.budgetec.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgetec.data.AppRepository
import com.budgetec.data.CATEGORIES
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.data.Transaction
import com.budgetec.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    repository: AppRepository,
    snackbarHostState: SnackbarHostState,
    onDataChanged: () -> Unit
) {
    val currentYm = Formatters.monthKeyOf(System.currentTimeMillis())
    var ym by remember { mutableStateOf(currentYm) }
    val allTx by repository.allTransactions.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    val monthTx = allTx.filter {
        it.createdAt in Formatters.monthStartMillis(ym) until Formatters.monthEndMillis(ym)
    }
    val grouped = monthTx.groupBy { Formatters.dayOf(it.createdAt) }.toSortedMap(reverseOrder())

    var editing by remember { mutableStateOf<Transaction?>(null) }
    var confirmDelete by remember { mutableStateOf<Transaction?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ym = previousMonth(ym) }) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                text = Formatters.monthLabel(ym),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = { if (ym < currentYm) ym = nextMonth(ym) }) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Spacer(Modifier.height(8.dp))

        if (monthTx.isEmpty()) {
            Text("No purchases this month", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn {
                grouped.forEach { (day, txList) ->
                    item(key = "day-$day") {
                        Text(
                            day,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(txList, key = { it.id }) { tx ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { editing = tx }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (tx.type == TYPE_CASHOUT) "Cashout" else (tx.category ?: "Purchase"),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(Formatters.timeOf(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(Formatters.formatDzd(tx.amount), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { tx ->
        var amount by remember(tx.id) { mutableStateOf(tx.amount.toString()) }
        var category by remember(tx.id) { mutableStateOf(tx.category) }
        var note by remember(tx.id) { mutableStateOf(tx.note.orEmpty()) }
        ModalBottomSheet(onDismissRequest = { editing = null }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Text("Edit transaction", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Amount (DZD)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATEGORIES.forEach { c ->
                        CategoryChip(
                            category = c,
                            selected = category == c,
                            onClick = { category = if (category == c) null else c }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(40) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val a = amount.toIntOrNull() ?: return@Button
                        if (a <= 0) return@Button
                        scope.launch {
                            repository.updateTransaction(tx.id, a, category, note)
                            onDataChanged()
                        }
                        editing = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save changes") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmDelete = tx; editing = null },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            }
        }
    }

    confirmDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete transaction?") },
            text = { Text("${Formatters.formatDzd(tx.amount)} DZD · ${tx.category ?: "Cashout"} will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.deleteTransaction(tx.id)
                        onDataChanged()
                    }
                    confirmDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } }
        )
    }
}

private fun previousMonth(yearMonth: String): String {
    val d = java.time.LocalDate.parse("$yearMonth-01").minusMonths(1)
    return Formatters.monthKey(d.year, d.monthValue)
}

private fun nextMonth(yearMonth: String): String {
    val d = java.time.LocalDate.parse("$yearMonth-01").plusMonths(1)
    return Formatters.monthKey(d.year, d.monthValue)
}
