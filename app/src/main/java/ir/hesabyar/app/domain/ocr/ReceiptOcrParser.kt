package ir.hesabyar.app.domain.ocr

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
    val suggestedNote: String? = null
) {
    /** Structured key/value pairs extracted via Regex, ready for read-only copyable UI rows. */
    fun toCopyableFields(
        amountUnit: ir.hesabyar.app.util.AmountUnit = ir.hesabyar.app.util.AmountUnit.TOMAN
    ): List<Pair<String, String>> = buildList {
        amountRials?.let { rials ->
            val value = ir.hesabyar.app.util.MoneyFormatter.toUnitValue(rials, amountUnit)
            add("مبلغ (${amountUnit.labelFa})" to "%,d".format(value))
        }
        date?.let { add("تاریخ" to "${it.year}/${"%02d".format(it.month)}/${"%02d".format(it.day)}") }
        time?.let { add("ساعت" to it) }
        trackingCode?.let { add("کد پیگیری" to it) }
        referenceCode?.let { add("شماره مرجع" to it) }
        cardMasked?.let { add("شماره کارت" to it) }
        terminalId?.let { add("کد پایانه" to it) }
        merchantName?.let { add("پذیرنده / فروشگاه" to it) }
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
            .map { rawLine ->
                val nfkc = java.text.Normalizer.normalize(rawLine, java.text.Normalizer.Form.NFKC)
                    .replace('\u00A0', ' ')
                    .replace('٬', ',')
                    .replace('،', ',')
                SmsTextNormalizer.normalize(nfkc).trim()
            }
            .filter { it.isNotEmpty() }
        val normalized = lines.joinToString("\n")

        val amountRials = extractAmountRials(normalized, lines)
        val date = extractJalaliDate(normalized)
        val time = extractTime(normalized)
        val trackingCode = extractTrackingCode(normalized)
        val referenceCode = extractReferenceCode(normalized, trackingCode)
        val effectiveTracking = trackingCode ?: referenceCode
        val cardMasked = extractCardMasked(normalized)
        val terminalId = extractTerminalId(normalized)
        val merchantName = extractMerchantName(lines)
        val suggestedNote = merchantName?.let { name ->
            if (effectiveTracking != null) "$name • پیگیری: $effectiveTracking" else name
        } ?: effectiveTracking?.let { "کد پیگیری: $it" }

        return ReceiptOcrResult(
            rawText = normalized,
            amountRials = amountRials,
            date = date,
            time = time,
            trackingCode = effectiveTracking,
            referenceCode = referenceCode,
            cardMasked = cardMasked,
            terminalId = terminalId,
            merchantName = merchantName,
            suggestedNote = suggestedNote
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
        currencyMatches.maxOrNull()?.let { return it }

        // 3. Fall back to Persian written-words amounts (e.g. «یکصد و پنجاه و دو هزار تومان»).
        for (line in lines) {
            extractPersianWordAmountRials(line)?.let { return it }
        }
        return null
    }

    private fun extractPersianWordAmountRials(line: String): Long? {
        val isToman = line.contains("تومان") || line.contains("تومن")
        val isRial = line.contains("ریال")
        if (!isToman && !isRial) return null
        val words = line
            .replace("تومان", " ")
            .replace("تومن", " ")
            .replace("ریال", " ")
            .replace("مبلغ به حروف", " ")
            .replace("به حروف", " ")
            .replace("مبلغ", " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() && it != "و" }

        var total = 0L
        var current = 0L
        var matchedAny = false
        for (word in words) {
            val valNum = PERSIAN_NUMBER_WORDS[word]
            if (valNum != null) {
                current += valNum
                matchedAny = true
            } else {
                val mult = PERSIAN_MULTIPLIERS[word]
                if (mult != null && matchedAny) {
                    total += (if (current == 0L) 1L else current) * mult
                    current = 0L
                }
            }
        }
        total += current
        if (!matchedAny || total <= 0L) return null
        val rials = if (isToman) safeMul10(total) else total
        return rials?.takeIf { it >= MIN_RECEIPT_RIALS }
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

    private fun safeMul10(value: Long): Long? = if (value > Long.MAX_VALUE / 10L) null else value * 10L

    private fun extractJalaliDate(text: String): JalaliDate? {
        JALALI_DATE_4.find(text)?.let { match ->
            val year = match.groupValues[1].toIntOrNull() ?: return@let
            val month = match.groupValues[2].toIntOrNull() ?: return@let
            val day = match.groupValues[3].toIntOrNull() ?: return@let
            if (month in 1..12 && day in 1..JalaliCalendar.daysInMonth(year, month)) {
                return JalaliDate(year, month, day)
            }
        }
        // Persian month-name dates common in BluBank & digital transfer receipts (e.g. `۳ دی ۱۴۰۵`).
        JALALI_MONTH_NAME_DATE.find(text)?.let { match ->
            val day = match.groupValues[1].toIntOrNull() ?: return@let
            val monthName = match.groupValues[2]
            val month = PERSIAN_MONTHS[monthName] ?: return@let
            val year = match.groupValues[3].toIntOrNull() ?: return@let
            if (day in 1..JalaliCalendar.daysInMonth(year, month)) {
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
        // Prefer full HH:MM:SS timestamps (rarely appear in phone status bars).
        TIME_FULL_PATTERN.find(text)?.let { match ->
            val hh = match.groupValues[1].toIntOrNull()
            val mm = match.groupValues[2].toIntOrNull()
            val ss = match.groupValues[3].toIntOrNull()
            if (hh != null && mm != null && ss != null && hh in 0..23 && mm in 0..59 && ss in 0..59) {
                return "%02d:%02d:%02d".format(hh, mm, ss)
            }
        }
        // Next prefer HH:MM on lines carrying date/time labels to skip phone status-bar clocks.
        for (line in text.lines()) {
            if (!TIME_CONTEXT_LABEL.containsMatchIn(line)) continue
            TIME_SHORT_PATTERN.find(line)?.let { match ->
                val hh = match.groupValues[1].toIntOrNull()
                val mm = match.groupValues[2].toIntOrNull()
                if (hh != null && mm != null && hh in 0..23 && mm in 0..59) {
                    return "%02d:%02d".format(hh, mm)
                }
            }
        }
        val match = TIME_SHORT_PATTERN.find(text) ?: return null
        val hh = match.groupValues[1].toIntOrNull() ?: return null
        val mm = match.groupValues[2].toIntOrNull() ?: return null
        if (hh !in 0..23 || mm !in 0..59) return null
        return "%02d:%02d".format(hh, mm)
    }

    private fun extractTrackingCode(text: String): String? {
        val match = TRACKING_CODE.find(text) ?: return null
        val raw = match.groupValues[1].trim()
        return raw.takeIf { it.count { ch -> ch.isDigit() } >= 4 }
    }

    private fun extractReferenceCode(text: String, trackingCode: String?): String? {
        val match = REFERENCE_CODE.find(text) ?: return null
        val raw = match.groupValues[1].trim()
        return raw.takeIf { it.count { ch -> ch.isDigit() } >= 4 && it != trackingCode }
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

    private const val MIN_RECEIPT_RIALS = 1_000L

    private val AMOUNT_LABEL = Regex(
        """(مبلغ قابل پرداخت|قابل پرداخت|مبلغ کل|جمع کل|مبلغ تراکنش|مبلغ انتقال|مبلغ|وبلف|فپلغ|هبلغ|فتلغ|مبلع|ابلف|جمع|total|amount)""",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_AMOUNT = Regex("""(\d[\d,.\s]{0,18}\d|\d)\s*(ریال|تومان|تومن)""")
    private val BARE_NUMBER = Regex("""\d{1,3}(?:,\d{3})+|\d{4,12}""")
    private val JALALI_DATE_4 = Regex("""(14\d{2})[/\-](\d{1,2})[/\-](\d{1,2})""")
    private val JALALI_DATE_2 = Regex("""(?<!\d)(0\d|1\d)[/\-](\d{1,2})[/\-](\d{1,2})(?!\d)""")
    private val TIME_FULL_PATTERN = Regex("""(?<!\d)([01]?\d|2[0-3]):([0-5]\d):([0-5]\d)(?!\d)""")
    private val TIME_SHORT_PATTERN = Regex("""(?<!\d)([01]?\d|2[0-3]):([0-5]\d)(?!\d)""")
    private val TIME_CONTEXT_LABEL = Regex(
        """(زمان|تاریخ|ساعت|پایانه|فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند|14\d{2})"""
    )
    private val TRACKING_CODE = Regex(
        """(?:کد پیگیری|شماره پیگیری|پیگیری\s*/\s*مرجع|پیگیری|رهگیری|شماره مرجع|مرجع|rrn)\s*[:\-]?\s*(\d{4,20}(?:[/.\-]\d{1,6})?)""",
        RegexOption.IGNORE_CASE
    )
    private val REFERENCE_CODE = Regex(
        """(?:شماره مرجع|کد مرجع|مرجع|rrn|ref)\s*[:\-]?\s*(\d{4,20}(?:[/.\-]\d{1,6})?)""",
        RegexOption.IGNORE_CASE
    )
    private val MASKED_CARD = Regex("""\b\d{4}\s?\d{0,2}[\s\-]?[*xX#•]{2,6}[\s\-]?[*xX#•]{0,4}[\s\-]?\d{4}\b""")
    private val TERMINAL_ID = Regex(
        """(?:شماره پایانه|کد پایانه|پایانه|ترمینال|terminal)\s*[:\-]?\s*(\d{5,12})""",
        RegexOption.IGNORE_CASE
    )
    private val MERCHANT_LABEL = Regex(
        """(?:نام پذیرنده|پذیرنده|نام گیرنده|فروشگاه|مقصد|به نام)\s*[:\-]?\s*(.+)""",
        RegexOption.IGNORE_CASE
    )
    private val JALALI_MONTH_NAME_DATE = Regex(
        """(?<!\d)(\d{1,2})\s*(فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند)\s*(14\d{2})(?!\d)"""
    )
    private val PERSIAN_MONTHS = mapOf(
        "فروردین" to 1, "اردیبهشت" to 2, "خرداد" to 3,
        "تیر" to 4, "مرداد" to 5, "شهریور" to 6,
        "مهر" to 7, "آبان" to 8, "آذر" to 9,
        "دی" to 10, "بهمن" to 11, "اسفند" to 12
    )
    private val PERSIAN_NUMBER_WORDS = mapOf(
        "یک" to 1L, "دو" to 2L, "سه" to 3L, "چهار" to 4L, "پنج" to 5L,
        "شش" to 6L, "شیش" to 6L, "هفت" to 7L, "هشت" to 8L, "نه" to 9L,
        "ده" to 10L, "یازده" to 11L, "دوازده" to 12L, "سیزده" to 13L, "چهارده" to 14L,
        "پانزده" to 15L, "شانزده" to 16L, "هفده" to 17L, "هجده" to 18L, "نوزده" to 19L,
        "بیست" to 20L, "سی" to 30L, "چهل" to 40L, "پنجاه" to 50L,
        "شصت" to 60L, "هفتاد" to 70L, "هشتاد" to 80L, "نود" to 90L,
        "صد" to 100L, "یکصد" to 100L, "دویست" to 200L, "سیصد" to 300L,
        "چهارصد" to 400L, "پانصد" to 500L, "ششصد" to 600L, "هفتصد" to 700L,
        "هشتصد" to 800L, "نهصد" to 900L
    )
    private val PERSIAN_MULTIPLIERS = mapOf(
        "هزار" to 1_000L,
        "میلیون" to 1_000_000L,
        "میلیارد" to 1_000_000_000L
    )
}
