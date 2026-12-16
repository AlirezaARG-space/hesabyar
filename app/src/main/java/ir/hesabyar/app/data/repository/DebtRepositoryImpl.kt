package ir.hesabyar.app.data.repository

import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.repository.DebtRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebtRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val debtDao: DebtDao,
    private val transactionDao: TransactionDao,
) : DebtRepository {

    override fun observeAll(): Flow<List<Debt>> =
        debtDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<Debt> =
        debtDao.getAll().map { it.toDomain() }

    override suspend fun upsert(debt: Debt): Long =
        debtDao.upsert(debt.toEntity())

    override suspend fun getById(id: Long): Debt? =
        if (id <= 0L) null else debtDao.getById(id)?.toDomain()

    override suspend fun deleteById(id: Long) {
        if (id <= 0L) return
        // Expense rows stay in the ledger; only their link to the removed debt is cleared.
        database.withTransaction {
            transactionDao.clearDebtLinks(id)
            debtDao.deleteById(id)
        }
    }

    override suspend fun addPayment(id: Long, deltaRials: Long) {
        if (id <= 0L || deltaRials <= 0L) return
        debtDao.addPayment(id, deltaRials)
    }

    override suspend fun replaceAll(debts: List<Debt>) {
        database.withTransaction {
            transactionDao.clearAllDebtLinks()
            debtDao.deleteAll()
            debtDao.insertAll(debts.map { it.toEntity() })
        }
    }
}
