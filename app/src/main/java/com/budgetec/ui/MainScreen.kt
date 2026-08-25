package com.budgetec.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.budgetec.data.AppRepository
import com.budgetec.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    screen: Screen,
    onNavigate: (Screen) -> Unit,
    repository: AppRepository,
    snackbarHostState: SnackbarHostState,
    onDataChanged: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository) {
        repository.ensureDefaultCategories()
    }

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
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Budget,
                        onClick = { onNavigate(Screen.Budget) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Budget") }
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Analytics,
                        onClick = { onNavigate(Screen.Analytics) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Insights") }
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
                Screen.Calendar -> CalendarScreen(repository) { date ->
                    onNavigate(Screen.QuickAdd(date = date, returnToCalendar = true))
                }
                Screen.History -> HistoryScreen(repository, snackbarHostState, onDataChanged)
                Screen.Budget -> BudgetScreen(repository, snackbarHostState, onDataChanged)
                Screen.Analytics -> AnalyticsScreen(repository, onNavigate)
                is Screen.QuickAdd -> QuickAddScreen(
                    repository = repository,
                    initialBill = screen.bill,
                    initialCustom = screen.custom,
                    initialDate = screen.date,
                    onDataChanged = onDataChanged,
                    onSaved = { id, amount ->
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Saved · ${Formatters.formatDzd(amount)} DZD",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                repository.deleteTransaction(id)
                                onDataChanged()
                            }
                        }
                    },
                    onDone = { onNavigate(if (screen.returnToCalendar) Screen.Calendar else Screen.Today) }
                )
            }
        }
    }
}
