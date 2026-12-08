package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.util.PersianDigits

/**
 * One account can receive SMS from several sender IDs (a bank may change short codes, or
 * the user may hold two cards at the same bank).
 *
 * Sender IDs are stored as a single comma-separated string in the `accounts.smsSenderId`
 * column (kept for schema compatibility), so parsing and formatting live here.
 */
object SmsSenderIds {

    private val separators = Regex("[,;\\n\\r\\t ]+")

    /** "09830009417, BankMelli" -> ["09830009417", "BankMelli"]. */
    fun parse(raw: String?): List<String> = raw
        .orEmpty()
        .let(PersianDigits::normalize)
        .split(separators)
        .mapNotNull { normalize(it) }
        .distinctBy { it.lowercase() }

    /** Trims and drops characters that never appear in a sender ID (spaces, dashes, quotes). */
    fun normalize(raw: String): String? {
        val cleaned = PersianDigits.normalize(raw)
            .filter { it.isLetterOrDigit() || it == '+' || it == '*' }
            .trim()
            .ifEmpty { null }
        return cleaned
    }

    /** Normalised values joined by commas, or null when there is nothing to store. */
    fun format(ids: List<String>): String? = ids
        .mapNotNull { normalize(it) }
        .distinctBy { it.lowercase() }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(",")

    /**
     * Compares a stored sender ID with the address of an incoming message.
     *
     * Numeric IDs are compared digit-by-digit (leading zeros and country prefixes are
     * ignored, so `09830009417`, `989830009417` and `9830009417` all match). Alphanumeric
     * IDs such as `BankMelli` require an exact, case-insensitive match — no substring
     * matching, which is what previously let unrelated senders through.
     */
    fun matches(stored: String, incoming: String): Boolean {
        val a = normalizeKey(stored)
        val b = normalizeKey(incoming)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true

        val numericA = a.all(Char::isDigit)
        val numericB = b.all(Char::isDigit)
        if (!numericA || !numericB) return false

        val trimmedA = a.trimStart('0')
        val trimmedB = b.trimStart('0')
        if (trimmedA == trimmedB) return true
        // Last 10 digits is the national significant number.
        return trimmedA.length >= 10 && trimmedB.length >= 10 &&
            trimmedA.takeLast(10) == trimmedB.takeLast(10)
    }

    private fun normalizeKey(raw: String): String =
        PersianDigits.normalize(raw)
            .filter { it.isLetterOrDigit() }
            .lowercase()
}
