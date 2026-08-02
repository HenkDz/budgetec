package com.budgetec.data

import com.budgetec.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AppRepository(
    private val txDao: TransactionDao,
    private val budgetDao: BudgetDao
) {
    val allTransactions: Flow<List<Transaction>> = txDao.all()

    fun budgetFor(yearMonth: String): Flow<Budget?> = budgetDao.byMonth(yearMonth)

    fun spentFor(yearMonth: String): Flow<Int> =
        txDao.sumBetween(Formatters.monthStartMillis(yearMonth), Formatters.monthEndMillis(yearMonth))

    suspend fun addTransaction(type: String, amount: Int, category: String?, note: String?): Long =
        txDao.insert(
            Transaction(
                type = type,
                amount = amount,
                category = category,
                note = note?.takeIf { it.isNotBlank() },
                createdAt = System.currentTimeMillis()
            )
        )

    suspend fun deleteTransaction(id: Long) {
        txDao.byId(id)?.let { txDao.delete(it) }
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
}
