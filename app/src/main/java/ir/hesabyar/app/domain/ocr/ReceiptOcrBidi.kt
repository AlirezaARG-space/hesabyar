package ir.hesabyar.app.domain.ocr

/**
 * Pure-Kotlin visual-LTR to logical-RTL converter and RTL row grouper for ONNX CTC recognizers
 * (`ketab-ocr` / `PP-OCR`) whose outputs follow visual left-to-right scan order.
 *
 * Crucially normalizes Persian/Arabic digits and thousands separators (`U+066C` `٬`, `٫`, `،`)
 * **before** checking letter directionality so numeric amounts like `۱٬۵۲۰٬۰۰۰` are never flipped.
 */
object ReceiptOcrBidi {

    data class PositionedText(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val text: String
    )

    // Strictly Persian/Arabic letter ranges (plus presentation forms & ZWNJ); excludes digits and separators.
    private val PERSIAN_LETTER_REGEX = Regex(
        """[\u0621-\u064A\u0671-\u06D3\u06D5\u06EE-\u06EF\u06FA-\u06FF\uFB50-\uFDFF\uFE70-\uFEFF\u200c]"""
    )

    private val TOKEN_REGEX = Regex(
        """[0-9*#xX•]+(?:[0-9*#xX•,.:/\-\s]*[0-9*#xX•*])?""" +
            """|[A-Za-z]+(?:[._\-/][A-Za-z0-9]+)*""" +
            """|[\u0621-\u064A\u0671-\u06D3\u06D5\u06EE-\u06EF\u06FA-\u06FF\uFB50-\uFDFF\uFE70-\uFEFF\u200c]+""" +
            """|\s+|."""
    )

    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun normalizeDigitsAndSeparators(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            append(
                when (ch) {
                    in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                    in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                    '٬', '،', '٫' -> ','
                    '\u00A0' -> ' '
                    else -> ch
                }
            )
        }
    }

    fun hasPersianLetter(text: String): Boolean = PERSIAN_LETTER_REGEX.containsMatchIn(text)

    /**
     * Converts a single visual-LTR line emitted by CTC decoding into readable logical order while
     * preserving numbers, dates, times, masked cards, and Latin words left-to-right.
     */
    fun visualToLogical(raw: String): String {
        val normalized = normalizeDigitsAndSeparators(raw).trim()
        if (normalized.isEmpty()) return ""
        if (!hasPersianLetter(normalized)) {
            return MULTI_SPACE_REGEX.replace(normalized, " ").trim()
        }

        val tokens = TOKEN_REGEX.findAll(normalized).map { match ->
            val token = match.value
            if (hasPersianLetter(token)) token.reversed() else token
        }.toList()

        val reordered = buildString {
            for (i in tokens.indices.reversed()) {
                val part = tokens[i]
                for (ch in part) {
                    append(
                        when (ch) {
                            '(' -> ')'
                            ')' -> '('
                            else -> ch
                        }
                    )
                }
            }
        }
        return MULTI_SPACE_REGEX.replace(reordered, " ").trim()
    }

    /**
     * Groups detected OCR boxes into horizontal visual lines and sorts each line right-to-left
     * so digital receipt columns (`label` on right, `value` on left) join into one logical line.
     */
    fun groupRowsRtl(items: List<PositionedText>): List<String> {
        if (items.isEmpty()) return emptyList()

        class RowBucket(var centerY: Float, var height: Float, val entries: MutableList<PositionedText>)

        val rows = mutableListOf<RowBucket>()
        val sortedByY = items.sortedBy { (it.top + it.bottom) * 0.5f }
        for (item in sortedByY) {
            if (item.text.isBlank()) continue
            val cy = (item.top + item.bottom) * 0.5f
            val h = (item.bottom - item.top).coerceAtLeast(1f)
            val target = rows.firstOrNull { row ->
                kotlin.math.abs(cy - row.centerY) <= 0.55f * maxOf(h, row.height)
            }
            if (target != null) {
                target.entries.add(item)
                val n = target.entries.size
                target.centerY = (target.centerY * (n - 1) + cy) / n
                target.height = maxOf(target.height, h)
            } else {
                rows.add(RowBucket(cy, h, mutableListOf(item)))
            }
        }

        return rows.mapNotNull { row ->
            row.entries
                .sortedByDescending { it.right }
                .joinToString(" ") { it.text.trim() }
                .trim()
                .takeIf { it.isNotEmpty() }
        }
    }
}
