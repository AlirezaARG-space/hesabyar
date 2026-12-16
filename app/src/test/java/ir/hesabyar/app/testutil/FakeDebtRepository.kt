package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.repository.DebtRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeDebtRepository(
    initial: List<Debt> = emptyList(),
) : DebtRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<Debt>> = state

    override suspend fun getAll(): List<Debt> = state.value

    var failNextPayment: Boolean = false

    override suspend fun upsert(debt: Debt): Long {
        val id = if (debt.id == 0L) nextId++ else debt.id
        val stored = debt.copy(id = id)
        state.update { list ->
            if (list.any { it.id == id }) {
                list.map { if (it.id == id) stored else it }
            } else {
                list + stored
            }
        }
        return id
    }

    override suspend fun getById(id: Long): Debt? = state.value.firstOrNull { it.id == id }

    override suspend fun deleteById(id: Long) {
        state.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun addPayment(id: Long, deltaRials: Long) {
        if (deltaRials <= 0L) return
        if (failNextPayment) {
            failNextPayment = false
            throw IllegalStateException("simulated debt update failure")
        }
        state.update { list ->
            list.map { debt ->
                if (debt.id == id) {
                    debt.copy(
                        paidAmountRials = minOf(
                            debt.totalAmountRials,
                            debt.paidAmountRials + deltaRials,
                        ),
                    )
                } else {
                    debt
                }
            }
        }
    }

    override suspend fun replaceAll(debts: List<Debt>) {
        state.value = debts
        nextId = (debts.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    fun debts(): List<Debt> = state.value
}
