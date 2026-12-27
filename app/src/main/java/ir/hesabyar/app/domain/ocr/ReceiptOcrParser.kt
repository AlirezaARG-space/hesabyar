package ir.hesabyar.app.domain.ocr

import ir.hesabyar.app.domain.model.DefaultPaymentMethods
import ir.hesabyar.app.domain.sms.SmsTextNormalizer
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate

data class ReceiptOcrResult(
    val rawText: String,
    val amountRials: Long? = null,
    val date: JalaliDate? = null,
    val time: String? = null,
    val trackingCode: String? = null,
    val referenceCode: String? = null,
    val cardMasked: String? = null,
    val terminalId: String? = null,
    val merchantName: String? = null,
    val paymentMethodHint: String? = null,
    val suggestedNote: String? = null,
) {
    /** Structured key/value pairs extracted via Regex, ready for read-only copyable UI rows. */
    fun toCopyableFields(): List<Pair<String, String>> = buildList {
        amountRials?.let { add("مبلغ (ریال)" to "%,d".format(it)) }
        date?.let { add("تاریخ" to "${it.year}/${"%02d".format(it.month)}/${"%02d".format(it.day)}") }
        time?.let { add("ساعت" to it) }
        trackingCode?.let { add("کد پیگیری" to it) }
        referenceCode?.let { add("شماره مرجع" to it) }
        cardMasked?.let { add("شماره کارت" to it) }
        terminalId?.let { add("کد پایانه" to it) }
        merchantName?.let { add("پذیرنده / فروشگاه" to it) }
        paymentMethodHint?.let { add("روش پرداخت تشخیص‌داده‌شده" to it) }
    }
}

/**
 * Pure-Kotlin extractor for Iranian POS slips, digital transfer screenshots and printed receipts.
 *
 * Reuses [SmsTextNormalizer] so Persian/Arabic digits, Yeh/Kaf variants and separators behave
 * identically to the SMS engine. Every field is optional; the UI shows both structured copyable
 * fields and the full unstructured OCR text dump.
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
        val time = extractTime(normalized)
        val trackingCode = extractTrackingCode(normalized)
        val referenceCode = extractReferenceCode(normalized, trackingCode)
        val cardMasked = extractCardMasked(normalized)
        val terminalId = extractTerminalId(normalized)
        val merchantName = extractMerchantName(lines)
        val paymentMethodHint = detectPaymentMethod(normalized)
        val suggestedNote = trackingCode?.let { "کد پیگیری: $it" }
            ?: referenceCode?.let { "شماره مرجع: $it" }

        return ReceiptOcrResult(
            rawText = normalized,
            amountRials = amountRials,
            date = date,
            time = time,
            trackingCode = trackingCode,
            referenceCode = referenceCode,
            cardMasked = cardMasked,
            terminalId = terminalId,
            merchantName = merchantName,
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

    private fun extractTime(text: String): String? {
        val match = TIME_PATTERN.find(text) ?: return null
        val hh = match.groupValues[1].toIntOrNull() ?: return null
        val mm = match.groupValues[2].toIntOrNull() ?: return null
        val ss = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
        if (hh !in 0..23 || mm !in 0..59) return null
        if (ss != null && ss !in 0..59) return null
        return if (ss != null) {
            "%02d:%02d:%02d".format(hh, mm, ss)
        } else {
            "%02d:%02d".format(hh, mm)
        }
    }

    private fun extractTrackingCode(text: String): String? {
        val match = TRACKING_CODE.find(text) ?: return null
        return match.groupValues[1].filter { it.isDigit() }.takeIf { it.length >= 4 }
    }

    private fun extractReferenceCode(text: String, trackingCode: String?): String? {
        val match = REFERENCE_CODE.find(text) ?: return null
        val digits = match.groupValues[1].filter { it.isDigit() }.takeIf { it.length >= 4 }
        return digits?.takeIf { it != trackingCode }
    }

    private fun extractCardMasked(text: String): String? {
        MASKED_CARD.find(text)?.let { match ->
            return match.value.replace(Regex("""\s+"""), "")
        }
        return null
    }

    private fun extractTerminalId(text: String): String? {
        val match = TERMINAL_ID.find(text) ?: return null
        return match.groupValues[1].filter { it.isDigit() }.takeIf { it.length in 5..12 }
    }

    private fun extractMerchantName(lines: List<String>): String? {
        for (line in lines) {
            val match = MERCHANT_LABEL.find(line) ?: continue
            val value = match.groupValues[1].trim().trim(':', '-', '—', ' ')
            if (value.length >= 2) return value.take(60)
        }
        return null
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
    private val TIME_PATTERN = Regex("""(?<!\d)([01]?\d|2[0-3]):([0-5]\d)(?::([0-5]\d))?(?!\d)""")
    private val TRACKING_CODE = Regex(
        """(?:کد پیگیری|شماره پیگیری|پیگیری\s*/\s*مرجع|پیگیری|رهگیری|شماره مرجع|مرجع|rrn)\s*[:\-]?\s*(\d{4,20})""",
        RegexOption.IGNORE_CASE,
    )
    private val REFERENCE_CODE = Regex(
        """(?:شماره مرجع|کد مرجع|مرجع|rrn|ref)\s*[:\-]?\s*(\d{4,20})""",
        RegexOption.IGNORE_CASE,
    )
    private val MASKED_CARD = Regex("""\b\d{4,6}[\s\-]?[*xX#•]{2,6}[\s\-]?[*xX#•]{0,4}[\s\-]?\d{4}\b""")
    private val TERMINAL_ID = Regex(
        """(?:شماره پایانه|کد پایانه|پایانه|ترمینال|terminal)\s*[:\-]?\s*(\d{5,12})""",
        RegexOption.IGNORE_CASE,
    )
    private val MERCHANT_LABEL = Regex(
        """(?:نام پذیرنده|پذیرنده|فروشگاه|مقصد|به نام)\s*[:\-]\s*(.+)""",
        RegexOption.IGNORE_CASE,
    )
    private val POS_WORD = Regex("""\bpos\b""")
}
