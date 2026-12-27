package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Budgets
import com.desarrollodroide.adventurelog.core.database.Expenses
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Monetary values ([totalAmountMinor]) are integer minor units of [currency]. */
data class LocalBudgetRecord(
    val id: String,
    val collectionId: String,
    val totalAmountMinor: Long,
    val currency: String,
    val notes: String? = null,
    val updatedAt: Long,
)

/** Monetary values ([amountMinor]) are integer minor units of [currency]. */
data class LocalExpenseRecord(
    val id: String,
    val budgetId: String,
    val collectionId: String,
    val category: String,
    val title: String,
    val amountMinor: Long,
    val currency: String,
    val spentAt: Long,
    val notes: String? = null,
)

data class LocalCategorySpend(
    val category: String,
    val totalSpentMinor: Long,
)

data class LocalCollectionSpendSummary(
    val collectionId: String,
    val totalBudgetMinor: Long,
    val totalSpentMinor: Long,
    val remainingMinor: Long,
    val isOverBudget: Boolean,
    val byCategory: List<LocalCategorySpend>,
)

private fun Budgets.toRecord(): LocalBudgetRecord = LocalBudgetRecord(
    id = id,
    collectionId = collection_id,
    totalAmountMinor = total_amount,
    currency = currency,
    notes = notes,
    updatedAt = updated_at,
)

private fun LocalBudgetRecord.toEntity(): Budgets = Budgets(
    id = id,
    collection_id = collectionId,
    total_amount = totalAmountMinor,
    currency = currency,
    notes = notes,
    updated_at = updatedAt,
)

private fun Expenses.toRecord(): LocalExpenseRecord = LocalExpenseRecord(
    id = id,
    budgetId = budget_id,
    collectionId = collection_id,
    category = category,
    title = title,
    amountMinor = amount,
    currency = currency,
    spentAt = spent_at,
    notes = notes,
)

private fun LocalExpenseRecord.toEntity(): Expenses = Expenses(
    id = id,
    budget_id = budgetId,
    collection_id = collectionId,
    category = category,
    title = title,
    amount = amountMinor,
    currency = currency,
    spent_at = spentAt,
    notes = notes,
)

class LocalFinanceRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.financeQueries

    fun observeBudgets(collectionId: String): Flow<List<LocalBudgetRecord>> =
        queries.listBudgets(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Budgets::toRecord) }

    suspend fun listBudgets(collectionId: String): List<LocalBudgetRecord> =
        withContext(ioDispatcher) {
            queries.listBudgets(collectionId).executeAsList().map(Budgets::toRecord)
        }

    suspend fun getBudget(id: String): LocalBudgetRecord? = withContext(ioDispatcher) {
        queries.selectBudget(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createBudget(record: LocalBudgetRecord): LocalBudgetRecord =
        withContext(ioDispatcher) {
            queries.insertBudget(record.toEntity())
            record
        }

    suspend fun updateBudget(record: LocalBudgetRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectBudget(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateBudget(
                    collection_id = record.collectionId,
                    total_amount = record.totalAmountMinor,
                    currency = record.currency,
                    notes = record.notes,
                    updated_at = record.updatedAt,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteBudget(id: String) = withContext(ioDispatcher) {
        queries.deleteBudget(id)
    }

    fun observeExpenses(collectionId: String): Flow<List<LocalExpenseRecord>> =
        queries.listExpenses(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Expenses::toRecord) }

    suspend fun listExpenses(collectionId: String): List<LocalExpenseRecord> =
        withContext(ioDispatcher) {
            queries.listExpenses(collectionId).executeAsList().map(Expenses::toRecord)
        }

    suspend fun listExpensesForBudget(
        budgetId: String,
        collectionId: String,
    ): List<LocalExpenseRecord> = withContext(ioDispatcher) {
        queries.listExpensesForBudget(budgetId, collectionId).executeAsList().map(Expenses::toRecord)
    }

    suspend fun getExpense(id: String): LocalExpenseRecord? = withContext(ioDispatcher) {
        queries.selectExpense(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createExpense(record: LocalExpenseRecord): LocalExpenseRecord =
        withContext(ioDispatcher) {
            queries.insertExpense(record.toEntity())
            record
        }

    suspend fun updateExpense(record: LocalExpenseRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectExpense(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateExpense(
                    budget_id = record.budgetId,
                    collection_id = record.collectionId,
                    category = record.category,
                    title = record.title,
                    amount = record.amountMinor,
                    currency = record.currency,
                    spent_at = record.spentAt,
                    notes = record.notes,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteExpense(id: String) = withContext(ioDispatcher) {
        queries.deleteExpense(id)
    }

    suspend fun getTotalSpentForCollection(collectionId: String): Long =
        withContext(ioDispatcher) {
            queries.sumExpensesForCollection(collectionId).executeAsOne()
        }

    suspend fun getTotalSpentForBudget(budgetId: String, collectionId: String): Long =
        withContext(ioDispatcher) {
            queries.sumExpensesForBudget(budgetId, collectionId).executeAsOne()
        }

    suspend fun getCollectionSpendSummary(collectionId: String): LocalCollectionSpendSummary =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                val budgets = queries.listBudgets(collectionId).executeAsList()
                val totalBudget = budgets.sumOf(Budgets::total_amount)
                val totalSpent = queries.sumExpensesForCollection(collectionId).executeAsOne()
                val byCategory = queries.sumExpensesByCategoryForCollection(collectionId)
                    .executeAsList()
                    .map { row ->
                        LocalCategorySpend(
                            category = row.category,
                            totalSpentMinor = row.total_spent,
                        )
                    }
                val remaining = totalBudget - totalSpent
                LocalCollectionSpendSummary(
                    collectionId = collectionId,
                    totalBudgetMinor = totalBudget,
                    totalSpentMinor = totalSpent,
                    remainingMinor = remaining,
                    isOverBudget = totalSpent > totalBudget,
                    byCategory = byCategory,
                )
            }
        }
}
