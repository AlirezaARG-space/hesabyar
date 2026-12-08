package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.bank.IranianBanks

/**
 * Best-effort sender-ID catalogue for Iranian bank SMS.
 *
 * Sender IDs are not standardised across operators and banks add new ones regularly, so
 * this table is only a *hint*. The parser always falls back to detecting the bank name
 * (or BIN) inside the message body, which is authoritative.
 */
object BankSmsSenders {

    private val bySender: Map<String, String> = mapOf(
        "9830009417" to "بانک ملی ایران",
        "9830009418" to "بانک ملی ایران",
        "9830009419" to "بانک ملی ایران",
        "9830001111" to "بانک ملت",
        "9830001112" to "بانک ملت",
        "9830002222" to "بانک سامان",
        "9830002223" to "بانک سامان",
        "9830003333" to "بلوبانک",
        "9830003334" to "بلوبانک",
        "9830004444" to "بانک پاسارگاد",
        "9830005555" to "بانک تجارت",
        "9830006666" to "بانک صادرات",
        "9830007777" to "بانک پارسیان",
        "9830008888" to "بانک سپه",
        "9830009999" to "بانک کشاورزی",
    )

    fun nameFor(sender: String): String? {
        val digits = sender.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return bySender[digits] ?: bySender[digits.takeLast(10)]
    }

    /** All known bank display names, for filtering historical inbox rows. */
    fun knownBankNames(): Set<String> = bySender.values.toSet()

    /** Sender prefixes/IDs used by known banks; historical sync can pre-filter on these. */
    fun knownSenderIds(): Set<String> = bySender.keys

    /** True when [address] is a known bank sender or contains a supported bank name. */
    fun isKnownBankSender(address: String): Boolean {
        if (nameFor(address) != null) return true
        return IranianBanks.all.any { address.contains(it.nameFa) || address.contains(it.shortNameFa) }
    }
}
