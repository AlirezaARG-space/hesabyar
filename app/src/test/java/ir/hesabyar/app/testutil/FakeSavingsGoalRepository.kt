package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSavingsGoalRepository(
    initial: List<SavingsGoal> = emptyList(),
) : SavingsGoalRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<SavingsGoal>> = state

    override suspend fun upsert(goal: SavingsGoal): Long {
        val id = if (goal.id == 0L) nextId++ else goal.id
        val stored = goal.copy(id = id)
        state.update { list ->
            if (list.any { it.id == id }) {
                list.map { if (it.id == id) stored else it }
            } else {
                list + stored
            }
        }
        return id
    }

    override suspend fun delete(goal: SavingsGoal) {
        state.update { list -> list.filterNot { it.id == goal.id } }
    }

    override suspend fun deleteById(id: Long) {
        state.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun addContribution(id: Long, deltaRials: Long) {
        if (deltaRials <= 0L) return
        state.update { list ->
            list.map { goal ->
                if (goal.id == id) {
                    goal.copy(currentAmountRials = goal.currentAmountRials + deltaRials)
                } else {
                    goal
                }
            }
        }
    }
}
