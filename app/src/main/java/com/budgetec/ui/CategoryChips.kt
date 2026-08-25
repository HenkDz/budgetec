package com.budgetec.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgetec.data.CATEGORIES
import com.budgetec.data.Category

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
    val color = categoryColor(category)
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

/**
 * Compact category picker: parents stay visible and one parent's children expand below it.
 * Transactions still store the full display label, so existing data remains compatible.
 */
@Composable
fun CategorySelector(
    categories: List<Category>,
    selected: String?,
    onSelected: (String?) -> Unit
) {
    var expandedParentId by remember { mutableStateOf<Long?>(null) }
    val parents = categories.filter { it.parentId == null }

    if (parents.isEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CATEGORIES.forEach { option ->
                CategoryChip(option, selected == option) {
                    onSelected(if (selected == option) null else option)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            parents.forEach { parent ->
                val parentSelected = selected == parent.name || selected?.startsWith("${parent.name} · ") == true
                CategoryChip(
                    category = parent.name,
                    selected = parentSelected,
                    onClick = {
                        onSelected(if (selected == parent.name) null else parent.name)
                        expandedParentId = if (expandedParentId == parent.id) null else parent.id
                    }
                )
            }
        }

        val expandedParent = parents.firstOrNull { it.id == expandedParentId }
        AnimatedVisibility(visible = expandedParent != null) {
            Column {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories
                        .filter { it.parentId == expandedParent?.id }
                        .forEach { child ->
                            val label = categoryLabel(child, categories)
                            CategoryChip(
                                category = label,
                                selected = selected == label,
                                onClick = { onSelected(if (selected == label) null else label) }
                            )
                        }
                }
            }
        }
    }
}

fun categoryColor(category: String): Color =
    CategoryColors[category.substringBefore(" · ")] ?: Color(0xFF64748B)

/** User-facing labels keep the parent visible for subcategories. */
fun categoryLabel(category: Category, categories: List<Category>): String {
    val parent = category.parentId?.let { id -> categories.firstOrNull { it.id == id }?.name }
    return if (parent == null) category.name else "$parent · ${category.name}"
}
