package com.budgetec.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF059669)
private val LightScheme = lightColorScheme(
    primary = Green,
    secondary = Color(0xFF047857),
    background = Color(0xFFF2F4F7),
    surface = Color(0xFFFFFFFF)
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    secondary = Color(0xFF10B981)
)

@Composable
fun BudgetecTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
