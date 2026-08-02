package com.budgetec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgetec.data.AppRepository
import com.budgetec.data.Transaction
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.util.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val CategoryColors = mapOf(
    "Food" to Color(0xFFF59E0B),
    "Transport" to Color(0xFF3B82F6),
    "Home" to Color(0xFFEF4444),
    "Phone" to Color(0xFF8B5CF6),
    "Health" to Color(0xFF10B981),
    "Other" to Color(0xFF64748B)
)

private val BudgetGradient = Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF047857)))

@Composable
fun TodayScreen(repository: AppRepository, onNavigate: (Screen) -> Unit) {
    val currentYm = remember { Formatters.monthKeyOf(System.currentTimeMillis()) }
    val budget by repository.budgetFor(currentYm).collectAsState(initial = null)
    val spent by repository.spentFor(currentYm).collectAsState(initial = 0)
    val allTx by repository.allTransactions.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showBudgetDialog by remember { mutableStateOf(false) }
    var previousBudget by remember { mutableStateOf<Int?>(null) }

    val todayStart = remember { Formatters.dayStartMillis(System.currentTimeMillis()) }
    val todayEnd = remember { Formatters.dayEndMillis(System.currentTimeMillis()) }
    val todayTx = allTx.filter { it.createdAt in todayStart until todayEnd }

    // Month rollover: if current month has no budget and a previous month had one, ask (prefilled).
    LaunchedEffect(Unit) {
        val current = repository.budgetFor(currentYm).first()
        if (current == null) {
            val previous = repository.latestBudgetBefore(currentYm)
            if (previous != null) {
                previousBudget = previous.amount
                showBudgetDialog = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Today",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        if (budget == null) {
            Card(
                onClick = { showBudgetDialog = true },
                modifier = Modifier.background(BudgetGradient, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Text(
                    text = "Set ${Formatters.monthLabel(currentYm)} budget →",
                    modifier = Modifier.padding(16.dp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Card(
                modifier = Modifier.background(BudgetGradient, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = "${Formatters.monthLabel(currentYm).uppercase()} BUDGET",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${Formatters.formatDzd((budget?.amount ?: 0) - spent)} DZD left",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Budget ${Formatters.formatDzd(budget?.amount ?: 0)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                        Text("Spent ${Formatters.formatDzd(spent)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ((spent.toFloat() / (budget?.amount ?: 1)).coerceIn(0f, 1f)) },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("RECENT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))

        if (todayTx.isEmpty()) {
            Text(
                "No purchases today",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            todayTx.forEach { tx ->
                TransactionRow(tx)
            }
        }
    }

    if (showBudgetDialog) {
        var amount by remember { mutableStateOf(previousBudget?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Set ${Formatters.monthLabel(currentYm)} budget?") },
            text = {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("DZD") },
                    placeholder = { Text("e.g. 60000") }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = (amount.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        scope.launch { repository.upsertBudget(currentYm, amount.toInt()) }
                        showBudgetDialog = false
                    }
                ) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text("Skip") } }
        )
    }
}

@Composable
fun TransactionRow(tx: Transaction) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(CategoryColors[tx.category] ?: Color(0xFF6B7280), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tx.type == TYPE_CASHOUT) "💵" else (tx.category?.take(1) ?: "•"),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(Modifier.size(10.dp))
            Column {
                Text(
                    text = if (tx.type == TYPE_CASHOUT) "Cashout" else (tx.category ?: "Purchase"),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(Formatters.timeOf(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = Formatters.formatDzd(tx.amount),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
