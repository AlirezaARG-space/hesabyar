package ir.hesabyar.app.testutil

import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAccountDao : AccountDao {

    private val state = MutableStateFlow<List<AccountEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<AccountEntity>> = state.map { list ->
        list.sortedWith(compareByDescending<AccountEntity> { it.isActive }.thenBy { it.id })
    }

    override fun observeById(id: Long): Flow<AccountEntity?> =
        state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): AccountEntity? =
        state.value.firstOrNull { it.id == id }

    override suspend fun getAll(): List<AccountEntity> = state.value

    override suspend fun count(): Int = state.value.size

    override suspend fun setBalance(accountId: Long, balanceRials: Long) {
        state.update { list ->
            list.map { if (it.id == accountId) it.copy(balanceRials = balanceRials) else it }
        }
    }

    override suspend fun setMonthlyBudget(accountId: Long, budgetRials: Long?) {
        state.update { list ->
            list.map {
                if (it.id == accountId) it.copy(monthlyBudgetRials = budgetRials) else it
            }
        }
    }

    override suspend fun setBudgetTag(accountId: Long, tag: String?) {
        state.update { list ->
            list.map { if (it.id == accountId) it.copy(budgetTag = tag) else it }
        }
    }

    override suspend fun insert(account: AccountEntity): Long {
        val stored = account.copy(id = nextId++)
        state.update { it + stored }
        return stored.id
    }

    override suspend fun insertAll(accounts: List<AccountEntity>) {
        accounts.forEach { account ->
            val id = if (account.id != 0L) {
                nextId = maxOf(nextId, account.id + 1)
                account.id
            } else {
                nextId++
            }
            state.update { it + account.copy(id = id) }
        }
    }

    override suspend fun update(account: AccountEntity) {
        state.update { list -> list.map { if (it.id == account.id) account else it } }
    }

    override suspend fun delete(account: AccountEntity) {
        state.update { list -> list.filterNot { it.id == account.id } }
    }

    override suspend fun deleteAll() {
        state.value = emptyList()
    }

    override suspend fun adjustBalance(accountId: Long, deltaRials: Long) {
        state.update { list ->
            list.map {
                if (it.id == accountId) it.copy(balanceRials = it.balanceRials + deltaRials) else it
            }
        }
    }
}
