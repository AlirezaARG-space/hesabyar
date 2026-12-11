package ir.hesabyar.app.domain.model

/**
 * A user-owned bank account/card. [cardNumber] is stored as 16 English digits.
 * [balanceRials] is the confirmed balance; transactions adjust it as they are recorded.
 * [smsSenderIds] holds every SMS sender ID that belongs to this account; an SMS is only
 * imported when its sender matches one of them.
 */
data class Account(
    val id: Long = 0L,
    val bankName: String,
    val cardNumber: String,
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long = 0L,
    val smsSenderIds: List<String> = emptyList(),
    val colorHex: String,
    val isActive: Boolean = true,
    /** Monthly spending ceiling for the whole account, in Rials. Null means no budget. */
    val monthlyBudgetRials: Long? = null,
    /** Free-form badge such as «حساب پس‌انداز» shown on the account's budget row. */
    val budgetTag: String? = null,
) {
    val lastFourDigits: String get() = cardNumber.takeLast(4)
}
