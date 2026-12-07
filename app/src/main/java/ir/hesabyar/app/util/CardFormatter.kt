package ir.hesabyar.app.util

/** Formats and masks Iranian 16-digit card numbers. */
object CardFormatter {

    fun digitsOnly(cardNumber: String): String =
        PersianDigits.normalize(cardNumber).filter { it.isDigit() }.take(16)

    /** "6037991234567890" -> "6037 - 9912 - 3456 - 7890" */
    fun format(cardNumber: String): String =
        digitsOnly(cardNumber).chunked(4).joinToString(" - ")

    fun formatPersian(cardNumber: String): String =
        PersianDigits.toPersian(format(cardNumber))

    /** "•••• •••• •••• ۷۸۹۰" */
    fun mask(cardNumber: String): String {
        val lastFour = digitsOnly(cardNumber).takeLast(4)
        return "•••• •••• •••• ${PersianDigits.toPersian(lastFour)}"
    }

    fun lastFour(cardNumber: String): String = digitsOnly(cardNumber).takeLast(4)

    /** IR820170000000123456789012 -> IR82 0170 0000 0012 3456 7890 12 */
    fun formatIban(iban: String): String =
        PersianDigits.normalize(iban)
            .replace(" ", "")
            .uppercase()
            .chunked(4)
            .joinToString(" ")
}
