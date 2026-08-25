package com.budgetec.data

import com.budgetec.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AppRepository(
    private val txDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao
) {
    val allTransactions: Flow<List<Transaction>> = txDao.all()
    val categories: Flow<List<Category>> = categoryDao.all()
    val allBudgets: Flow<List<Budget>> = budgetDao.all()

    fun budgetFor(yearMonth: String): Flow<Budget?> = budgetDao.byMonth(yearMonth)

    fun spentFor(yearMonth: String): Flow<Int> =
        txDao.sumBetween(Formatters.monthStartMillis(yearMonth), Formatters.monthEndMillis(yearMonth))

    suspend fun addTransaction(
        type: String,
        amount: Int,
        category: String?,
        note: String?,
        createdAt: Long = System.currentTimeMillis()
    ): Long =
        txDao.insert(
            Transaction(
                type = type,
                amount = amount,
                category = category,
                note = note?.takeIf { it.isNotBlank() },
                createdAt = createdAt
            )
        )

    suspend fun deleteTransaction(id: Long) {
        txDao.byId(id)?.let { txDao.delete(it) }
    }

    suspend fun restoreTransaction(transaction: Transaction) {
        txDao.insert(transaction)
    }

    suspend fun updateTransaction(id: Long, amount: Int, category: String?, note: String?) {
        txDao.byId(id)?.let {
            txDao.update(
                it.copy(
                    amount = amount,
                    category = category,
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    suspend fun upsertBudget(yearMonth: String, amount: Int) {
        budgetDao.upsert(Budget(yearMonth, amount, System.currentTimeMillis()))
    }

    /** Previous month's budget, or null if none. */
    suspend fun latestBudgetBefore(yearMonth: String): Budget? =
        budgetDao.all().first().firstOrNull { it.yearMonth < yearMonth }

    /** Current month's remaining budget: budget - spent (spent includes cashouts). */
    suspend fun budgetLeftNow(): Int {
        val ym = Formatters.monthKeyOf(System.currentTimeMillis())
        val budget = budgetDao.byMonth(ym).first()?.amount ?: 0
        val spent = txDao.sumBetween(Formatters.monthStartMillis(ym), Formatters.monthEndMillis(ym)).first()
        return budget - spent
    }

    /** All budgets, newest month first (for the Budget screen's past-months list). */
    suspend fun allBudgetsOnce(): List<Budget> = budgetDao.all().first()

    suspend fun ensureDefaultCategories() {
        if (categoryDao.allOnce().isEmpty()) {
            categoryDao.insertAll(CATEGORIES.map { Category(name = it) })
        }
    }

    /** Returns false when the requested category already exists at that level. */
    suspend fun createCategory(name: String, parentId: Long?): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank() || categoryDao.byName(trimmed, parentId) != null) return false
        categoryDao.insert(Category(name = trimmed, parentId = parentId))
        return true
    }
}
