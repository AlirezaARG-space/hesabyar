package ir.hesabyar.app.util

import ir.hesabyar.app.domain.model.CoinPrice
import java.math.BigDecimal
import java.math.RoundingMode

/** Which currency the Finance screen uses to show coin prices. */
enum class PriceUnit(val labelFa: String) {
    TOMAN("تومان"),
    USD("دلار"),
}

/**
 * Formats coin prices and values. Prices are [BigDecimal]; no floating point is used.
 */
object PriceFormatter {

    fun display(value: BigDecimal?, unit: PriceUnit): String = when {
        value == null || value <= BigDecimal.ZERO -> "—"
        unit == PriceUnit.TOMAN -> toman(value)
        else -> usd(value)
    }

    fun display(price: CoinPrice?, unit: PriceUnit): String = when (unit) {
        PriceUnit.TOMAN -> display(price?.priceToman, unit)
        PriceUnit.USD -> display(price?.priceUsd, unit)
    }

    fun toman(value: BigDecimal): String {
        val rounded = value.setScale(0, RoundingMode.HALF_UP)
        val grouped = PersianDigits.toPersian(MoneyFormatter.group(rounded.toLong()))
        return "${BidiText.isolate(grouped)} تومان"
    }

    fun usd(value: BigDecimal): String {
        val scale = if (value >= BigDecimal.ONE) 2 else 6
        val plain = value.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return BidiText.isolate("$$plain")
    }
}
