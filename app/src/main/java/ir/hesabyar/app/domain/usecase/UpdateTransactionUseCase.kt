package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.error.TransactionValidationException
import ir.hesabyar.app.domain.ledger.BalanceDeltas
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Edits a manual transaction. The repository reverts the old balance delta and applies the
 * new one atomically, so changing the account, type or amount cannot leave a half-applied
 * balance behind.
 */
@Singleton
class UpdateTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(transactionId: Long, draft: TransactionDraft) {
        val existing = transactionRepository.getById(transactionId)
            ?: throw TransactionValidationException("تراکنش پیدا نشد.")
        val resolved = resolveDraft(draft, accountRepository, categoryRepository)
        val updated = existing.copy(
            accountId = resolved.accountId,
            targetAccountId = resolved.targetAccountId,
            type = draft.type,
            amountRials = draft.amountRials,
            categoryId = resolved.categoryId,
            timestamp = draft.timestamp,
            description = resolved.description,
            paymentMethodId = if (draft.type == ir.hesabyar.app.domain.model.TransactionType.INTERNAL_TRANSFER) {
                null
            } else {
                draft.paymentMethodId
            },
            attachmentUri = draft.attachmentUri?.takeIf { it.isNotBlank() },
        )
        // Revert the old balance deltas and apply the new ones; an edit that lowers an account
        // balance must respect that account's type and overdraft ceiling.
        val oldByAccount = BalanceDeltas.forTransaction(existing)
            .groupBy { it.accountId }
            .mapValues { (_, deltas) -> deltas.sumOf { it.deltaRials } }
        val newByAccount = BalanceDeltas.forTransaction(updated)
            .groupBy { it.accountId }
            .mapValues { (_, deltas) -> deltas.sumOf { it.deltaRials } }
        for (accountId in oldByAccount.keys + newByAccount.keys) {
            val oldDelta = oldByAccount[accountId] ?: 0L
            val newDelta = newByAccount[accountId] ?: 0L
            if (newDelta >= oldDelta) continue
            val account = accountRepository.getAccount(accountId)
                ?: throw TransactionValidationException("حساب انتخاب‌شده پیدا نشد.")
            val projected = account.balanceRials - oldDelta + newDelta
            OverdraftPolicy.violationMessage(account, projected)?.let { message ->
                throw TransactionValidationException(message)
            }
        }
        transactionRepository.update(updated)
    }
}
