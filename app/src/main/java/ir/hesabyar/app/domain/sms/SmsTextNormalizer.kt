package ir.hesabyar.app.domain.sms

/**
 * Normalises bank SMS text without touching Android APIs, so the parser is fully
 * unit-testable on the JVM.
 *
 * Rules: Persian/Arabic digits -> ASCII, Arabic yeh/kaf -> Persian, Arabic separators
 * -> ASCII comma, strip zero-width/bidi controls, collapse whitespace.
 */
object SmsTextNormalizer {

    fun normalize(input: String): String {
        val out = StringBuilder(input.length)
        for (char in input) {
            when {
                char in '\u06F0'..'\u06F9' -> out.append('0' + (char - '\u06F0'))

                char in '\u0660'..'\u0669' -> out.append('0' + (char - '\u0660'))

                char == '\u064A' -> out.append('\u06CC')

                // ي -> ی
                char == '\u0643' -> out.append('\u06A9')

                // ك -> ک
                char == '\u066C' || char == '\u060C' -> out.append(',')

                char == '\u200C' || char == '\u200E' || char == '\u200F' ||
                    char == '\uFEFF' || char == '\u061C' -> Unit

                char in '\u202A'..'\u202E' || char in '\u2066'..'\u2069' -> Unit

                else -> out.append(char)
            }
        }
        return out.toString().replace(WHITESPACE, " ").trim()
    }

    private val WHITESPACE = Regex("\\s+")
}
