package ir.hesabyar.app.domain.bank

import ir.hesabyar.app.domain.model.BankInfo

/**
 * Static BIN catalogue for the major Iranian banks supported in Phase 1.
 * Card numbers are not validated with the Luhn check because several Iranian
 * card ranges do not pass it reliably; the BIN + length is the source of truth.
 */
object IranianBanks {

    val all: List<BankInfo> = listOf(
        BankInfo("بانک ملی ایران", "ملی", "Bank Melli", "#B71C1C", listOf("603799")),
        BankInfo("بانک ملت", "ملت", "Bank Mellat", "#E53935", listOf("610433")),
        BankInfo("بانک سامان", "سامان", "Bank Saman", "#1565C0", listOf("621986")),
        BankInfo("بانک پاسارگاد", "پاسارگاد", "Bank Pasargad", "#6A1B9A", listOf("502229")),
        BankInfo("بانک کشاورزی", "کشاورزی", "Bank Keshavarzi", "#2E7D32", listOf("603770")),
        BankInfo("بانک سپه", "سپه", "Bank Sepah", "#F9A825", listOf("589210")),
        BankInfo("بانک تجارت", "تجارت", "Bank Tejarat", "#00838F", listOf("627353", "585983")),
        BankInfo("بانک صادرات", "صادرات", "Bank Saderat", "#283593", listOf("603769")),
        BankInfo("بانک اقتصاد نوین", "اقتصاد نوین", "EN Bank", "#00695C", listOf("627412")),
        BankInfo("بانک پارسیان", "پارسیان", "Bank Parsian", "#AD1457", listOf("622106")),
        BankInfo("بلوبانک", "بلوبانک", "BluBank", "#0277BD", listOf("62198619", "62198610")),
        BankInfo("بانک شهر", "شهر", "Bank Shahr", "#EF6C00", listOf("504706")),
        BankInfo("بانک آینده", "آینده", "Bank Ayandeh", "#4527A0", listOf("636214")),
        BankInfo("بانک رفاه", "رفاه", "Bank Refah", "#0D47A1", listOf("589463")),
        BankInfo("بانک خاورمیانه", "خاورمیانه", "Middle East Bank", "#006064", listOf("585947", "505809")),
    )

    /** Metadata for an already-stored account, matched by its Persian display name. */
    fun byName(nameFa: String): BankInfo? = all.firstOrNull { it.nameFa == nameFa }

    /** Compact label used by the bank emblem when the full name does not fit. */
    fun monogram(nameFa: String): String = when (val short = byName(nameFa)?.shortNameFa) {
        null -> nameFa.removePrefix("بانک ").trim().take(2).ifBlank { "ب" }
        else -> when (short) {
            "اقتصاد نوین" -> "نوین"
            "پاسارگاد" -> "پارس"
            "پارسیان" -> "پارس"
            "کشاورزی" -> "کش"
            "تجارت" -> "تج"
            "صادرات" -> "صد"
            "سامان" -> "سا"
            "خاورمیانه" -> "خاور"
            else -> short
        }
    }

    /**
     * Returns the bank matching the longest BIN prefix of [cardNumber].
     * Accepts Persian/Arabic digits and separators.
     */
    fun detect(cardNumber: String): BankInfo? {
        val digits = cardNumber.filter { it in '0'..'9' || it in '۰'..'۹' || it in '٠'..'٩' }
            .map { char ->
                when (char) {
                    in '۰'..'۹' -> '0' + (char - '۰')
                    in '٠'..'٩' -> '0' + (char - '٠')
                    else -> char
                }
            }
            .joinToString("")

        if (digits.length < 6) return null

        return all
            .asSequence()
            .flatMap { bank -> bank.bins.asSequence().map { bin -> bank to bin } }
            .filter { (_, bin) -> digits.startsWith(bin) }
            .maxByOrNull { (_, bin) -> bin.length }
            ?.first
    }
}
