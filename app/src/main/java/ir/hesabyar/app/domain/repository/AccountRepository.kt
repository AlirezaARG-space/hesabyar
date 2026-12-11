package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Account
import kotlinx.coroutines.flow.Flow

interface AccountRepository {
    fun observeAccounts(): Flow<List<Account>>
    fun observeAccount(id: Long): Flow<Account?>
    suspend fun getAccount(id: Long): Account?
    suspend fun getAccounts(): List<Account>
    suspend fun countAccounts(): Int

    /** Sets the account balance directly (used when applying a bank-reported balance). */
    suspend fun setBalance(accountId: Long, balanceRials: Long)

    /** Null or zero clears the whole-account monthly spending limit. */
    suspend fun setMonthlyBudget(accountId: Long, budgetRials: Long?)

    /** Free-form badge for the budget page; null or blank clears it. */
    suspend fun setBudgetTag(accountId: Long, tag: String?)

    /** @throws ir.hesabyar.app.domain.error.AccountLimitReachedException */
    suspend fun addAccount(account: Account): Long
    suspend fun updateAccount(account: Account)
    suspend fun deleteAccount(account: Account)
}
