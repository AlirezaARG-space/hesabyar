package ir.hesabyar.app.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Visual formatters keep the underlying field value as raw ASCII digits
 * (easy to validate/parse) while showing grouped Persian digits to the user.
 */
private fun originalToTransformedOffset(formatted: String, originalOffset: Int): Int {
    if (originalOffset <= 0) return 0
    var seenDigits = 0
    formatted.forEachIndexed { index, char ->
        if (char.isDigit()) {
            seenDigits++
            if (seenDigits == originalOffset) return index + 1
        }
    }
    return formatted.length
}

private fun transformedToOriginalOffset(formatted: String, transformedOffset: Int): Int =
    formatted.take(transformedOffset.coerceIn(0, formatted.length)).count { it.isDigit() }

private class DigitGroupingTransformation(
    private val format: (String) -> String,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.filter { it.isDigit() }
        // Persian digits are bidi-neutral; without isolation the RTL layout flips
        // groups around separators ("۶۰۳۷ - ۹۹۱۲" -> "۹۹۱۲ - ۶۰۳۷").
        val formatted = BidiText.isolate(format(raw))
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                originalToTransformedOffset(formatted, offset)

            override fun transformedToOriginal(offset: Int): Int =
                transformedToOriginalOffset(formatted, offset)
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

/** 6037991234567890 -> ۶۰۳۷ - ۹۹۱۲ - ۳۴۵۶ - ۷۸۹۰ */
class CardNumberVisualTransformation : VisualTransformation {
    private val delegate = DigitGroupingTransformation { raw ->
        PersianDigits.toPersian(raw.chunked(4).joinToString(" - "))
    }

    override fun filter(text: AnnotatedString): TransformedText = delegate.filter(text)
}

/** 1500000 -> ۱,۵۰۰,۰۰۰ */
class ThousandsSeparatorVisualTransformation : VisualTransformation {
    private val delegate = DigitGroupingTransformation { raw ->
        if (raw.isEmpty()) {
            ""
        } else {
            val value = raw.toLongOrNull() ?: 0L
            PersianDigits.toPersian(MoneyFormatter.group(value))
        }
    }

    override fun filter(text: AnnotatedString): TransformedText = delegate.filter(text)
}
