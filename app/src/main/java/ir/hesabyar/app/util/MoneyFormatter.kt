package ir.hesabyar.app.util

/**
 * Amounts are persisted in Rials. By default the UI displays and accepts Toman
 * (1 Toman = 10 Rials). Toman display is integer, so an odd Rial amount is floored
 * only visually; the stored value keeps full precision.
 */
enum class AmountUnit(val labelFa: String) {
    TOMAN("تومان"),
    RIAL("ریال"),
}

object MoneyFormatter {

    fun group(value: Long): String {
        if (value == 0L) return "0"
        val negative = value < 0
        val digits = value.toString().removePrefix("-")
        val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
        return if (negative) "-$grouped" else grouped
    }

    /** Formats a Rial value into the requested unit, with Persian digits by default. */
    fun formatRials(
        rials: Long,
        unit: AmountUnit = AmountUnit.TOMAN,
        withUnit: Boolean = true,
        persianDigits: Boolean = true,
    ): String {
        val value = if (unit == AmountUnit.TOMAN) rials / 10 else rials
        val grouped = group(value)
        val text = if (persianDigits) PersianDigits.toPersian(grouped) else grouped
        return if (withUnit) "$text ${unit.labelFa}" else text
    }

    /** Formats an unsigned Rial delta with a leading + or −. */
    fun formatSignedRials(
        rials: Long,
        sign: String,
        unit: AmountUnit = AmountUnit.TOMAN,
    ): String = "$sign ${formatRials(rials, unit)}"

    /** Parses grouped user input ("۱٬۵۰۰٬۰۰۰" / "1,500,000") into Rials. */
    fun parseToRials(text: String, unit: AmountUnit = AmountUnit.TOMAN): Long? {
        val digits = PersianDigits.normalize(text).filter { it.isDigit() }
        if (digits.isEmpty()) return null
        val value = digits.toLongOrNull() ?: return null
        return when (unit) {
            AmountUnit.RIAL -> value
            AmountUnit.TOMAN -> if (value > Long.MAX_VALUE / 10) null else value * 10
        }
    }

    /** Keeps only digits and inserts thousands separators for a text field. */
    fun groupInput(text: String, maxDigits: Int = 15): String {
        val digits = PersianDigits.normalize(text).filter { it.isDigit() }.take(maxDigits)
        if (digits.isEmpty()) return ""
        return PersianDigits.toPersian(group(digits.toLongOrNull() ?: 0L))
    }

    fun parseGrouped(text: String): Long? {
        val digits = PersianDigits.normalize(text).filter { it.isDigit() }
        return if (digits.isEmpty()) null else digits.toLongOrNull()
    }

    /** Rial -> Toman round-down, used when prefilling form fields. */
    fun rialsToTomanInput(rials: Long): String =
        if (rials <= 0L) "" else groupInput((rials / 10).toString())

    /** Unit value (Toman or Rial) of a stored Rial amount, floored for Toman. */
    fun toUnitValue(rials: Long, unit: AmountUnit = AmountUnit.TOMAN): Long =
        if (unit == AmountUnit.TOMAN) rials / 10 else rials
}
