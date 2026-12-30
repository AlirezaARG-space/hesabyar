package ir.hesabyar.app.domain.ocr

import ir.hesabyar.app.domain.sms.SmsTextNormalizer
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import java.text.Normalizer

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
 * Precision-first pure-Kotlin extractor for Iranian digital transfer screenshots, bank receipts,
 * and POS slips.
 *
 * Design invariant: **never inject corrupted digits into the database.** Every amount and tracking
 * candidate is scanned line-by-line (never across newlines), filtered against known false-positive
 * contexts (balances, fees, discounts, daily limits, card numbers, IBAN/Shaba, phones, dates,
 * times, and terminal IDs), and rejected cleanly (`null`) whenever ambiguous.
 */
object ReceiptOcrParser {

    fun parse(rawText: String): ReceiptOcrResult {
        if (rawText.isBlank()) return ReceiptOcrResult(rawText = "")
        val lines = rawText.lines()
            .map(::normalizeLine)
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ReceiptOcrResult(rawText = "")

        val normalized = lines.joinToString("\n")
        val cardNumbers = collectFullCardNumbers(lines)
        val amountRials = extractAmountRials(lines, cardNumbers)
        val date = extractJalaliDate(normalized)
        val time = extractTime(normalized)
        val (primaryTracking, referenceRaw, txFallback) = extractTrackingAndReference(lines, cardNumbers)
        val effectiveTracking = primaryTracking ?: referenceRaw ?: txFallback
        val referenceCode = referenceRaw?.takeIf { it != effectiveTracking }
        val cardMasked = extractCardMasked(normalized)
        val terminalId = extractTerminalId(lines)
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

    private fun normalizeLine(rawLine: String): String {
        // NFKC folds Arabic presentation forms AND converts `﷼` (U+FDFC) into `ریال`.
        val folded = Normalizer.normalize(rawLine, Normalizer.Form.NFKC)
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')
            .replace('\u0640', '\u0000') // strip kashida (`ریـال` -> `ریال`)
            .replace("\u0000", "")
            .replace('٬', ',')
            .replace('،', ',')
            .replace('٫', ',')
        val base = SmsTextNormalizer.normalize(folded)
        return OCR_RIAL_TYPO.replace(base, "$1ریال").trim()
    }

    /** Collects all unmasked 16-digit card numbers present anywhere on the receipt. */
    private fun collectFullCardNumbers(lines: List<String>): Set<String> = buildSet {
        for (line in lines) {
            FULL_CARD_PATTERN.findAll(line).forEach { match ->
                val digits = match.value.filter { it.isDigit() }
                if (digits.length == 16) add(digits)
            }
        }
    }

    private fun extractAmountRials(lines: List<String>, cardNumbers: Set<String>): Long? {
        // Tier 0: Final payable amount strictly beats subtotal/gross total (`مبلغ کل` vs `مبلغ قابل پرداخت`).
        val tier0 = mutableListOf<Long>()
        for (line in lines) {
            if (!FINAL_PAYABLE_LABEL.containsMatchIn(line)) continue
            extractCurrencyAmountsFromLine(line, cardNumbers, respectExclusions = true)
                .forEach { tier0.add(it) }
        }
        tier0.maxOrNull()?.let { return it }

        // Tier 1: Primary transaction-amount label + explicit currency unit on the same line.
        val tier1 = mutableListOf<Long>()
        for (line in lines) {
            if (!PRIMARY_AMOUNT_LABEL.containsMatchIn(line)) continue
            extractCurrencyAmountsFromLine(line, cardNumbers, respectExclusions = true)
                .forEach { tier1.add(it) }
        }
        tier1.maxOrNull()?.let { return it }

        // Tier 2: Any amount label (including OCR typos) + explicit currency or label-anchored value.
        val tier2 = mutableListOf<Long>()
        for (line in lines) {
            if (!ANY_AMOUNT_LABEL.containsMatchIn(line)) continue
            val currencyHits = extractCurrencyAmountsFromLine(line, cardNumbers, respectExclusions = true)
            if (currencyHits.isNotEmpty()) {
                tier2.addAll(currencyHits)
            } else {
                extractLabelAnchoredBareAmount(line, cardNumbers)?.let { tier2.add(it) }
            }
        }
        tier2.maxOrNull()?.let { return it }

        // Tier 2b: Bank SMS/receipt transaction-type label + comma-grouped amount (e.g. `برداشت250,000,000`,
        // `واریز: 12,000,000+`, `پایا22,480,000+`, `خریداینترنتی:05,549,645-`, `کارت-1,250,000`,
        // and single-line Saderat `پایا: 2,750,000+ حساب: 61204 مانده: 18,320,500`).
        val tier2b = mutableListOf<Long>()
        for (line in lines) {
            for (segment in line.split(INLINE_FIELD_DELIMITER)) {
                val seg = segment.trim()
                if (seg.isEmpty()) continue
                TX_TYPE_GROUPED_AMOUNT.findAll(seg).forEach { m ->
                    val beforeMatch = seg.substring(0, m.range.first)
                    // Block `مانده قابل برداشت: ...`, `سقف انتقال: ...`, `کارمزد انتقال: ...` preceding the match.
                    if (NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(beforeMatch.takeLast(32))) return@forEach
                    val raw = parseAmountValue(m.groupValues[1], cardNumbers) ?: return@forEach
                    if (isReasonableAmountRials(raw)) tier2b.add(raw)
                }
            }
        }
        tier2b.maxOrNull()?.let { return it }

        // Tier 3a: Explicit currency amount immediately adjacent (i-1 or i+1) to a standalone amount label
        // (e.g. BluBank: `1,300,000 ریال` followed by `مبلغ انتقال`).
        val tier3Adjacent = mutableListOf<Long>()
        for (i in lines.indices) {
            if (!isStandaloneAmountLabel(lines[i])) continue
            for (neighbor in listOf(i - 1, i + 1)) {
                if (neighbor !in lines.indices) continue
                tier3Adjacent.addAll(
                    extractCurrencyAmountsFromLine(lines[neighbor], cardNumbers, respectExclusions = true)
                )
            }
        }
        tier3Adjacent.maxOrNull()?.let { return it }

        // Tier 3b: Any explicit currency amount line NOT tagged as balance/fee/tax/discount/limit.
        val tier3General = mutableListOf<Long>()
        for (line in lines) {
            tier3General.addAll(
                extractCurrencyAmountsFromLine(line, cardNumbers, respectExclusions = true)
            )
        }
        tier3General.maxOrNull()?.let { return it }

        // Tier 4: Standalone comma-grouped number immediately adjacent to a standalone amount label
        // (e.g. `مبلغ انتقال` followed by `1,300,000`).
        for (i in lines.indices) {
            if (!isStandaloneAmountLabel(lines[i])) continue
            val isToman = lines[i].contains("تومان") || lines[i].contains("تومن") ||
                lines[i].contains("irt", ignoreCase = true) ||
                lines[i].contains("toman", ignoreCase = true)
            for (neighbor in listOf(i + 1, i - 1)) {
                if (neighbor !in lines.indices) continue
                val candidate = lines[neighbor].trim()
                if (!STANDALONE_GROUPED_AMOUNT.matches(candidate)) continue
                parseAmountValue(candidate, cardNumbers)?.let { raw ->
                    val rials = if (isToman) safeMul10(raw) else raw
                    if (rials != null && isReasonableAmountRials(rials)) return rials
                }
            }
        }

        // Tier 4b: Standalone signed comma-grouped amount line (Pasargad / Resalat / Middle East Bank SMS:
        // `-15,000,000`, `+3,500,000`, `4,100,000-`). Never matches unsigned bare numbers or dates.
        for (line in lines) {
            val candidate = line.trim()
            if (!STANDALONE_SIGNED_GROUPED_AMOUNT.matches(candidate)) continue
            parseAmountValue(candidate, cardNumbers)?.let { raw ->
                if (isReasonableAmountRials(raw)) return raw
            }
        }

        // Tier 4c: Standalone fee-debit SMS fallback (ONLY when no other transaction amount exists
        // AND the line explicitly contains fee word + debit verb `برداشت|کسر|پرداخت` + `مبلغ`-anchored figure).
        // Ensures bare receipt traps like `کارمزد انتقال: 7,200 ریال` still safely return null.
        for (line in lines) {
            if (!FEE_ONLY_LINE.containsMatchIn(line) || !FEE_DEBIT_VERB.containsMatchIn(line)) continue
            FEE_MABLAGH_AMOUNT.find(line)?.let { m ->
                val raw = parseAmountValue(m.groupValues[1], cardNumbers) ?: return@let
                val unit = m.groupValues[2]
                val rials = if (unit.isNotEmpty()) toRials(raw, unit) else raw
                if (rials != null && isReasonableAmountRials(rials)) return rials
            }
        }

        // Tier 5: Persian written-words fallback (skipping balances/fees/limits).
        for (line in lines) {
            if (NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(line)) continue
            extractPersianWordAmountRials(line)?.let { return it }
        }
        return null
    }

    private fun isStandaloneAmountLabel(line: String): Boolean {
        if (NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(line)) return false
        if (!ANY_AMOUNT_LABEL.containsMatchIn(line)) return false
        // Must not carry digits of its own (other than rare noise) — pure label lines only.
        return line.none { it.isDigit() }
    }

    private fun extractCurrencyAmountsFromLine(
        line: String,
        cardNumbers: Set<String>,
        respectExclusions: Boolean
    ): List<Long> {
        val matches = mutableListOf<Pair<MatchResult, Pair<String, String>>>()
        CURRENCY_AMOUNT_SUFFIX.findAll(line).forEach { m ->
            matches.add(m to (m.groupValues[1] to m.groupValues[2]))
        }
        // Support unit-before-number produced by visual-to-logical BiDi reversal (`ریال 1,300,000`).
        CURRENCY_AMOUNT_PREFIX.findAll(line).forEach { m ->
            val overlaps = matches.any { (existing, _) ->
                m.range.first <= existing.range.last && m.range.last >= existing.range.first
            }
            if (!overlaps) {
                matches.add(m to (m.groupValues[2] to m.groupValues[1]))
            }
        }
        if (matches.isEmpty()) return emptyList()
        matches.sortBy { it.first.range.first }

        val lineHasExclusion = respectExclusions && NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(line)
        val singleCandidate = matches.size == 1

        val results = mutableListOf<Long>()
        var prevEnd = 0
        for (idx in matches.indices) {
            val (match, pair) = matches[idx]
            val (numStr, unitStr) = pair
            val nextStart = if (idx + 1 < matches.size) matches[idx + 1].first.range.first else line.length
            val rawPrefix = line.substring(prevEnd, match.range.first)
            val rawSuffix = line.substring((match.range.last + 1).coerceAtMost(line.length), nextStart)
            // Isolate fields separated by `؛`, `;`, or `|` so a neighboring `مانده:` never poisons a purchase amount.
            val prefix = rawPrefix.substringAfterLast('؛').substringAfterLast(';').substringAfterLast('|')
            val suffix = rawSuffix.substringBefore('؛').substringBefore(';').substringBefore('|')
            prevEnd = (match.range.last + 1).coerceAtMost(line.length)

            if (respectExclusions) {
                val cleanPrefix = AMOUNT_MODIFIER_PHRASE.replace(prefix, " ")
                val cleanSuffix = AMOUNT_MODIFIER_PHRASE.replace(suffix, " ")
                val excludedBefore = NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(cleanPrefix)
                val excludedAfter = NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(cleanSuffix) &&
                    !ANY_AMOUNT_LABEL.containsMatchIn(cleanPrefix)
                val lineWideBlocked = singleCandidate && lineHasExclusion &&
                    !INLINE_FIELD_DELIMITER.containsMatchIn(line) &&
                    !PRIMARY_AMOUNT_LABEL.containsMatchIn(cleanPrefix)
                if (excludedBefore || excludedAfter || lineWideBlocked) {
                    continue
                }
            }

            // Never accept digits that are immediately glued to a preceding slash/colon/letter (e.g. dates/codes/IBAN).
            if (isGluedToNonAmountToken(line, match.range)) continue

            val raw = parseAmountValue(numStr, cardNumbers) ?: continue
            val rials = toRials(raw, unitStr) ?: continue
            if (isReasonableAmountRials(rials)) {
                results.add(rials)
            }
        }
        return results
    }

    private fun extractLabelAnchoredBareAmount(line: String, cardNumbers: Set<String>): Long? {
        // If line explicitly specifies currency unit alongside a zero/unreadable amount (e.g. `مبلغ: 0 ریال`),
        // do NOT grab unrelated numbers (terminal ID, reference code, date, phone) later on the line!
        if (CURRENCY_UNIT_TOKEN.containsMatchIn(line) &&
            (CURRENCY_AMOUNT_SUFFIX.containsMatchIn(line) || CURRENCY_AMOUNT_PREFIX.containsMatchIn(line))
        ) {
            return null
        }

        val labelMatch = ANY_AMOUNT_LABEL.find(line) ?: return null
        val beforeLabel = line.substring(0, labelMatch.range.first)
        if (NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(beforeLabel) ||
            (NON_TRANSACTION_AMOUNT_LABEL.containsMatchIn(line) && !PRIMARY_AMOUNT_LABEL.containsMatchIn(line))
        ) {
            return null
        }

        val afterLabel = line.substring((labelMatch.range.last + 1).coerceAtMost(line.length))
        val anchorMatch = LABEL_ANCHORED_AMOUNT.find(afterLabel) ?: return null
        val numStr = anchorMatch.groupValues[1]

        // Reject Jalali years (e.g. `1405/10/03`), times (`15:01`), or trailing slashes.
        val absEnd = labelMatch.range.last + 1 + anchorMatch.range.last + 1
        val trailingChar = line.getOrNull(absEnd)
        if (trailingChar == '/' || trailingChar == ':' || trailingChar == '-') return null

        val raw = parseAmountValue(numStr, cardNumbers) ?: return null
        val digitsOnly = numStr.filter { it.isDigit() }
        if (!numStr.contains(',') && !numStr.contains('.') && !numStr.contains(' ')) {
            // Ungrouped bare numbers: reject Jalali years and suspiciously long non-amount IDs (>= 10 digits).
            if (digitsOnly.length == 4 && raw in 1390L..1450L) return null
            if (digitsOnly.length >= 10) return null
        }

        val unitHint = anchorMatch.value + " " + line.substring(0, (labelMatch.range.last + 1).coerceAtMost(line.length))
        val isToman = unitHint.contains("تومان") || unitHint.contains("تومن") ||
            unitHint.contains("irt", ignoreCase = true) || unitHint.contains("toman", ignoreCase = true)
        val rials = if (isToman) safeMul10(raw) else raw
        return rials?.takeIf(::isReasonableAmountRials)
    }

    private fun isGluedToNonAmountToken(line: String, range: IntRange): Boolean {
        val before = line.getOrNull(range.first - 1)
        val beforePrev = line.getOrNull(range.first - 2)
        if (before == '*') return true
        if ((before == '/' || before == ':' || before == '-') && beforePrev?.isDigit() == true) return true
        if (range.first > 0 && line[range.first - 1].isDigit()) return true
        return false
    }

    private fun parseAmountValue(numStr: String, cardNumbers: Set<String>): Long? {
        val cleaned = TRAILING_DECIMAL_ZERO.replace(numStr.trim(), "")
        // Reject non-zero decimal suffixes (not used in Rial/Toman receipts).
        val dotCount = cleaned.count { it == '.' }
        if (dotCount == 1 && !Regex("""^\d{1,3}\.\d{3}$""").matches(cleaned)) return null

        val digits = cleaned.filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 15) return null
        if (digits in cardNumbers) return null
        if (digits.length == 16 && hasIranianCardBin(digits)) return null
        if (MOBILE_PHONE_PATTERN.matches(digits)) return null

        return digits.toLongOrNull()
    }

    private fun isReasonableAmountRials(rials: Long): Boolean =
        rials in MIN_RECEIPT_RIALS..MAX_REASONABLE_RECEIPT_RIALS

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
        return rials?.takeIf(::isReasonableAmountRials)
    }

    private fun toRials(amount: Long, unit: String): Long? {
        val lower = unit.lowercase()
        val isToman = lower.contains("تومان") || lower.contains("تومن") ||
            lower == "irt" || lower == "toman" || lower == "tomans"
        return if (isToman) safeMul10(amount) else amount
    }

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

    private data class TrackingExtraction(
        val primaryTracking: String?,
        val referenceCode: String?,
        val txIdFallback: String?
    )

    private fun extractTrackingAndReference(
        lines: List<String>,
        cardNumbers: Set<String>
    ): TrackingExtraction {
        val primary = findCodeByLabel(lines, PRIMARY_TRACKING_LABEL, cardNumbers)
        val reference = findCodeByLabel(lines, REFERENCE_LABEL, cardNumbers)
        val txFallback = findCodeByLabel(lines, TX_ID_FALLBACK_LABEL, cardNumbers)
        return TrackingExtraction(
            primaryTracking = primary,
            referenceCode = reference,
            txIdFallback = txFallback
        )
    }

    private fun findCodeByLabel(
        lines: List<String>,
        labelPattern: Regex,
        cardNumbers: Set<String>
    ): String? {
        // 1. Same-line match (highest precision).
        for (line in lines) {
            val match = labelPattern.find(line) ?: continue
            val after = line.substring((match.range.last + 1).coerceAtMost(line.length))
            extractValidCodeFromText(after, cardNumbers)?.let { return it }
            // Handle reversed visual-order line (`811189021916 شماره مرجع`).
            val before = line.substring(0, match.range.first)
            if (before.isNotBlank() && !after.any { it.isDigit() }) {
                extractValidCodeFromText(before, cardNumbers)?.let { return it }
            }
        }
        // 2. Adjacent-line match for stacked digital screenshot cards (only pure label lines).
        for (i in lines.indices) {
            val line = lines[i]
            val match = labelPattern.find(line) ?: continue
            val leftover = TRACKING_QUALIFIERS.replace(line.removeRange(match.range), " ")
                .trim(':', '-', '—', '/', '(', ')', ' ', '\t')
            if (leftover.any { it.isDigit() }) continue
            if (leftover.length > 8) continue
            for (neighbor in listOf(i + 1, i - 1)) {
                if (neighbor !in lines.indices) continue
                val candidate = lines[neighbor].trim()
                if (!STANDALONE_TRACKING_LINE.matches(candidate)) continue
                sanitizeAndValidateTracking(candidate, candidate, 0..candidate.lastIndex, cardNumbers)
                    ?.let { return it }
            }
        }
        return null
    }

    private fun extractValidCodeFromText(fragment: String, cardNumbers: Set<String>): String? {
        for (match in TRACKING_VALUE_PATTERN.findAll(fragment)) {
            val raw = match.groupValues[1]
            sanitizeAndValidateTracking(raw, fragment, match.range, cardNumbers)?.let { return it }
        }
        return null
    }

    private fun sanitizeAndValidateTracking(
        raw: String,
        context: String,
        matchRange: IntRange,
        cardNumbers: Set<String>
    ): String? {
        val trimmed = raw.trim().replace(Regex("""[ \t]*([/.\-])[ \t]*"""), "$1")
        // Strip trailing separator artifacts.
        val cleaned = trimmed.trimEnd('/', '.', '-', '_')
        if (cleaned.isEmpty()) return null

        // Only digits and allowed tracking symbols.
        if (cleaned.any { it !in '0'..'9' && it !in "/.-_#" }) return null

        val digits = cleaned.filter { it.isDigit() }
        if (digits.length !in 4..40) return null

        // Reject Jalali years (e.g. 1405).
        if (digits.length == 4 && digits.toLongOrNull() in 1390L..1450L) return null

        // Reject dates like `1405/10/03`, `1405/10`, `05/10/05`, `1405-10-03`.
        if (DATE_LIKE_TRACKING.matches(cleaned)) return null
        val after = context.substring((matchRange.last + 1).coerceAtMost(context.length))
        val before = context.substring(0, matchRange.first)
        if (Regex("""^[/\-]\d{1,2}\b""").containsMatchIn(after) && Regex("""^(?:13|14)\d{2}[/\-]\d{1,2}$""").matches(cleaned)) {
            return null
        }

        // Reject times (`HH:MM` or `HH:MM:SS`) without rejecting compact `پیگیری:123456`.
        if (Regex("""^:\d""").containsMatchIn(after) || Regex("""\d:$""").containsMatchIn(before)) return null

        // Reject comma-formatted currency amounts (`1,300,000` or `1,300` before `,000`) or numbers followed by currency units.
        if (Regex("""^,\d{3}""").containsMatchIn(after)) return null
        if (Regex("""\d,$""").containsMatchIn(before)) return null
        if (Regex("""^[ \t]*(?:ریال|تومان|تومن|irr|irt|rial|toman)\b""", RegexOption.IGNORE_CASE).containsMatchIn(after)) {
            return null
        }

        // Reject IBAN / Shaba codes (`IR` prefix or explicit Shaba/IBAN context) without blocking
        // 22–40 digit labeled Iranian interbank/Paya/Mehr Iran tracking codes.
        if (Regex("""IR[ \t]*$""", RegexOption.IGNORE_CASE).containsMatchIn(before)) return null
        if (digits.length == 24 && Regex("""(?:شبا|iban)""", RegexOption.IGNORE_CASE).containsMatchIn(before)) return null

        // Reject Iranian mobile phone numbers (`09xxxxxxxxx` / `989xxxxxxxxx`).
        if (MOBILE_PHONE_PATTERN.matches(digits)) return null

        // Reject unmasked 16-digit Iranian bank card numbers.
        if (digits.length == 16 && (digits in cardNumbers || hasIranianCardBin(digits))) return null

        // Reject either half of a dashed 16-digit card number (`6104-3387-1234-5678`).
        if (Regex("""^\d{4}[/\-]\d{4}$""").matches(cleaned) &&
            (Regex("""^[/\-]\d{4}[/\-]\d{4}\b""").containsMatchIn(after) ||
                Regex("""\d{4}[/\-]\d{4}[/\-]$""").containsMatchIn(before))
        ) {
            return null
        }

        // Reject masked card fragments (`6219` right before `86**`).
        if (Regex("""^[*xX#•]""").containsMatchIn(after.trimStart())) return null

        return cleaned.take(40)
    }

    private fun extractCardMasked(text: String): String? {
        MASKED_CARD.find(text)?.let { match ->
            return match.value.replace(Regex("""\s+"""), "")
        }
        return null
    }

    private fun extractTerminalId(lines: List<String>): String? {
        for (line in lines) {
            val match = TERMINAL_ID.find(line) ?: continue
            return match.groupValues[1].filter { it.isDigit() }.takeIf { it.length in 5..12 }
        }
        return null
    }

    private fun extractMerchantName(lines: List<String>): String? {
        for (line in lines) {
            val match = MERCHANT_LABEL.find(line) ?: continue
            val value = match.groupValues[1].trim().trim(':', '-', '—', ' ')
            if (value.length >= 2) return value.take(60)
        }
        return null
    }

    private fun hasIranianCardBin(digits16: String): Boolean =
        digits16.take(4) in IRANIAN_CARD_BINS

    private const val MIN_RECEIPT_RIALS = 1_000L
    private const val MAX_REASONABLE_RECEIPT_RIALS = 100_000_000_000_000L // 10 trillion Tomans safety cap

    private val IRANIAN_CARD_BINS = setOf(
        "5022", "5028", "5029", "5041", "5047", "5054", "5057", "5058", "5076",
        "5859", "5892", "5894", "6037", "6062", "6063", "6104", "6219", "6221",
        "6273", "6274", "6276", "6277", "6278", "6279", "6280", "6362", "6367",
        "6369", "6391", "6392", "6393", "6395", "6396", "9919"
    )

    // Verified real ketab-ocr v10 confusions: `ر بال`, `ر یال`, `ربال`, `رپال`, `رئال`, `لایر`.
    private val OCR_RIAL_TYPO = Regex("""(\d[ \t]*)(?:ر[ \t]*بال|ر[ \t]*یال|رپال|رئال|لایر)""")
    private val TRAILING_DECIMAL_ZERO = Regex("""\.0{1,2}$""")
    private val MOBILE_PHONE_PATTERN = Regex("""^(?:0|98)9\d{9}$""")
    private val FULL_CARD_PATTERN = Regex("""(?<!\d)\d{4}[ \t\-]?\d{4}[ \t\-]?\d{4}[ \t\-]?\d{4}(?!\d)""")
    private val DATE_LIKE_TRACKING = Regex(
        """^(?:(?:13|14)\d{2}[/\-.](?:0?[1-9]|1[0-2])(?:[/\-.](?:0?[1-9]|[12]\d|3[01]))?|(?:0\d|1\d)[/\-.](?:0?[1-9]|1[0-2])[/\-.](?:0?[1-9]|[12]\d|3[01]))$"""
    )

    private val INLINE_FIELD_DELIMITER = Regex("""[؛;|]""")
    private val FINAL_PAYABLE_LABEL = Regex(
        """(مبلغ قابل [پیب]رداخت|قابل [پیب]رداخت|مبلغ [پیب]رداختی|مبلغ پرداخت شده|مبلغ قابل واریز|مبلغ نهایی|جمع نهایی|grand[ \t]+total|total[ \t]+payable|payable[ \t]+amount|final[ \t]+amount|net[ \t]+amount)""",
        RegexOption.IGNORE_CASE
    )
    private val PRIMARY_AMOUNT_LABEL = Regex(
        """(مبلغ قابل [پیب]رداخت|قابل [پیب]رداخت|مبلغ نهایی|جمع نهایی|مبلغ انتقال|مبلغ تراکنش|مبلغ کل|جمع کل|مبلغ واریزی?|مبلغ برداشتی?|مبلغ حواله|مبلغ [پیب]رداختی?|مبلغ خرید|مبلغ قبض|مبلغ شارژ|total payable|payable amount|transfer amount|transaction amount|final amount|total|amount)""",
        RegexOption.IGNORE_CASE
    )
    private val ANY_AMOUNT_LABEL = Regex(
        """(مبلغ قابل [پیب]رداخت|قابل [پیب]رداخت|مبلغ نهایی|جمع نهایی|مبلغ کل|جمع کل|مبلغ تراکنش|مبلغ انتقال|مبلغ واریزی?|مبلغ برداشتی?|مبلغ حواله|مبلغ [پیب]رداختی?|مبلغ خرید|مبلغ قبض|مبلغ شارژ|مبلغ|وبلف|فپلغ|هبلغ|فتلغ|مبلع|ابلف|جمع|total|amount)""",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_MODIFIER_PHRASE = Regex(
        """(?:با|پس از|بعد از|بدون|شامل|کسر)[ \t]+(?:تخفیف|کارمزد|مالیات(?:[ \t]+بر[ \t]+ارزش[ \t]+افزوده)?|ارزش[ \t]+افزوده)"""
    )
    private val NON_TRANSACTION_AMOUNT_LABEL = Regex(
        """(مانده حساب|مانده کارت|مانده قابل برداشت|مانده|موجودی قابل برداشت|موجودی فعلی|موجودی|کارمزد انتقال|کارمزد|کمیسیون|مالیات بر ارزش افزوده|مالیات|ارزش افزوده|تخفیف|معادل|سقف انتقال|سقف روزانه|سقف|بدهی|مبلغ قسط|قسط بعدی|جریمه|balance|available|fee|commission|vat|tax|discount|equivalent|limit|cashback|remaining)""",
        RegexOption.IGNORE_CASE
    )
    private val FEE_ONLY_LINE = Regex("""(?:کارمزد|کمیسیون|fee|commission)""", RegexOption.IGNORE_CASE)
    private val FEE_DEBIT_VERB = Regex("""(?:برداشت|کسر|پرداخت)""")
    private val FEE_MABLAGH_AMOUNT = Regex(
        """(?:به[ \t]+)?مبلغ[ \t]*[:\-=]?[ \t]*(\d{1,3}(?:[,.]\d{3})+|\d{4,12})(?:\.0{1,2})?[ \t]*(ریال|تومان|تومن|irr|irt|rial|toman)?""",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_UNIT_TOKEN = Regex("""(ریال|تومان|تومن|irr|irt|rial|toman)""", RegexOption.IGNORE_CASE)
    private val CURRENCY_AMOUNT_SUFFIX = Regex(
        """(\d{1,3}(?:[,.][ \t]?\d{3})+|\d{1,3}(?:[ \t]\d{3})+|\d{1,12})(?:\.0{1,2})?[ \t]*(ریال|تومان|تومن|irr|irt|rial|toman)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_AMOUNT_PREFIX = Regex(
        """(?<!\p{L})(ریال|تومان|تومن|irr|irt|rial|toman)[ \t]*[:\-]?[ \t]*(\d{1,3}(?:[,.][ \t]?\d{3})+|\d{1,3}(?:[ \t]\d{3})+|\d{1,12})(?:\.0{1,2})?""",
        RegexOption.IGNORE_CASE
    )
    private val LABEL_ANCHORED_AMOUNT = Regex(
        """^[ \t]*(?:\(?[ \t]*(?:به[ \t]+)?(?:ریال|تومان|تومن|irr|irt|rial|toman)[ \t]*\)?)?[ \t]*[:\-=]?[ \t]*[+\-]?(\d{1,3}(?:[,.]\d{3})+|\d{4,12})(?:\.0{1,2})?""",
        RegexOption.IGNORE_CASE
    )
    private val TX_TYPE_GROUPED_AMOUNT = Regex(
        """(?:بازپرداخت[ \t]*/[ \t]*واریز|پایانه[ \t]+فروش|خرید[ \t]*(?:اینترنتی|شتابی)?|برداشت|واریز|پرداختی?|انتقال|پایا|ساتنا|پل|سود|کارت)[ \t]*[:\-+]?[ \t]*[+\-]?(\d{1,3}(?:,\d{3})+)(?:[+\-])?(?!\d)""",
        RegexOption.IGNORE_CASE
    )
    private val STANDALONE_GROUPED_AMOUNT = Regex("""^\d{1,3}(?:,\d{3})+$""")
    private val STANDALONE_SIGNED_GROUPED_AMOUNT = Regex(
        """^(?:[+\-]\d{1,3}(?:,\d{3})+|\d{1,3}(?:,\d{3})+[+\-])$"""
    )

    // Accounts for verified ketab-ocr dot confusions (`پیگیری`->`ییگیری`/`بیکیری`, `شاپرک`->`شایرک`, `مرجع`->`مرجم`, `tracking`->`trackinq`).
    private val PRIMARY_TRACKING_LABEL = Regex(
        """(?:کد [پیب]ی[گک]یری|شماره [پیب]ی[گک]یری شا[پی]رک|شماره [پیب]ی[گک]یری|شناسه [پیب]ی[گک]یری|[پیب]ی[گک]یری[ \t]*/[ \t]*مرج[عم]|کد ره[گک]یری|شماره ره[گک]یری|شماره ارجاع|کد ارجاع|شناسه ارجاع|شناسه یکتای[ \t]+تراکنش|شناسه یکتا|کد یکتای[ \t]+تراکنش|کد یکتا|[پیب]ی[گک]یری|ره[گک]یری|trackin[gq](?:[ \t]*(?:code|no|num|number|id))?|trace(?:[ \t]*(?:no|num|number))?)""",
        RegexOption.IGNORE_CASE
    )
    private val REFERENCE_LABEL = Regex(
        """(?:شماره مرج[عم]|کد مرج[عم]|شناسه مرج[عم]|مرج[عم]|rrn|ref(?:erence)?(?:[ \t]*(?:code|no|num|number|id))?)""",
        RegexOption.IGNORE_CASE
    )
    private val TX_ID_FALLBACK_LABEL = Regex(
        """(?:شماره تراکنش|کد تراکنش|شناسه تراکنش|transaction[ \t]*(?:id|no|num|number))""",
        RegexOption.IGNORE_CASE
    )
    private val TRACKING_QUALIFIERS = Regex(
        """(?:تراکنش|انتقال|وجه|واریز|پرداخت|بانکی|بین|شاپرک|پایا|ساتنا|پل|شتاب|بانک|مرکزی|مرجع|ارجاع|rrn|pos|code|no|number|id)""",
        RegexOption.IGNORE_CASE
    )
    private val TRACKING_VALUE_PATTERN = Regex(
        """(?<![\dA-Za-z])(\d{4,40}(?:[ \t]*[/.\-][ \t]*\d{1,12})?)(?![\d])"""
    )
    private val STANDALONE_TRACKING_LINE = Regex("""^\d{4,40}(?:[ \t]*[/.\-][ \t]*\d{1,12})?$""")

    private val JALALI_DATE_4 = Regex("""(14\d{2})[/\-.](\d{1,2})[/\-.](\d{1,2})""")
    private val JALALI_DATE_2 = Regex("""(?<!\d)(0\d|1\d)[/\-](\d{1,2})[/\-](\d{1,2})(?!\d)""")
    private val TIME_FULL_PATTERN = Regex("""(?<!\d)([01]?\d|2[0-3]):([0-5]\d):([0-5]\d)(?!\d)""")
    private val TIME_SHORT_PATTERN = Regex("""(?<!\d)([01]?\d|2[0-3]):([0-5]\d)(?!\d)""")
    private val TIME_CONTEXT_LABEL = Regex(
        """(زمان|تاریخ|ساعت|پایانه|فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند|14\d{2})"""
    )
    private val MASKED_CARD = Regex("""\b\d{4}\s?\d{0,2}[\s\-]?[*xX#•]{2,6}[\s\-]?[*xX#•]{0,4}[\s\-]?\d{4}\b""")
    private val TERMINAL_ID = Regex(
        """(?:شماره پایانه|کد پایانه|پایانه|ترمینال|terminal)[ \t]*[:\-]?[ \t]*(\d{5,12})""",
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
