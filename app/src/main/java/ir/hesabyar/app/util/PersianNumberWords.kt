package ir.hesabyar.app.util

/**
 * Converts integer amounts into Persian words, e.g.
 * `1_500_000` -> «یک میلیون و پانصد هزار»
 * `1000` -> «هزار»
 *
 * Used for the amount preview shown under money inputs.
 */
object PersianNumberWords {

    private val ONES = listOf(
        "", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
    )

    private val TEENS = listOf(
        "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده",
    )

    private val TENS = listOf(
        "", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود",
    )

    private val HUNDREDS = listOf(
        "", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد",
    )

    private val SCALES = listOf("", "هزار", "میلیون", "میلیارد", "تریلیون")

    fun toWords(value: Long): String {
        if (value == 0L) return "صفر"
        if (value == Long.MIN_VALUE) return toWords(Long.MAX_VALUE).let { "منفی $it" }

        val negative = value < 0L
        var remaining = if (negative) -value else value

        val parts = mutableListOf<String>()
        var scaleIndex = 0
        while (remaining > 0L) {
            val group = (remaining % 1000L).toInt()
            if (group != 0) {
                parts += groupToWords(group, scaleIndex)
            }
            remaining /= 1000L
            scaleIndex++
        }

        val words = parts.asReversed().joinToString(" و ")
        return if (negative) "منفی $words" else words
    }

    private fun groupToWords(group: Int, scaleIndex: Int): String {
        val scale = SCALES.getOrElse(scaleIndex) { "" }
        // Persian speakers say «هزار» for 1,000 but «یک میلیون» for 1,000,000.
        if (group == 1 && scaleIndex == 1) return scale

        val withinGroup = buildString {
            val hundreds = group / 100
            val rest = group % 100
            if (hundreds > 0) append(HUNDREDS[hundreds])
            if (rest in 10..19) {
                if (isNotEmpty()) append(" و ")
                append(TEENS[rest - 10])
            } else {
                val tens = rest / 10
                val ones = rest % 10
                if (tens > 0) {
                    if (isNotEmpty()) append(" و ")
                    append(TENS[tens])
                }
                if (ones > 0) {
                    if (isNotEmpty()) append(" و ")
                    append(ONES[ones])
                }
            }
        }

        return if (scale.isEmpty()) withinGroup else "$withinGroup $scale"
    }
}
