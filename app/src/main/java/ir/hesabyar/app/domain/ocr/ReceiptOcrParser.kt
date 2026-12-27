package ir.hesabyar.app.domain.ocr

import ir.hesabyar.app.domain.model.DefaultPaymentMethods
import ir.hesabyar.app.domain.sms.SmsTextNormalizer
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate

data class ReceiptOcrResult(
    val rawText: String,
    val amountRials: Long? = null,
    val date: JalaliDate? = null,
    val trackingCode: String? = null,
    val paymentMethodHint: String? = null,
    val suggestedNote: String? = null,
)

/**
 * Pure-Kotlin extractor for Iranian POS slips, transfer screenshots and printed receipts.
 *
 * Reuses [SmsTextNormalizer] so Persian/Arabic digits, Yeh/Kaf variants and separators behave
 * identically to the SMS engine. Every field is optional; the UI always lets the user review and
 * edit the values before saving.
 */
object ReceiptOcrParser {

    fun parse(rawText: String): ReceiptOcrResult {
        if (rawText.isBlank()) return ReceiptOcrResult(rawText = "")
        val lines = rawText.lines()
            .map { SmsTextNormalizer.normalize(it).trim() }
            .filter { it.isNotEmpty() }
        val normalized = lines.joinToString("\n")

        val amountRials = extractAmountRials(normalized, lines)
        val date = extractJalaliDate(normalized)
        val trackingCode = extractTrackingCode(normalized)
        val paymentMethodHint = detectPaymentMethod(normalized)
        val suggestedNote = trackingCode?.let { "کد پیگیری: $it" }

        return ReceiptOcrResult(
            rawText = normalized,
            amountRials = amountRials,
            date = date,
            trackingCode = trackingCode,
            paymentMethodHint = paymentMethodHint,
            suggestedNote = suggestedNote,
        )
    }

    private fun extractAmountRials(text: String, lines: List<String>): Long? {
        // 1. Prefer lines with explicit total/amount labels.
        val labeledCandidates = mutableListOf<Long>()
        for (line in lines) {
            if (!AMOUNT_LABEL.containsMatchIn(line)) continue
            extractLineAmountRials(line)?.let { labeledCandidates.add(it) }
        }
        labeledCandidates.maxOrNull()?.let { return it }

        // 2. Fall back to any amount paired explicitly with ریال/تومان.
        val currencyMatches = CURRENCY_AMOUNT.findAll(text).mapNotNull { match ->
            val raw = match.groupValues[1].filter { it.isDigit() }.toLongOrNull()
                ?: return@mapNotNull null
            val unit = match.groupValues[2]
            toRials(raw, unit)
        }.filter { it >= MIN_RECEIPT_RIALS }.toList()

        return currencyMatches.maxOrNull()
    }

    private fun extractLineAmountRials(line: String): Long? {
        CURRENCY_AMOUNT.find(line)?.let { match ->
            val raw = match.groupValues[1].filter { it.isDigit() }.toLongOrNull()
            val unit = match.groupValues[2]
            if (raw != null) {
                return toRials(raw, unit)?.takeIf { it >= MIN_RECEIPT_RIALS }
            }
        }
        val bare = BARE_NUMBER.findAll(line)
            .mapNotNull { it.value.filter { ch -> ch.isDigit() }.toLongOrNull() }
            .filter { it >= MIN_RECEIPT_RIALS }
            .maxOrNull() ?: return null
        val isToman = line.contains("تومان") || line.contains("تومن")
        return if (isToman) safeMul10(bare) else bare
    }

    private fun toRials(amount: Long, unit: String): Long? =
        if (unit.contains("تومان") || unit.contains("تومن")) safeMul10(amount) else amount

    private fun safeMul10(value: Long): Long? =
        if (value > Long.MAX_VALUE / 10L) null else value * 10L

    private fun extractJalaliDate(text: String): JalaliDate? {
        JALALI_DATE_4.find(text)?.let { match ->
            val year = match.groupValues[1].toIntOrNull() ?: return@let
            val month = match.groupValues[2].toIntOrNull() ?: return@let
            val day = match.groupValues[3].toIntOrNull() ?: return@let
            if (month in 1..12 && day in 1..JalaliCalendar.daysInMonth(year, month)) {
                return JalaliDate(year, month, day)
            }
        }
        // Real Iranian POS receipts frequently print 2-digit Jalali years, e.g. `05/10/05-10:44`.
        JALALI_DATE_2.find(text)?.let { match ->
            val yy = match.groupValues[1].toIntOrNull() ?: return@let
            val year = 1400 + yy
            val month = match.groupValues[2].toIntOrNull() ?: return@let
            val day = match.groupValues[3].toIntOrNull() ?: return@let
            if (yy in 0..99 && month in 1..12 && day in 1..JalaliCalendar.daysInMonth(year, month)) {
                return JalaliDate(year, month, day)
            }
        }
        return null
    }

    private fun extractTrackingCode(text: String): String? {
        val match = TRACKING_CODE.find(text) ?: return null
        return match.groupValues[1].filter { it.isDigit() }.takeIf { it.length >= 4 }
    }

    private fun detectPaymentMethod(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("کارت به کارت") ||
                lower.contains("کارت‌به‌کارت") ||
                lower.contains("c2c") -> DefaultPaymentMethods.CARD_TO_CARD

            lower.contains("کارتخوان") ||
                lower.contains("کارت خوان") ||
                lower.contains("پایانه") ||
                lower.contains("ترمینال") ||
                lower.contains("رسید مشتری") ||
                lower.contains("تراکنش موفق") ||
                lower.contains("پوز") ||
                POS_WORD.containsMatchIn(lower) -> DefaultPaymentMethods.POS

            lower.contains("پایا") ||
                lower.contains("ساتنا") ||
                lower.contains("حواله پل") ||
                lower.contains("شبا") -> DefaultPaymentMethods.BANK_TRANSFER

            else -> null
        }
    }

    private const val MIN_RECEIPT_RIALS = 1_000L

    private val AMOUNT_LABEL = Regex(
        """(مبلغ قابل پرداخت|قابل پرداخت|مبلغ کل|جمع کل|مبلغ تراکنش|مبلغ|وبلف|فپلغ|هبلغ|فتلغ|مبلع|ابلف|جمع|total|amount)""",
        RegexOption.IGNORE_CASE,
    )
    private val CURRENCY_AMOUNT = Regex("""(\d[\d,.\s]{0,18}\d|\d)\s*(ریال|تومان|تومن)""")
    private val BARE_NUMBER = Regex("""\d{1,3}(?:,\d{3})+|\d{4,12}""")
    private val JALALI_DATE_4 = Regex("""(14\d{2})[/\-](\d{1,2})[/\-](\d{1,2})""")
    private val JALALI_DATE_2 = Regex("""(?<!\d)(0\d|1\d)[/\-](\d{1,2})[/\-](\d{1,2})(?!\d)""")
    private val TRACKING_CODE = Regex(
        """(?:کد پیگیری|شماره پیگیری|پیگیری\s*/\s*مرجع|پیگیری|رهگیری|شماره مرجع|مرجع|rrn)\s*[:\-]?\s*(\d{4,20})""",
        RegexOption.IGNORE_CASE,
    )
    private val POS_WORD = Regex("""\bpos\b""")
}
