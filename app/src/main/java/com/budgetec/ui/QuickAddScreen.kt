package com.budgetec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.budgetec.data.TYPE_CASHOUT
import com.budgetec.data.TYPE_PURCHASE
import com.budgetec.util.AmountLogic
import com.budgetec.util.Formatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private val BillBrushes = mapOf(
    2000 to Brush.verticalGradient(listOf(Color(0xFF1E40AF), Color(0xFF3B82F6))),
    1000 to Brush.verticalGradient(listOf(Color(0xFF065F46), Color(0xFF10B981))),
    500 to Brush.verticalGradient(listOf(Color(0xFF5B21B6), Color(0xFF8B5CF6)))
)

private val SpendDateFormat = DateTimeFormatter.ofPattern("EEE, MMM d")

@Composable
fun QuickAddScreen(
    repository: AppRepository,
    initialBill: Int?,
    initialCustom: Boolean,
    initialDate: LocalDate?,
    onDataChanged: () -> Unit,
    onSaved: (id: Long, amount: Int) -> Unit,
    onDone: () -> Unit
) {
    var bill by remember { mutableStateOf(initialBill) }
    var customMode by remember { mutableStateOf(initialCustom) }
    var type by remember { mutableStateOf(TYPE_PURCHASE) }
    var change by remember { mutableStateOf("0") }
    var amount by remember { mutableStateOf("0") }
    var category by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var spendDate by remember { mutableStateOf(initialDate ?: LocalDate.now()) }
    val categories by repository.categories.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    val changeInt = AmountLogic.parseAmount(change)
    val amountInt = AmountLogic.parseAmount(amount)
    val purchase = if (bill != null) AmountLogic.purchaseFromBill(bill!!, changeInt) else 0
    val isFutureDate = spendDate.isAfter(LocalDate.now())
    val canSave = when {
        bill != null -> AmountLogic.isValidChange(bill!!, changeInt) && !isFutureDate
        customMode -> amountInt > 0 && !isFutureDate
        else -> false
    }
    val showChangeError = bill != null && !AmountLogic.isValidChange(bill!!, changeInt)

    fun resetEntryMode() {
        bill = null
        customMode = false
        change = "0"
        amount = "0"
        type = TYPE_PURCHASE
    }

    fun save() {
        val savedAmount = if (bill != null) purchase else amountInt
        scope.launch {
            val id = repository.addTransaction(
                type = if (bill != null) TYPE_PURCHASE else type,
                amount = savedAmount,
                category = category,
                note = note,
                createdAt = Formatters.epochAtDateWithCurrentTime(spendDate)
            )
            onDataChanged()
            // Return to the list immediately; MainScreen owns the snackbar scope so Undo survives navigation.
            onSaved(id, savedAmount)
            onDone()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(Modifier.weight(1f)) {
                    Text("New spend", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "For ${spendDate.format(SpendDateFormat)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (bill != null || customMode) {
                    IconButton(onClick = { resetEntryMode() }) {
                        Icon(Icons.Default.Close, contentDescription = "Change payment method")
                    }
                }
            }

            if (!customMode && bill == null) {
                Spacer(Modifier.height(8.dp))
                Text("Choose a quick start", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Use the bill you handed over, or enter the exact amount.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillBrushes.toSortedMap(reverseOrder()).forEach { (denomination, brush) ->
                        Card(
                            onClick = { bill = denomination },
                            modifier = Modifier.weight(1f).background(brush, RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
                                Text("$denomination", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                                Text("DZD bill", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Card(
                    onClick = { customMode = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Enter exact amount", fontWeight = FontWeight.SemiBold)
                            Text("For purchases or cashouts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("→", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                if (customMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == TYPE_PURCHASE, onClick = { type = TYPE_PURCHASE }, label = { Text("Purchase") })
                        FilterChip(selected = type == TYPE_CASHOUT, onClick = { type = TYPE_CASHOUT }, label = { Text("Cashout") })
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Text(
                        text = "Paid with $bill DZD · type the change you received",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (bill != null) {
                    ResultBox("Change received", change, big = false)
                    ResultBox("Purchase", Formatters.formatDzd(purchase), big = true)
                    if (showChangeError) {
                        Text("Change must be less than the bill", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    ResultBox(if (type == TYPE_CASHOUT) "Cashout amount" else "Purchase amount", amount, big = true)
                }
                if (isFutureDate) {
                    Text("Future dates cannot be saved", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(8.dp))
                Keypad(
                    value = if (bill != null) change else amount,
                    compact = true,
                    onValueChange = { new -> if (bill != null) change = new else amount = new }
                )

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (categories.any { it.parentId != null }) " · tap a parent for more" else " · optional",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CategorySelector(
                    categories = categories,
                    selected = category,
                    onSelected = { category = it }
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(80) },
                    label = { Text("Note · optional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Button(
                onClick = { save() },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (bill != null) "Save purchase" else if (type == TYPE_CASHOUT) "Save cashout" else "Save purchase", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ResultBox(label: String, value: String, big: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = if (big) 9.dp else 7.dp),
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
