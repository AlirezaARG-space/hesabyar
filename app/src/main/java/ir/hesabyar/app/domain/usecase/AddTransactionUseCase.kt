package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.error.TransactionValidationException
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
    /** Optional modular payment/receipt method (only for income/expense). */
    val paymentMethodId: Long? = null,
    /** Optional receipt photo content URI in `Pictures/HesabYar/` (v13). */
    val attachmentUri: String? = null,
)

@Singleton
class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(draft: TransactionDraft): Long {
        val resolved = resolveDraft(draft, accountRepository, categoryRepository)
        val source = accountRepository.getAccount(resolved.accountId)
            ?: throw TransactionValidationException("حساب انتخاب‌شده پیدا نشد.")
        // Only a جاری account may go negative (within its agreed ceiling); کوتاه‌مدت and
        // قرض‌الحسنه accounts must keep a non-negative balance.
        if (draft.type != TransactionType.INCOME) {
            OverdraftPolicy.violationMessage(source, source.balanceRials - draft.amountRials)?.let { message ->
                throw TransactionValidationException(message)
            }
        }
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
                paymentMethodId = if (draft.type == TransactionType.INTERNAL_TRANSFER) {
                    null
                } else {
                    draft.paymentMethodId
                },
                attachmentUri = draft.attachmentUri?.takeIf { it.isNotBlank() },
            ),
        )
    }
}
