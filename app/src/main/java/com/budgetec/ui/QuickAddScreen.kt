package com.budgetec.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.budgetec.data.CATEGORIES
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.data.TYPE_PURCHASE
import com.budgetec.util.AmountLogic
import com.budgetec.util.Formatters
import kotlinx.coroutines.launch

private val BillBrushes = mapOf(
    2000 to Brush.verticalGradient(listOf(Color(0xFF1E40AF), Color(0xFF3B82F6))),
    1000 to Brush.verticalGradient(listOf(Color(0xFF065F46), Color(0xFF10B981))),
    500 to Brush.verticalGradient(listOf(Color(0xFF5B21B6), Color(0xFF8B5CF6)))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddScreen(
    repository: AppRepository,
    initialBill: Int?,
    initialCustom: Boolean,
    snackbarHostState: SnackbarHostState,
    onDataChanged: () -> Unit,
    onDone: () -> Unit
) {
    var bill by remember { mutableStateOf(initialBill) }
    var customMode by remember { mutableStateOf(initialCustom) }
    var type by remember { mutableStateOf(TYPE_PURCHASE) }
    var change by remember { mutableStateOf("0") }
    var amount by remember { mutableStateOf("0") }
    var category by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val changeInt = AmountLogic.parseAmount(change)
    val amountInt = AmountLogic.parseAmount(amount)
    val purchase = if (bill != null) AmountLogic.purchaseFromBill(bill!!, changeInt) else 0
    val canSave = when {
        bill != null -> AmountLogic.isValidChange(bill!!, changeInt)
        customMode -> amountInt > 0
        else -> false
    }
    val showChangeError = bill != null && !AmountLogic.isValidChange(bill!!, changeInt)

    fun save() {
        val amt = if (bill != null) purchase else amountInt
        scope.launch {
            val id = repository.addTransaction(type, amt, category, note)
            onDataChanged()
            val result = snackbarHostState.showSnackbar(
                message = "Saved · ${Formatters.formatDzd(amt)} DZD",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                repository.deleteTransaction(id)
                onDataChanged()
            }
            onDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("New purchase", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (!customMode && bill == null) {
            Spacer(Modifier.height(8.dp))
            Text("How did you pay?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))

            BillBrushes.forEach { (denomination, brush) ->
                Card(
                    onClick = { bill = denomination },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .background(brush, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("$denomination", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("DZD bill", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
            Card(
                onClick = { customMode = true },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Enter amount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Card(
                    modifier = Modifier.background(
                        BillBrushes[bill] ?: Brush.verticalGradient(listOf(Color(0xFF374151), Color(0xFF6B7280))),
                        RoundedCornerShape(12.dp)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Text(
                        text = if (bill != null) "Paid with $bill DZD" else "Custom amount",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        color = if (bill != null) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                IconButton(onClick = {
                    bill = null
                    customMode = false
                    change = "0"
                    amount = "0"
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Change payment method")
                }
            }

            if (customMode) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TYPE_PURCHASE, onClick = { type = TYPE_PURCHASE }, label = { Text("Purchase") })
                    FilterChip(selected = type == TYPE_CASHOUT, onClick = { type = TYPE_CASHOUT }, label = { Text("Cashout") })
                }
            }

            Spacer(Modifier.height(12.dp))
            if (bill != null) {
                ResultBox("Change received", change, big = false)
                ResultBox("Purchase", Formatters.formatDzd(purchase), big = true)
                if (showChangeError) {
                    Text(
                        "Change must be less than the bill",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                ResultBox("Amount", amount, big = true)
            }

            Spacer(Modifier.height(12.dp))
            Keypad(
                value = if (bill != null) change else amount,
                onValueChange = { new ->
                    if (bill != null) change = new else amount = new
                }
            )

            Spacer(Modifier.height(8.dp))
            Text("Category (optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { save() },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(if (bill != null) "Save purchase" else "Save", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultBox(label: String, value: String, big: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (big) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
