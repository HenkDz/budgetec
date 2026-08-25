package com.budgetec.data

import android.content.Context
import androidx.room.Room

object AppContainer {
    private lateinit var appContext: Context
    private val db: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "budgetec.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    val repository: AppRepository by lazy {
        AppRepository(db.transactionDao(), db.budgetDao(), db.categoryDao())
    }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun get(context: Context): AppRepository {
        if (!::appContext.isInitialized) init(context)
        return repository
    }
}
