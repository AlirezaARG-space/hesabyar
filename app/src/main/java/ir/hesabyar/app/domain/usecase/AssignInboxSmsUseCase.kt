package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AssignInboxResult {
    data class Inserted(val transactionId: Long, val reconciliationQueued: Boolean) :
        AssignInboxResult
    data object Duplicate : AssignInboxResult
    data object Missing : AssignInboxResult
}

/**
 * Assigns a queued, unassigned SMS to an account chosen explicitly by the user.
 */
@Singleton
class AssignInboxSmsUseCase @Inject constructor(
    private val smsInboxRepository: SmsInboxRepository,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val reconciliationRepository: ReconciliationRepository,
) {

    suspend operator fun invoke(inboxId: Long, accountId: Long): AssignInboxResult {
        val queued = smsInboxRepository.get(inboxId) ?: return AssignInboxResult.Missing
        val account = accountRepository.getAccount(accountId) ?: return AssignInboxResult.Missing

        val transactionId = transactionRepository.add(
            Transaction(
                accountId = account.id,
                type = queued.type,
                amountRials = queued.amountRials,
                timestamp = queued.timestamp,
                description = queued.bankName?.let { "تراکنش پیامکی — $it" } ?: "تراکنش پیامکی",
                rawSmsHash = queued.hash,
                isManual = false,
                balanceAfterRials = queued.balanceRials,
            ),
        )

        if (transactionId == -1L) {
            // The same SMS was already imported elsewhere; clear the queue item.
            smsInboxRepository.delete(queued.id)
            return AssignInboxResult.Duplicate
        }

        // Always trust the reported `مانده` (including negative balances) with a resolved audit.
        var reconciliationQueued = false
        val reportedBalance = queued.balanceRials
        if (reportedBalance != null) {
            val updated = accountRepository.getAccount(account.id)
            if (updated != null && updated.balanceRials != reportedBalance) {
                accountRepository.setBalance(account.id, reportedBalance)
                reconciliationRepository.add(
                    Reconciliation(
                        accountId = account.id,
                        transactionId = transactionId,
                        parsedBalanceRials = reportedBalance,
                        currentBalanceRials = updated.balanceRials,
                        observedAt = System.currentTimeMillis(),
                        resolvedAt = System.currentTimeMillis(),
                        resolution = "AUTO_APPLIED",
                    ),
                )
            }
        }

        smsInboxRepository.delete(queued.id)
        return AssignInboxResult.Inserted(transactionId, reconciliationQueued)
    }
}
