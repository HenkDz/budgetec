package com.budgetec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgetec.data.AppRepository
import com.budgetec.data.Budget
import com.budgetec.util.Formatters
import kotlinx.coroutines.launch

private val BudgetGradient = Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF047857)))

@Composable
fun BudgetScreen(
    repository: AppRepository,
    snackbarHostState: SnackbarHostState,
    onDataChanged: () -> Unit
) {
    val currentYm = remember { Formatters.monthKeyOf(System.currentTimeMillis()) }
    val budget by repository.budgetFor(currentYm).collectAsState(initial = null)
    val spent by repository.spentFor(currentYm).collectAsState(initial = 0)
    var allBudgets by remember { mutableStateOf(emptyList<Budget>()) }
    val scope = rememberCoroutineScope()
    var showEdit by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { allBudgets = repository.allBudgetsOnce() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Budget", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.background(BudgetGradient, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(Formatters.monthLabel(currentYm).uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                Text(
                    text = if (budget == null) "No budget set" else "${Formatters.formatDzd((budget?.amount ?: 0) - spent)} DZD left",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Budget ${Formatters.formatDzd(budget?.amount ?: 0)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    Text("Spent ${Formatters.formatDzd(spent)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                }
                if (budget != null) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (spent.toFloat() / (budget?.amount ?: 1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = { showEdit = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (budget == null) "Set budget" else "Edit budget", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { showCategories = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Manage categories")
        }

        Spacer(Modifier.height(20.dp))
        Text("Past months", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))

        val past = allBudgets.filter { it.yearMonth < currentYm }
        if (past.isEmpty()) {
            Text("No previous budgets", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn {
                items(past, key = { it.yearMonth }) { b ->
                    PastMonthRow(repository, b.yearMonth)
                }
            }
        }
    }

    if (showEdit) {
        var amount by remember { mutableStateOf((budget?.amount ?: 0).toString()) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("${if (budget == null) "Set" else "Edit"} ${Formatters.monthLabel(currentYm)} budget") },
            text = {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("DZD") }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = (amount.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        scope.launch {
                            repository.upsertBudget(currentYm, amount.toInt())
                            onDataChanged()
                        }
                        showEdit = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } }
        )
    }

    if (showCategories) {
        CategoryManagerSheet(repository = repository, onDismiss = { showCategories = false })
    }
}

@Composable
private fun PastMonthRow(repository: AppRepository, yearMonth: String) {
    val budget by repository.budgetFor(yearMonth).collectAsState(initial = null)
    val spent by repository.spentFor(yearMonth).collectAsState(initial = 0)
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(Formatters.monthLabel(yearMonth), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text("Budget ${Formatters.formatDzd(budget?.amount ?: 0)} · Spent ${Formatters.formatDzd(spent)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${Formatters.formatDzd((budget?.amount ?: 0) - spent)} left", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
