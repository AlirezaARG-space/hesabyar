package ir.hesabyar.app.domain.usecase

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
)

@Singleton
class AddTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(draft: TransactionDraft): Long {
        if (draft.type == TransactionType.INTERNAL_TRANSFER) {
            throw TransactionValidationException("انتقال بین حساب‌ها در فاز بعدی فعال می‌شود.")
        }
        if (draft.amountRials <= 0L) {
            throw TransactionValidationException("مبلغ تراکنش باید بیشتر از صفر باشد.")
        }
        val account = accountRepository.getAccount(draft.accountId)
            ?: throw TransactionValidationException("حساب انتخاب‌شده پیدا نشد.")
        if (!account.isActive) {
            throw TransactionValidationException("این حساب غیرفعال است.")
        }

        val category = draft.categoryId?.let { categoryRepository.getById(it) }
        if (draft.categoryId != null && category == null) {
            throw TransactionValidationException("دسته‌بندی انتخاب‌شده پیدا نشد.")
        }
        if (category != null && category.type != draft.type) {
            throw TransactionValidationException("دسته‌بندی با نوع تراکنش هم‌خوانی ندارد.")
        }

        return transactionRepository.add(
            Transaction(
                accountId = draft.accountId,
                type = draft.type,
                amountRials = draft.amountRials,
                categoryId = draft.categoryId,
                timestamp = draft.timestamp,
                description = draft.description?.trim()?.ifEmpty { null },
                isManual = true,
            ),
        )
    }
}
