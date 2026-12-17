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

    /** Commas/semicolons/newlines separate IDs. A space does **not**: mobile keyboards
     *  often group digits as "0983 000 9417", and treating each group as an ID was the
     *  main reason a correctly typed sender never matched an incoming message. */
    private val separators = Regex("[,;\\n\\r\\t،؛]+")
    private val whitespace = Regex("\\s+")

    /** "09830009417, BankMelli" -> ["09830009417", "BankMelli"]. */
    fun parse(raw: String?): List<String> = repairLegacyGrouping(
        raw
            .orEmpty()
            .let(PersianDigits::normalize)
            .split(separators)
            .flatMap { splitChunk(it) }
            .mapNotNull { normalize(it) }
            .distinctBy { it.lowercase() },
    )

    /**
     * Older builds split "0983 000 9417" on spaces and stored `0983,000,9417`. When every
     * fragment is short and their concatenation has a sender-ID length, they were one ID.
     */
    private fun repairLegacyGrouping(ids: List<String>): List<String> {
        if (ids.size < 2) return ids
        if (!ids.all { id -> id.all(Char::isDigit) }) return ids
        if (ids.any { it.length >= MIN_STANDALONE_DIGITS }) return ids
        val joined = ids.joinToString("")
        return if (joined.length in 10..11) listOf(joined) else ids
    }

    /**
     * "0983 000 9417" is one number written with grouping spaces, while
     * "9830009417 9830001111" is two IDs pasted without commas. Only split on whitespace
     * when every token is already long enough to stand on its own.
     */
    private fun splitChunk(chunk: String): List<String> {
        val trimmed = chunk.trim()
        if (trimmed.isEmpty()) return emptyList()

        val tokens = trimmed.split(whitespace).filter { it.isNotEmpty() }
        if (tokens.size <= 1) return tokens

        val numericOnly = tokens.all { token ->
            token.all { it.isDigit() || it == '+' || it == '*' || it == '-' }
        }
        if (!numericOnly) return tokens

        val allLongEnough = tokens.all { token ->
            token.count(Char::isDigit) >= MIN_STANDALONE_DIGITS
        }
        return if (allLongEnough) tokens else listOf(tokens.joinToString(""))
    }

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
        val a = identity(stored)
        val b = identity(incoming)
        return a.isNotEmpty() && a == b
    }

    /**
     * Canonical comparison key: alphanumeric IDs are compared lowercase; numeric IDs ignore
     * leading zeros/country prefixes and compare the last 10 digits (the national significant
     * number) when long enough. Two IDs match exactly when their identities are equal.
     */
    fun identity(raw: String): String {
        val key = normalizeKey(raw)
        if (key.isEmpty()) return ""
        if (!key.all(Char::isDigit)) return key
        val trimmed = key.trimStart('0').ifEmpty { "0" }
        return if (trimmed.length >= 10) trimmed.takeLast(10) else trimmed
    }

    private fun normalizeKey(raw: String): String =
        PersianDigits.normalize(raw)
            .filter { it.isLetterOrDigit() }
            .lowercase()

    /** A token this long is already a complete sender ID, not a digit group. */
    private const val MIN_STANDALONE_DIGITS = 6
}
