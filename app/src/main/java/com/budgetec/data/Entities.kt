package com.budgetec.data

import androidx.room.Entity
import androidx.room.PrimaryKey

const val TYPE_PURCHASE = "PURCHASE"
const val TYPE_CASHOUT = "CASHOUT"

/** Presets kept for migration and as a safe fallback while the category table loads. */
val CATEGORIES = listOf("Food", "Transport", "Home", "Phone", "Health", "Other")

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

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
