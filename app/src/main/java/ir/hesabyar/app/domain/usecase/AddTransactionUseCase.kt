package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton

data class TransactionDraft(
    val accountId: Long,
    val type: TransactionType,
    val amountRials: Long,
    val categoryId: Long?,
    val timestamp: Long,
    val description: String? = null,
    /** Destination account, only for [TransactionType.INTERNAL_TRANSFER]. */
    val targetAccountId: Long? = null,
)

@Singleton
class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(draft: TransactionDraft): Long {
        val resolved = resolveDraft(draft, accountRepository, categoryRepository)
        return transactionRepository.add(
            Transaction(
                accountId = resolved.accountId,
                targetAccountId = resolved.targetAccountId,
                type = draft.type,
                amountRials = draft.amountRials,
                categoryId = resolved.categoryId,
                timestamp = draft.timestamp,
                description = resolved.description,
                isManual = true,
            ),
        )
    }
}
