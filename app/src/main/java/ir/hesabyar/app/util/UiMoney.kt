package ir.hesabyar.app.util

/**
 * Display-side money formatting shared by every screen.
 *
 * Amounts are always stored in Rials; [AmountUnit] only changes how they are shown and
 * how form input is interpreted. Numeric chunks are bidi-isolated so grouped digits are
 * never reordered inside the RTL layout.
 */
object UiMoney {

    /** "۱,۵۰۰,۰۰۰" (digits only, LTR-isolated). */
    fun digits(rials: Long, unit: AmountUnit): String =
        BidiText.isolate(MoneyFormatter.formatRials(rials, unit, withUnit = false))

    /** "۱,۵۰۰,۰۰۰ تومان" / "۱۵,۰۰۰,۰۰۰ ریال". */
    fun display(rials: Long, unit: AmountUnit, withUnit: Boolean = true): String =
        if (withUnit) "${digits(rials, unit)} ${unit.labelFa}" else digits(rials, unit)

    /** "پانزده میلیون ریال" — the amount spelled out in Persian. */
    fun words(rials: Long, unit: AmountUnit): String {
        val value = MoneyFormatter.toUnitValue(rials, unit)
        return "${PersianNumberWords.toWords(value)} ${unit.labelFa}"
    }

    /** Preview shown under an amount field: "۱,۵۰۰,۰۰۰ تومان — یک میلیون و پانصد هزار تومان". */
    fun preview(rials: Long, unit: AmountUnit): String =
        "${display(rials, unit)} — ${words(rials, unit)}"

    /** Prefills a form field from a stored Rial balance, in the chosen display unit. */
    fun inputValue(rials: Long, unit: AmountUnit): String =
        MoneyFormatter.toUnitValue(rials, unit).takeIf { it > 0L }?.toString().orEmpty()
}
