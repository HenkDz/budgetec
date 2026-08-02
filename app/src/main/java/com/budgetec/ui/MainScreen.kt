package com.budgetec.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.budgetec.data.AppRepository

@Composable
fun MainScreen(
    screen: Screen,
    onNavigate: (Screen) -> Unit,
    repository: AppRepository,
    snackbarHostState: SnackbarHostState,
    onDataChanged: () -> Unit = {}
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (screen !is Screen.QuickAdd) {
                NavigationBar {
                    NavigationBarItem(
                        selected = screen == Screen.Today,
                        onClick = { onNavigate(Screen.Today) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Today") }
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Calendar,
                        onClick = { onNavigate(Screen.Calendar) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Calendar") }
                    )
                    NavigationBarItem(
                        selected = screen == Screen.History,
                        onClick = { onNavigate(Screen.History) },
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Budget,
                        onClick = { onNavigate(Screen.Budget) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Budget") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (screen == Screen.Today) {
                FloatingActionButton(onClick = { onNavigate(Screen.QuickAdd()) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add purchase")
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (screen) {
                Screen.Today -> TodayScreen(repository, onNavigate)
                Screen.Calendar -> CalendarScreen(repository)
                Screen.History -> HistoryScreen(repository, snackbarHostState, onDataChanged)
                Screen.Budget -> BudgetScreen(repository, snackbarHostState, onDataChanged)
                is Screen.QuickAdd -> QuickAddScreen(
                    repository = repository,
                    initialBill = screen.bill,
                    initialCustom = screen.custom,
                    snackbarHostState = snackbarHostState,
                    onDataChanged = onDataChanged,
                    onDone = { onNavigate(Screen.Today) }
                )
            }
        }
    }
}
