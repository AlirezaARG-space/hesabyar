package ir.hesabyar.app.data.repository

import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.ReconciliationDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReconciliationRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val reconciliationDao: ReconciliationDao,
    private val accountDao: AccountDao,
) : ReconciliationRepository {

    override fun observePending(): Flow<List<Reconciliation>> =
        reconciliationDao.observePending().map { rows -> rows.map { it.toDomain() } }

    override fun observePendingCount(): Flow<Int> = reconciliationDao.observePendingCount()

    override suspend fun add(reconciliation: Reconciliation): Long =
        reconciliationDao.insert(reconciliation.copy(id = 0L).toEntity())

    /**
     * Explicit user action: adopt the bank-reported balance and close the review item.
     * This is the only place an SMS may change a balance outside the transaction delta.
     */
    override suspend fun apply(id: Long) {
        database.withTransaction {
            val item = reconciliationDao.getById(id) ?: return@withTransaction
            if (item.resolvedAt != null) return@withTransaction
            accountDao.setBalance(item.accountId, item.parsedBalanceRials)
            reconciliationDao.resolve(
                id = id,
                resolvedAt = System.currentTimeMillis(),
                resolution = RESOLUTION_APPLIED,
            )
        }
    }

    override suspend fun dismiss(id: Long) {
        reconciliationDao.resolve(
            id = id,
            resolvedAt = System.currentTimeMillis(),
            resolution = RESOLUTION_DISMISSED,
        )
    }

    private companion object {
        const val RESOLUTION_APPLIED = "APPLIED"
        const val RESOLUTION_DISMISSED = "DISMISSED"
    }
}
