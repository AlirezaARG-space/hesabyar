package ir.hesabyar.app.domain.model

/**
 * A user-owned bank account/card. [cardNumber] is stored as 16 English digits when the account
 * has a card; it is empty for accounts that only have an account number (card-less accounts).
 * [balanceRials] is the confirmed balance; transactions adjust it as they are recorded.
 * [smsSenderIds] holds every SMS sender ID that belongs to this account; an SMS is only
 * imported when its sender matches one of them.
 */
data class Account(
    val id: Long = 0L,
    val bankName: String,
    val cardNumber: String = "",
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long = 0L,
    val smsSenderIds: List<String> = emptyList(),
    val colorHex: String,
    val isActive: Boolean = true,
    /** Free-form badge such as «حساب پس‌انداز» shown on the account's budget row. */
    val budgetTag: String? = null,
    /** جاری / کوتاه‌مدت / قرض‌الحسنه. Only [AccountType.CURRENT] may go negative (within its credit). */
    val accountType: AccountType = AccountType.CURRENT,
    /** Agreed overdraft ceiling (Rials) for current accounts; 0 means no overdraft. */
    val overdraftLimitRials: Long = 0L,
    /** Annual overdraft profit rate in basis points (2400 = 24.00%), used for simulation. */
    val overdraftRateBps: Int = DEFAULT_OVERDRAFT_RATE_BPS,
) {
    /** Four digits used to tell two accounts of the same bank apart (card, account or IBAN). */
    val lastFourDigits: String
        get() = cardNumber.takeIf { it.isNotBlank() }?.takeLast(4)
            ?: accountNumber?.takeIf { it.isNotBlank() }?.takeLast(4)
            ?: iban?.takeIf { it.isNotBlank() }?.takeLast(4)
            ?: ""
}
