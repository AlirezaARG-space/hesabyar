package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

interface SavingsGoalRepository {
    fun observeAll(): Flow<List<SavingsGoal>>
    suspend fun upsert(goal: SavingsGoal): Long
    suspend fun delete(goal: SavingsGoal)
    suspend fun deleteById(id: Long)
    suspend fun addContribution(id: Long, deltaRials: Long)
}
