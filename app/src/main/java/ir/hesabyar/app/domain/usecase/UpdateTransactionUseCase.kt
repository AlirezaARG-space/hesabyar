package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.TransactionValidationException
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
        transactionRepository.update(
            existing.copy(
                accountId = resolved.accountId,
                targetAccountId = resolved.targetAccountId,
                type = draft.type,
                amountRials = draft.amountRials,
                categoryId = resolved.categoryId,
                timestamp = draft.timestamp,
                description = resolved.description,
            ),
        )
    }
}
