package ir.hesabyar.app.domain.model

/**
 * A recorded money movement.
 *
 * The optional display fields ([accountName], [categoryName], ...) are populated by
 * repository joins so list screens do not have to issue follow-up queries.
 */
data class Transaction(
    val id: Long = 0L,
    val accountId: Long,
    val targetAccountId: Long? = null,
    val type: TransactionType,
    val amountRials: Long,
    val categoryId: Long? = null,
    val timestamp: Long,
    val description: String? = null,
    val rawSmsHash: String? = null,
    val isManual: Boolean = true,
    /** Bank-reported balance right after this transaction (`مانده`/`موجودی` in the SMS). */
    val balanceAfterRials: Long? = null,
    /**
     * Debt this expense is linked to as a repayment. [debtAppliedRials] is the part of the
     * amount that was added to that debt's paid total (capped at what remained), so unlinking or
     * deleting the transaction can release exactly that amount.
     */
    val debtId: Long? = null,
    val debtAppliedRials: Long? = null,
    /** Content URI of the receipt image saved in `Pictures/HesabYar/` (v13). */
    val attachmentUri: String? = null,
    /** Optional ASCII-digit tracking/reference code (`شماره پیگیری` / `مرجع`, v15). */
    val trackingCode: String? = null,
    val accountName: String? = null,
    val targetAccountName: String? = null,
    val accountLastFour: String? = null,
    val targetAccountLastFour: String? = null,
    val categoryName: String? = null,
    val categoryIconName: String? = null,
)
