package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.TransactionValidationException
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.CategoryRepository
import ir.hesabyar.app.util.JalaliDate

/**
 * Validates a manual draft and resolves the account/category links.
 *
 * Shared by [AddTransactionUseCase] and [UpdateTransactionUseCase] so a transfer is checked
 * exactly the same way on both paths.
 */
internal data class ResolvedDraft(
    val accountId: Long,
    val targetAccountId: Long?,
    val categoryId: Long?,
    val description: String?,
)

internal suspend fun resolveDraft(
    draft: TransactionDraft,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
): ResolvedDraft {
    if (draft.amountRials <= 0L) {
        throw TransactionValidationException("مبلغ تراکنش باید بزرگ‌تر از صفر باشد.")
    }
    // Manual entries may be dated today or earlier, never in the future.
    if (JalaliDate.fromEpochMillis(draft.timestamp) > JalaliDate.today()) {
        throw TransactionValidationException("تاریخ تراکنش نمی‌تواند بعد از امروز باشد.")
    }
    val account = accountRepository.getAccount(draft.accountId)
        ?: throw TransactionValidationException("حساب انتخاب‌شده پیدا نشد.")
    if (!account.isActive) {
        throw TransactionValidationException("این حساب غیرفعال است.")
    }

    if (draft.type == TransactionType.INTERNAL_TRANSFER) {
        val targetId = draft.targetAccountId
            ?: throw TransactionValidationException("حساب مقصد را انتخاب کنید.")
        if (targetId == draft.accountId) {
            throw TransactionValidationException("حساب مبدأ و مقصد باید متفاوت باشند.")
        }
        val target = accountRepository.getAccount(targetId)
            ?: throw TransactionValidationException("حساب مقصد پیدا نشد.")
        if (!target.isActive) {
            throw TransactionValidationException("حساب مقصد غیرفعال است.")
        }
        return ResolvedDraft(
            accountId = draft.accountId,
            targetAccountId = targetId,
            categoryId = null,
            description = draft.description?.trim()?.ifEmpty { null },
        )
    }

    val category = draft.categoryId?.let { categoryRepository.getById(it) }
    if (draft.categoryId != null && category == null) {
        throw TransactionValidationException("دسته‌بندی انتخاب‌شده پیدا نشد.")
    }
    if (category != null && category.type != draft.type) {
        throw TransactionValidationException("دسته‌بندی با نوع تراکنش هماهنگ نیست.")
    }

    return ResolvedDraft(
        accountId = draft.accountId,
        targetAccountId = null,
        categoryId = category?.id,
        description = draft.description?.trim()?.ifEmpty { null },
    )
}
