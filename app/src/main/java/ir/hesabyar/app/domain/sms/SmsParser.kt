package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.ParsedTransaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import java.security.MessageDigest

/**
 * Pure-Kotlin parser for Iranian bank transaction SMS.
 *
 * Design rules:
 * - Never throw on malformed input; return `null` instead.
 * - Never log or expose the SMS body outside this object.
 * - Amounts are always returned in **Rials**; Toman messages are multiplied by 10.
 * - A message must contain a currency-adjacent amount and a recognisable transaction
 *   direction, otherwise it is ignored (promotions, OTPs, balance-only notices).
 */
object SmsParser {

    fun parse(sender: String, body: String, receivedAt: Long): ParsedTransaction? {
        if (body.isBlank()) return null

        val text = SmsTextNormalizer.normalize(body)
        if (text.length < 4) return null
        if (isPromotional(text)) return null

        val balance = findBalance(text)
        val selected = selectAmount(text, balance?.second) ?: return null
        if (selected.amount.valueRials <= 0L) return null
        if (isNegated(text, selected.amount.start)) return null

        val type = detectType(text, selected.label) ?: return null
        val bankName = detectBank(sender, text)
        val lastFour = extractLastFour(text)
        val date = extractTimestamp(text, receivedAt)

        val hash = sha256(
            buildString {
                append(sender.trim())
                append('|')
                append(text)
                append('|')
                append(date.timestamp / HASH_WINDOW_MS)
            },
        )

        var confidence = 0.45f
        if (bankName != null) confidence += 0.20f
        if (balance != null) confidence += 0.15f
        if (lastFour != null) confidence += 0.10f
        if (date.fromMessage) confidence += 0.10f

        return ParsedTransaction(
            amountRials = selected.amount.valueRials,
            type = type,
            timestamp = date.timestamp,
            bankName = bankName,
            sender = sender.trim(),
            lastFour = lastFour,
            balanceRials = balance?.first,
            rawBody = body,
            hash = hash,
            confidence = confidence.coerceAtMost(1f),
        )
    }

    // ---------------------------------------------------------------- amounts

    private data class AmountMatch(
        val valueRials: Long,
        val currency: String,
        val start: Int,
        val end: Int,
    )

    private data class SelectedAmount(
        val amount: AmountMatch,
        val label: String?,
        val score: Int,
    )

    private fun findCurrencyAmounts(text: String): List<AmountMatch> =
        CURRENCY_AMOUNT.findAll(text).mapNotNull { match ->
            val raw = match.groupValues[1].filter { it.isDigit() }.toLongOrNull()
                ?: return@mapNotNull null
            val currency = match.groupValues[2]
            val rials = toRials(raw, currency) ?: return@mapNotNull null
            AmountMatch(rials, currency, match.range.first, match.range.last + 1)
        }.toList()

    private fun findBalance(text: String): Pair<Long, IntRange>? {
        val match = BALANCE.findAll(text).firstOrNull { candidate ->
            // "افزایش موجودی: ..." / "کاهش موجودی: ..." describe the transaction itself,
            // not a running balance, so they must not swallow the amount.
            val prefix = text.substring(maxOf(0, candidate.range.first - 12), candidate.range.first)
            !prefix.contains("افزایش") && !prefix.contains("کاهش") &&
                !prefix.contains("واریز") && !prefix.contains("برداشت")
        } ?: return null
        val raw = match.groupValues[1].filter { it.isDigit() }.toLongOrNull() ?: return null
        val rials = toRials(raw, match.groupValues[2]) ?: return null
        if (rials <= 0L) return null
        return rials to match.range
    }

    private fun selectAmount(text: String, balanceRange: IntRange?): SelectedAmount? {
        val candidates = findCurrencyAmounts(text)
            .filterNot { amount -> balanceRange != null && overlaps(amount, balanceRange) }
            .filter { it.valueRials > 0L }
        if (candidates.isEmpty()) return null

        val scored = candidates.map { amount ->
            val labelBefore = labelNear(text, amount.start - 1, before = true)
            val labelAfter = labelNear(text, amount.end, before = false)
            val label = labelBefore ?: labelAfter
            val score = when {
                labelBefore != null -> 100 + labelBefore.length
                labelAfter != null -> 50 + labelAfter.length
                else -> 0
            }
            SelectedAmount(amount, label, score)
        }

        return scored
            .sortedWith(compareByDescending<SelectedAmount> { it.score }.thenBy { it.amount.start })
            .firstOrNull()
    }

    private fun overlaps(amount: AmountMatch, range: IntRange): Boolean =
        amount.start <= range.last && amount.end > range.first

    private fun labelNear(text: String, index: Int, before: Boolean): String? {
        val safeIndex = index.coerceIn(0, text.length)
        val window = if (before) {
            text.substring(maxOf(0, safeIndex - LABEL_WINDOW), safeIndex)
        } else {
            text.substring(safeIndex, minOf(text.length, safeIndex + LABEL_WINDOW))
        }
        return AMOUNT_LABELS
            .filter { window.contains(it) }
            .maxByOrNull { it.length }
    }

    private fun isNegated(text: String, start: Int): Boolean {
        val prefix = text.substring(maxOf(0, start - 3), start)
        return prefix.contains('-') || prefix.contains('−') || prefix.contains("منفی")
    }

    private fun toRials(value: Long, currency: String): Long? = when (currency) {
        "تومان", "تومن" -> if (value > Long.MAX_VALUE / 10L) null else value * 10L
        else -> value
    }

    // ------------------------------------------------------------------- type

    private fun detectType(text: String, amountLabel: String?): TransactionType? {
        val expense = EXPENSE_KEYWORDS.entries.sumOf { (keyword, weight) ->
            if (text.contains(keyword)) weight else 0
        }
        val income = INCOME_KEYWORDS.entries.sumOf { (keyword, weight) ->
            if (text.contains(keyword)) weight else 0
        }

        return when {
            expense > income -> TransactionType.EXPENSE
            income > expense -> TransactionType.INCOME
            amountLabel in EXPENSE_LABELS -> TransactionType.EXPENSE
            amountLabel in INCOME_LABELS -> TransactionType.INCOME
            else -> null
        }
    }

    // ------------------------------------------------------------------- bank

    private fun detectBank(sender: String, text: String): String? {
        BankSmsSenders.nameFor(sender)?.let { return it }

        IranianBanks.all
            .firstOrNull { text.contains(it.nameFa) }
            ?.let { return it.nameFa }

        IranianBanks.all
            .firstOrNull { text.contains(it.nameEn, ignoreCase = true) }
            ?.let { return it.nameFa }

        val card = CARD_16.find(text)?.value
        return card?.let { IranianBanks.detect(it)?.nameFa }
    }

    // ------------------------------------------------------------------ hints

    private fun extractLastFour(text: String): String? {
        MASKED_DIGITS.find(text)?.let { match ->
            val trailing = match.groupValues[2].filter { it.isDigit() }
            if (trailing.length >= 2) return trailing.takeLast(4)
        }

        ACCOUNT_LABEL.find(text)?.let { match ->
            val digits = match.groupValues[1].filter { it.isDigit() }
            if (digits.length >= 2) return digits.takeLast(4)
        }
        return null
    }

    private data class ParsedDate(val timestamp: Long, val fromMessage: Boolean)

    private fun extractTimestamp(text: String, fallback: Long): ParsedDate {
        val match = JALALI_DATE.find(text) ?: return ParsedDate(fallback, fromMessage = false)
        val values = match.groupValues
        val year = values[1].toIntOrNull() ?: return ParsedDate(fallback, false)
        val month = values[2].toIntOrNull() ?: return ParsedDate(fallback, false)
        val day = values[3].toIntOrNull() ?: return ParsedDate(fallback, false)
        if (year !in 1300..1500 || month !in 1..12) return ParsedDate(fallback, false)
        if (day !in 1..JalaliCalendar.daysInMonth(year, month)) return ParsedDate(fallback, false)

        val hour = values[4].toIntOrNull()?.coerceIn(0, 23) ?: 0
        val minute = values[5].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val second = values[6].toIntOrNull()?.coerceIn(0, 59) ?: 0

        val startOfDay = JalaliDate(year, month, day).startOfDayMillis()
        return ParsedDate(
            timestamp = startOfDay + hour * 3_600_000L + minute * 60_000L + second * 1_000L,
            fromMessage = true,
        )
    }

    // -------------------------------------------------------------- filtering

    private fun isPromotional(text: String): Boolean {
        val hasPromo = PROMO_KEYWORDS.any { text.contains(it) }
        if (!hasPromo) return false
        return TRANSACTION_KEYWORDS.none { text.contains(it) }
    }

    // ------------------------------------------------------------------- hash

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            digest.forEach { byte ->
                val value = byte.toInt() and 0xFF
                append(HEX[value ushr 4])
                append(HEX[value and 0x0F])
            }
        }
    }

    // ---------------------------------------------------------------- constants

    private const val HASH_WINDOW_MS = 60_000L
    private const val LABEL_WINDOW = 48
    private const val HEX = "0123456789abcdef"

    // Dots are also accepted as thousands separators: "1.234.567 ریال" is common.
    private val CURRENCY_AMOUNT = Regex("""(\d(?:[\d,.\s]*\d)?)\s*(ریال|تومان|تومن)""")

    private val BALANCE = Regex(
        """(?:مانده|موجودی|باقیمانده)(?:\s*(?:حساب|کارت))?(?:\s*شما)?""" +
            """(?:\s*(?:قابل\s*برداشت|قابل\s*استفاده|در\s*دسترس))?""" +
            """\s*[:=]?\s*(\d(?:[\d,.\s]*\d)?)\s*(ریال|تومان|تومن)""",
    )

    private val JALALI_DATE = Regex(
        """(\d{4})\s*[/\-.]\s*(\d{1,2})\s*[/\-.]\s*(\d{1,2})(?:\s+(\d{1,2}):(\d{2})(?::(\d{2}))?)?""",
    )

    private val CARD_16 = Regex("""(?<!\d)\d{16}(?!\d)""")

    private val MASKED_DIGITS = Regex("""(\d{2,8})[\s.\u2026*xX•\-]{2,}(\d{2,6})""")

    private val ACCOUNT_LABEL = Regex(
        """(?:حساب|کارت)\s*(?:شماره)?\s*[:=]?\s*(\d{4,26})""",
    )

    private val AMOUNT_LABELS = listOf(
        "انتقال وجه",
        "برداشت وجه",
        "واریز وجه",
        "خرید اینترنتی",
        "پرداخت اینترنتی",
        "کارت به کارت",
        "مبلغ",
        "برداشت",
        "واریز",
        "خرید",
        "پرداخت",
        "کسر",
        "افزایش",
        "سود",
        "دریافت",
        "بستانکار",
        "بدهکار",
    )

    private val EXPENSE_LABELS = setOf("برداشت", "خرید", "پرداخت", "کسر", "بدهکار")
    private val INCOME_LABELS = setOf("واریز", "افزایش", "سود", "دریافت", "بستانکار")

    private val EXPENSE_KEYWORDS = mapOf(
        "برداشت" to 3,
        "خرید" to 3,
        "کسر" to 3,
        "پرداخت" to 2,
        "انتقال از" to 2,
        "بدهکار" to 2,
        "کاهش" to 1,
        "هزینه" to 1,
        "کارمزد" to 1,
        "از حساب" to 1,
    )

    private val INCOME_KEYWORDS = mapOf(
        "واریز" to 3,
        "افزایش" to 2,
        "سود" to 2,
        "انتقال به" to 2,
        "بستانکار" to 2,
        "دریافت" to 2,
        "درآمد" to 2,
        "عودت" to 2,
        "برگشت" to 2,
        "بازگشت وجه" to 2,
        "حقوق" to 2,
        "یارانه" to 2,
        "به حساب" to 1,
    )

    private val PROMO_KEYWORDS = listOf(
        "تخفیف",
        "جشنواره",
        "قرعه",
        "برنده",
        "هدیه",
        "کد تخفیف",
        "لغو11",
        "لغو 11",
        "تبلیغ",
        "فروش ویژه",
        "اعتبار ویژه",
        "وام",
        "لیزینگ",
        "بیمه",
        "ثبت نام",
        "ثبت‌نام",
        "لینک",
        "http",
        "www",
        "کلیک",
        "دانلود",
        "رمز پویا",
        "رمز یکبار مصرف",
    )

    private val TRANSACTION_KEYWORDS = listOf(
        "برداشت",
        "واریز",
        "کسر",
        "مانده",
        "موجودی",
        "تراکنش",
        "خرید از",
        "پرداخت",
        "انتقال وجه",
    )
}
