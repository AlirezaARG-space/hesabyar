package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.SavingsGoalDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavingsGoalRepositoryImpl @Inject constructor(
    private val savingsGoalDao: SavingsGoalDao,
) : SavingsGoalRepository {

    override fun observeAll(): Flow<List<SavingsGoal>> =
        savingsGoalDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun upsert(goal: SavingsGoal): Long =
        savingsGoalDao.upsert(goal.toEntity())

    override suspend fun delete(goal: SavingsGoal) {
        savingsGoalDao.delete(goal.toEntity())
    }

    override suspend fun deleteById(id: Long) {
        savingsGoalDao.deleteById(id)
    }

    override suspend fun addContribution(id: Long, deltaRials: Long) {
        savingsGoalDao.addToCurrent(id, deltaRials)
    }
}
