package ir.hesabyar.app.domain.model

/**
 * A user-owned bank account/card. [cardNumber] is stored as 16 English digits.
 * [balanceRials] is the confirmed balance; transactions adjust it as they are recorded.
 */
data class Account(
    val id: Long = 0L,
    val bankName: String,
    val cardNumber: String,
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long = 0L,
    val smsSenderId: String? = null,
    val colorHex: String,
    val isActive: Boolean = true,
) {
    val lastFourDigits: String get() = cardNumber.takeLast(4)
}
