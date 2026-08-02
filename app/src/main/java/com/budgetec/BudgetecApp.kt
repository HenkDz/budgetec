package com.budgetec

import android.app.Application
import com.budgetec.data.AppContainer

class BudgetecApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
    }
}
