package com.budgetec

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.budgetec.data.AppContainer
import com.budgetec.ui.MainScreen
import com.budgetec.ui.Screen
import com.budgetec.ui.theme.BudgetecTheme
import com.budgetec.widget.BudgetecWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var screen by mutableStateOf<Screen>(Screen.Today)
    private val snackbarHostState = SnackbarHostState()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BudgetecTheme {
                MainScreen(
                    screen = screen,
                    onNavigate = { screen = it },
                    repository = AppContainer.get(this),
                    snackbarHostState = snackbarHostState,
                    onDataChanged = {
                        lifecycleScope.launch {
                            val manager = GlanceAppWidgetManager(this@MainActivity)
                            manager.getGlanceIds(BudgetecWidget::class.java).forEach { id ->
                                BudgetecWidget().update(this@MainActivity, id)
                            }
                        }
                    }
                )
            }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val bill = intent.getIntExtra(EXTRA_BILL, -1)
        val custom = intent.getBooleanExtra(EXTRA_CUSTOM, false)
        when {
            bill > 0 -> screen = Screen.QuickAdd(bill = bill)
            custom -> screen = Screen.QuickAdd(custom = true)
        }
    }

    companion object {
        const val EXTRA_BILL = "com.budgetec.extra.BILL"
        const val EXTRA_CUSTOM = "com.budgetec.extra.CUSTOM"
    }
}
