package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAccountRepository(
    initial: List<Account> = emptyList(),
) : AccountRepository {

    private val state = MutableStateFlow(initial)
    var addCalls: Int = 0
        private set
    var updateCalls: Int = 0
        private set

    override fun observeAccounts(): Flow<List<Account>> = state

    override fun observeAccount(id: Long): Flow<Account?> =
        state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getAccount(id: Long): Account? =
        state.value.firstOrNull { it.id == id }

    override suspend fun getAccounts(): List<Account> = state.value

    override suspend fun countAccounts(): Int = state.value.size

    override suspend fun setBalance(accountId: Long, balanceRials: Long) {
        state.update { list ->
            list.map { if (it.id == accountId) it.copy(balanceRials = balanceRials) else it }
        }
    }

    override suspend fun setMonthlyBudget(accountId: Long, budgetRials: Long?) {
        state.update { list ->
            list.map {
                if (it.id == accountId) {
                    it.copy(monthlyBudgetRials = budgetRials?.takeIf { budget -> budget > 0L })
                } else {
                    it
                }
            }
        }
    }

    override suspend fun setBudgetTag(accountId: Long, tag: String?) {
        state.update { list ->
            list.map {
                if (it.id == accountId) {
                    it.copy(budgetTag = tag?.trim()?.takeIf { value -> value.isNotEmpty() })
                } else {
                    it
                }
            }
        }
    }

    override suspend fun addAccount(account: Account): Long {
        addCalls++
        val id = (state.value.maxOfOrNull { it.id } ?: 0L) + 1L
        state.update { it + account.copy(id = id) }
        return id
    }

    override suspend fun updateAccount(account: Account) {
        updateCalls++
        state.update { list -> list.map { if (it.id == account.id) account else it } }
    }

    override suspend fun deleteAccount(account: Account) {
        state.update { list -> list.filterNot { it.id == account.id } }
    }

    fun stored(): List<Account> = state.value
}
