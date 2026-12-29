package ir.hesabyar.app.data.repository

import android.util.Log
import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.AccountDao
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.data.notification.BudgetThresholdNotifier
import ir.hesabyar.app.domain.ledger.BalanceDeltas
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
    private val debtDao: DebtDao,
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
            val id = transactionDao.insert(
                // New rows never start linked to a debt; linking happens explicitly afterwards.
                transaction.copy(id = 0L, debtId = null, debtAppliedRials = null).toEntity(),
            )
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

            // Keep a debt link in step with the edit: a non-expense or deleted debt releases it;
            // an unchanged amount keeps it; a changed amount moves the applied part accordingly.
            val oldDebtId = old.debtId
            val oldApplied = old.debtAppliedRials ?: 0L
            var newDebtId: Long? = null
            var newApplied: Long? = null
            if (oldDebtId != null) {
                when {
                    transaction.type != TransactionType.EXPENSE -> {
                        if (oldApplied > 0L) debtDao.subtractPayment(oldDebtId, oldApplied)
                    }
                    transaction.amountRials == old.amountRials -> {
                        newDebtId = oldDebtId
                        newApplied = old.debtAppliedRials
                    }
                    else -> {
                        if (oldApplied > 0L) debtDao.subtractPayment(oldDebtId, oldApplied)
                        val debt = debtDao.getById(oldDebtId)
                        if (debt != null) {
                            val remaining = (debt.totalAmountRials - debt.paidAmountRials)
                                .coerceAtLeast(0L)
                            val applied = minOf(transaction.amountRials, remaining)
                            if (applied > 0L) {
                                debtDao.addPayment(oldDebtId, applied)
                                newDebtId = oldDebtId
                                newApplied = applied
                            }
                        }
                    }
                }
            }

            // Revert the old row first so changing account, type or target stays balanced.
            transactionDao.deleteById(old.id)
            applyBalanceDelta(old, forward = false)

            transactionDao.insert(
                transaction.copy(
                    id = old.id,
                    // The SMS hash is the dedupe key and must survive an edit.
                    rawSmsHash = old.rawSmsHash,
                    isManual = old.isManual,
                    debtId = newDebtId,
                    debtAppliedRials = newApplied,
                ).toEntity(),
            )
            applyBalanceDelta(transaction, forward = true)
        }
        // Only an edit that touched a current-month expense can push a budget over 80% or 100%.
        checkBudgetThresholds(transaction = transaction, previous = previous)
    }

    override suspend fun delete(transaction: Transaction) {
        database.withTransaction {
            val stored = transactionDao.getById(transaction.id)?.toDomain() ?: transaction
            val deleted = transactionDao.deleteById(transaction.id)
            if (deleted > 0) {
                // Deleting a linked expense also releases the repayment it added to its debt.
                val debtId = stored.debtId
                val applied = stored.debtAppliedRials ?: 0L
                if (debtId != null && applied > 0L) {
                    debtDao.subtractPayment(debtId, applied)
                }
                applyBalanceDelta(transaction, forward = false)
            }
        }
    }

    override suspend fun setBalanceAfterForHash(hash: String, balanceRials: Long): Int =
        transactionDao.setBalanceAfter(hash, balanceRials)

    override suspend fun setAttachmentUri(transactionId: Long, attachmentUri: String?): Int =
        transactionDao.setAttachmentUri(transactionId, attachmentUri)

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
