package ir.hesabyar.app.domain.model

/**
 * A modular payment/receipt method (e.g. نقد, کارت‌به‌کارت, کارتخوان, انتقال بانکی, or any custom
 * method added by the user such as «چک» or «پیک»).
 *
 * Stored in the `payment_methods` table and referenced optionally from `transactions.paymentMethodId`.
 * Deleting a method clears the reference on existing transactions (`ON DELETE SET NULL`) without
 * touching any transaction amount or account balance.
 */
data class PaymentMethod(
    val id: Long = 0L,
    val name: String,
    val iconName: String = "payments",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
)

/**
 * Canonical names and icon keys for the four built-in payment methods seeded on startup and in
 * Room `MIGRATION_11_12`.
 */
object DefaultPaymentMethods {
    const val CASH = "نقد"
    const val CARD_TO_CARD = "کارت‌به‌کارت"
    const val POS = "کارتخوان"
    const val BANK_TRANSFER = "انتقال بانکی"

    val seedList: List<PaymentMethod> = listOf(
        PaymentMethod(name = CASH, iconName = "cash", isDefault = true, sortOrder = 0),
        PaymentMethod(name = CARD_TO_CARD, iconName = "card_to_card", isDefault = true, sortOrder = 1),
        PaymentMethod(name = POS, iconName = "pos", isDefault = true, sortOrder = 2),
        PaymentMethod(name = BANK_TRANSFER, iconName = "bank_transfer", isDefault = true, sortOrder = 3),
    )
}
