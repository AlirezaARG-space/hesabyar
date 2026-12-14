package ir.hesabyar.app.data.repository

import android.util.Log
import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.data.notification.BudgetThresholdNotifier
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
    private val budgetThresholdNotifier: BudgetThresholdNotifier,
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

    override suspend fun add(transaction: Transaction): Long {
        val id = database.withTransaction {
            val id = transactionDao.insert(transaction.copy(id = 0L).toEntity())
            if (id == -1L) {
                // Deduplicated by unique rawSmsHash: no balance change.
                return@withTransaction -1L
            }
            applyBalanceDelta(transaction, forward = true)
            id
        }
        if (id != -1L) {
            checkBudgetThresholds(transaction = transaction, previous = null)
        }
        return id
    }

    override suspend fun update(transaction: Transaction) {
        var previous: Transaction? = null
        database.withTransaction {
            val old = transactionDao.getById(transaction.id)?.toDomain()
                ?: throw IllegalArgumentException("تراکنش پیدا نشد.")
            previous = old
            // Revert the old row first so changing account, type or target stays balanced.
            transactionDao.deleteById(old.id)
            applyBalanceDelta(old, forward = false)

            transactionDao.insert(
                transaction.copy(
                    id = old.id,
                    // The SMS hash is the dedupe key and must survive an edit.
                    rawSmsHash = old.rawSmsHash,
                    isManual = old.isManual,
                ).toEntity(),
            )
            applyBalanceDelta(transaction, forward = true)
        }
        // Only an edit that touched a current-month expense can push a budget over 80% or 100%.
        checkBudgetThresholds(transaction = transaction, previous = previous)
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

    /**
     * Posts the local 80% / 100% budget alert when this write crossed a limit. Alerting must
     * never break a committed transaction, so any failure is logged without amounts and ignored.
     */
    private suspend fun checkBudgetThresholds(transaction: Transaction, previous: Transaction?) {
        runCatching { budgetThresholdNotifier.onTransactionWritten(transaction, previous) }
            .onFailure { Log.w(TAG, "Budget threshold check failed") }
    }

    override suspend fun count(): Int = transactionDao.count()

    private companion object {
        const val TAG = "TransactionRepository"
    }
}
