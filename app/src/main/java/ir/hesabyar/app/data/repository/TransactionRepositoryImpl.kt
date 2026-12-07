package ir.hesabyar.app.data.repository

import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
) : TransactionRepository {

    override fun observeAll(): Flow<List<Transaction>> =
        transactionDao.observeAllDetailed().map { rows -> rows.map { it.toDomain() } }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        transactionDao.observeRecentDetailed(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeForAccount(accountId: Long): Flow<List<Transaction>> =
        transactionDao.observeForAccount(accountId).map { rows -> rows.map { it.toDomain() } }

    override fun observeBetween(fromTimestamp: Long, toTimestamp: Long): Flow<List<Transaction>> =
        transactionDao.observeBetween(fromTimestamp, toTimestamp)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(transaction: Transaction): Long = database.withTransaction {
        val id = transactionDao.insert(transaction.copy(id = 0L).toEntity())
        if (id == -1L) {
            // Deduplicated by unique rawSmsHash: no balance change.
            return@withTransaction -1L
        }
        applyBalanceDelta(transaction, forward = true)
        id
    }

    override suspend fun delete(transaction: Transaction) {
        database.withTransaction {
            val deleted = transactionDao.deleteById(transaction.id)
            if (deleted > 0) {
                applyBalanceDelta(transaction, forward = false)
            }
        }
    }

    private suspend fun applyBalanceDelta(transaction: Transaction, forward: Boolean) {
        val signedAmount = if (forward) transaction.amountRials else -transaction.amountRials
        when (transaction.type) {
            TransactionType.INCOME ->
                accountDao.adjustBalance(transaction.accountId, signedAmount)
            TransactionType.EXPENSE ->
                accountDao.adjustBalance(transaction.accountId, -signedAmount)
            TransactionType.INTERNAL_TRANSFER -> {
                accountDao.adjustBalance(transaction.accountId, -signedAmount)
                transaction.targetAccountId?.let { targetId ->
                    accountDao.adjustBalance(targetId, signedAmount)
                }
            }
        }
    }

    override suspend fun count(): Int = transactionDao.count()
}
