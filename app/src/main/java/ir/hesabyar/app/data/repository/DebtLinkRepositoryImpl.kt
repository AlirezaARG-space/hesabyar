package ir.hesabyar.app.data.repository

import androidx.room.withTransaction
import ir.hesabyar.app.data.local.AppDatabase
import ir.hesabyar.app.data.local.dao.DebtDao
import ir.hesabyar.app.data.local.dao.TransactionDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.domain.debt.DebtSmsMatcher
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.DebtLinkRepository
import ir.hesabyar.app.domain.repository.DebtLinkResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebtLinkRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionDao: TransactionDao,
    private val debtDao: DebtDao,
) : DebtLinkRepository {

    override suspend fun link(transactionId: Long, debtId: Long): DebtLinkResult =
        database.withTransaction {
            val transaction = transactionDao.getById(transactionId)
                ?: return@withTransaction DebtLinkResult.Failed("تراکنش پیدا نشد.")
            if (transaction.type != TransactionType.EXPENSE) {
                return@withTransaction DebtLinkResult.Failed("فقط هزینه‌ها را می‌توان به بدهی وصل کرد.")
            }
            if (transaction.debtId != null) {
                return@withTransaction DebtLinkResult.Failed("این تراکنش قبلاً به یک بدهی وصل شده است.")
            }
            val debt = debtDao.getById(debtId)
                ?: return@withTransaction DebtLinkResult.Failed("بدهی پیدا نشد.")
            val remaining = (debt.totalAmountRials - debt.paidAmountRials).coerceAtLeast(0L)
            if (remaining <= 0L) {
                return@withTransaction DebtLinkResult.Failed("این بدهی تسویه شده است.")
            }
            val applied = minOf(transaction.amountRials, remaining)
            if (applied <= 0L) {
                return@withTransaction DebtLinkResult.Failed("مبلغ تراکنش معتبر نیست.")
            }
            debtDao.addPayment(debtId, applied)
            transactionDao.setDebtLink(transactionId, debtId, applied)
            DebtLinkResult.Linked(debtId = debtId, appliedRials = applied)
        }

    override suspend fun unlink(transactionId: Long): DebtLinkResult =
        database.withTransaction {
            val transaction = transactionDao.getById(transactionId)
                ?: return@withTransaction DebtLinkResult.Failed("تراکنش پیدا نشد.")
            val debtId = transaction.debtId
                ?: return@withTransaction DebtLinkResult.Failed("این تراکنش به بدهی‌ای وصل نیست.")
            val applied = transaction.debtAppliedRials ?: 0L
            if (applied > 0L) debtDao.subtractPayment(debtId, applied)
            transactionDao.setDebtLink(transactionId, null, null)
            DebtLinkResult.Unlinked(debtId = debtId, releasedRials = applied)
        }

    override suspend fun autoLinkSms(
        transactionId: Long,
        accountId: Long,
        smsBody: String,
        transactionType: TransactionType,
    ): Long? {
        if (transactionType != TransactionType.EXPENSE || transactionId <= 0L) return null
        if (!DebtSmsMatcher.looksLikeLoanPayment(smsBody)) return null
        return runCatching {
            database.withTransaction {
                val transaction = transactionDao.getById(transactionId)
                    ?: return@withTransaction null
                if (transaction.debtId != null) return@withTransaction null
                val debts = debtDao.getAll().map { it.toDomain() }
                val target = DebtSmsMatcher.pickAutoLinkDebt(debts, accountId)
                    ?: return@withTransaction null
                val remaining = (target.totalAmountRials - target.paidAmountRials).coerceAtLeast(0L)
                val applied = minOf(transaction.amountRials, remaining)
                if (applied <= 0L) return@withTransaction null
                debtDao.addPayment(target.id, applied)
                transactionDao.setDebtLink(transactionId, target.id, applied)
                target.id
            }
        }.getOrNull()
    }
}
