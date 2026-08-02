package com.budgetec.data

import androidx.room.Entity
import androidx.room.PrimaryKey

const val TYPE_PURCHASE = "PURCHASE"
const val TYPE_CASHOUT = "CASHOUT"

val CATEGORIES = listOf("Food", "Transport", "Home", "Phone", "Health", "Other")

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Int,
    val category: String?,
    val note: String?,
    val createdAt: Long
)

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val yearMonth: String,
    val amount: Int,
    val updatedAt: Long
)
