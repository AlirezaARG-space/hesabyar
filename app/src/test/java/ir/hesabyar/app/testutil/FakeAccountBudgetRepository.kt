package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.repository.AccountBudgetRepository
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAccountBudgetRepository(
    initial: List<AccountBudget> = emptyList(),
) : AccountBudgetRepository {

    private val state = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<AccountBudget>> = state

    override fun observeMonth(month: JalaliDate): Flow<List<AccountBudget>> =
        state.map { list -> list.filter { it.isFor(month) } }

    override suspend fun getMonth(month: JalaliDate): List<AccountBudget> =
        state.value.filter { it.isFor(month) }

    override suspend fun setBudget(accountId: Long, month: JalaliDate, budgetRials: Long?) {
        val amount = budgetRials?.takeIf { it > 0L }
        state.update { list ->
            val withoutRow = list.filterNot { it.accountId == accountId && it.isFor(month) }
            if (amount == null) {
                withoutRow
            } else {
                withoutRow + AccountBudget(
                    accountId = accountId,
                    year = month.year,
                    month = month.month,
                    budgetRials = amount,
                )
            }
        }
    }

    override suspend fun hasBudget(month: JalaliDate): Boolean =
        state.value.any { it.isFor(month) }

    override suspend fun insertAll(budgets: List<AccountBudget>) {
        state.update { it + budgets }
    }

    override suspend fun count(): Int = state.value.size
}
