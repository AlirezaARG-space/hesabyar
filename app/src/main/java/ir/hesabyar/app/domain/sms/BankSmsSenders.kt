package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.bank.IranianBanks

/**
 * Best-effort sender-ID catalogue for Iranian bank SMS.
 *
 * Sender IDs are not standardised across operators and banks add new ones regularly, so
 * this table is only a **suggestion** shown next to the sender field. The real source of
 * truth is the sender ID the user sees in their own inbox — Settings lists every sender of
 * a bank-like message that no account claims, and adding it takes one tap.
 */
object BankSmsSenders {

    /**
     * Real bank senders send many messages; senders seen only once or twice are almost always
     * personal numbers or one-off services and are excluded from sender-selection interfaces.
     */
    const val MIN_BANK_SENDER_MESSAGES = 3

    fun hasEnoughBankMessages(messageCount: Int): Boolean =
        messageCount >= MIN_BANK_SENDER_MESSAGES

    private val bySender: Map<String, String> = mapOf(
        "09830009417" to "بانک ملی ایران",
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

    /**
     * One representative ID per supported bank, offered as a tappable suggestion. They are
     * examples, not a guarantee: the user should confirm the sender shown in their inbox.
     */
    private val suggestions: Map<String, List<String>> = mapOf(
        "بانک ملی ایران" to listOf("09830009417", "9830009418", "9830009419"),
        "بانک ملت" to listOf("9830001111"),
        "بانک سامان" to listOf("9830002222"),
        "بلوبانک" to listOf("9830003333"),
        "بانک پاسارگاد" to listOf("9830004444"),
        "بانک تجارت" to listOf("9830005555"),
        "بانک صادرات" to listOf("9830006666"),
        "بانک پارسیان" to listOf("9830007777"),
        "بانک سپه" to listOf("9830008888"),
        "بانک کشاورزی" to listOf("9830009999"),
    )

    fun nameFor(sender: String): String? {
        val digits = sender.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return bySender[digits] ?: bySender[digits.takeLast(10)]
    }

    /** Suggested sender IDs for a detected bank, empty when the bank is unknown. */
    fun suggestionsFor(bankName: String?): List<String> =
        suggestions[bankName].orEmpty()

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
