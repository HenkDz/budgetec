package com.budgetec.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val CategoryColors = mapOf(
    "Food" to Color(0xFFF59E0B),
    "Transport" to Color(0xFF3B82F6),
    "Home" to Color(0xFFEF4444),
    "Phone" to Color(0xFF8B5CF6),
    "Health" to Color(0xFF10B981),
    "Other" to Color(0xFF64748B)
)

/** Category chip with a unique color per category: filled + white text when selected,
 *  white with a colored outline and label when unselected. */
@Composable
fun CategoryChip(category: String, selected: Boolean, onClick: () -> Unit) {
    val color = CategoryColors[category] ?: Color(0xFF64748B)
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(category, fontWeight = FontWeight.SemiBold) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = color,
            selectedContainerColor = color,
            selectedLabelColor = Color.White
        ),
        border = BorderStroke(1.dp, color)
    )
}
