package ir.hesabyar.app.util

/** Persian/Arabic digit normalisation and the reverse for display. */
object PersianDigits {

    private const val PERSIAN_ZERO = '۰'
    private const val ARABIC_ZERO = '٠'

    /** Converts ۰-۹ and ٠-٩ to ASCII, Arabic decimal/comma to ASCII equivalents. */
    fun normalize(input: String): String = buildString(input.length) {
        input.forEach { char ->
            when (char) {
                in PERSIAN_ZERO..'۹' -> append('0' + (char - PERSIAN_ZERO))
                in ARABIC_ZERO..'٩' -> append('0' + (char - ARABIC_ZERO))
                '٫' -> append('.')
                '،' -> append(',')
                else -> append(char)
            }
        }
    }

    /** Converts ASCII 0-9 to Persian ۰-۹, leaving other characters untouched. */
    fun toPersian(input: String): String = buildString(input.length) {
        input.forEach { char ->
            if (char in '0'..'9') append('۰' + (char - '0')) else append(char)
        }
    }

    fun toPersian(value: Long): String = toPersian(value.toString())
    fun toPersian(value: Int): String = toPersian(value.toString())

    fun digitsOnly(input: String): String = normalize(input).filter { it in '0'..'9' }
}
