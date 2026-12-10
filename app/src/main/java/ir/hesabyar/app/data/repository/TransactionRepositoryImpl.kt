package ir.hesabyar.app.data.repository

import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.ledger.BalanceDeltas
import ir.hesabyar.app.domain.model.Transaction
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

    override fun observeById(id: Long): Flow<Transaction?> =
        transactionDao.observeByIdDetailed(id).map { row -> row?.toDomain() }

    override suspend fun getById(id: Long): Transaction? = transactionDao.getById(id)?.toDomain()

    override suspend fun getAll(): List<Transaction> =
        transactionDao.getAll().map { it.toDomain() }

    override suspend fun getAllDetailed(): List<Transaction> =
        transactionDao.getAllDetailed().map { it.toDomain() }

    override suspend fun add(transaction: Transaction): Long = database.withTransaction {
        val id = transactionDao.insert(transaction.copy(id = 0L).toEntity())
        if (id == -1L) {
            // Deduplicated by unique rawSmsHash: no balance change.
            return@withTransaction -1L
        }
        applyBalanceDelta(transaction, forward = true)
        id
    }

    override suspend fun update(transaction: Transaction) {
        database.withTransaction {
            val previous = transactionDao.getById(transaction.id)?.toDomain()
                ?: throw IllegalArgumentException("تراکنش پیدا نشد.")
            // Revert the old row first so changing account, type or target stays balanced.
            transactionDao.deleteById(previous.id)
            applyBalanceDelta(previous, forward = false)

            transactionDao.insert(
                transaction.copy(
                    id = previous.id,
                    // The SMS hash is the dedupe key and must survive an edit.
                    rawSmsHash = previous.rawSmsHash,
                    isManual = previous.isManual,
                ).toEntity(),
            )
            applyBalanceDelta(transaction, forward = true)
        }
    }

    override suspend fun delete(transaction: Transaction) {
        database.withTransaction {
            val deleted = transactionDao.deleteById(transaction.id)
            if (deleted > 0) {
                applyBalanceDelta(transaction, forward = false)
            }
        }
    }

    override suspend fun setBalanceAfterForHash(hash: String, balanceRials: Long): Int =
        transactionDao.setBalanceAfter(hash, balanceRials)

    private suspend fun applyBalanceDelta(transaction: Transaction, forward: Boolean) {
        val sign = if (forward) 1L else -1L
        BalanceDeltas.forTransaction(transaction).forEach { delta ->
            accountDao.adjustBalance(delta.accountId, delta.deltaRials * sign)
        }
    }

    override suspend fun count(): Int = transactionDao.count()
}
