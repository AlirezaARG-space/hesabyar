package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.Flow

/**
 * Per-account, per-month budgets. A missing row means "no limit for that account and month";
 * the upcoming month is deliberately empty until the user plans it.
 */
interface AccountBudgetRepository {

    fun observeAll(): Flow<List<AccountBudget>>

    fun observeMonth(month: JalaliDate): Flow<List<AccountBudget>>

    suspend fun getMonth(month: JalaliDate): List<AccountBudget>

    /** Null or zero clears the limit for that account and month. */
    suspend fun setBudget(accountId: Long, month: JalaliDate, budgetRials: Long?)

    suspend fun hasBudget(month: JalaliDate): Boolean

    suspend fun insertAll(budgets: List<AccountBudget>)

    suspend fun count(): Int
}
