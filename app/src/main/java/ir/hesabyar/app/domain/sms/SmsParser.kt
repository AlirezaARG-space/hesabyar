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

        val balance = findBalance(text) ?: findBareBalance(text)
        val selected = selectAmount(text, balance?.second)
            ?: selectBareAmount(text, balance?.second)
            ?: selectSignedAmount(text, balance?.second)
            ?: return null
        if (selected.amount.valueRials <= 0L) return null
        if (isNegated(text, selected.amount.start)) return null

        val type = detectType(text, selected.label, selected.sign) ?: return null
        val bankName = detectBank(sender, text)
        val accountSuffix = extractAccountSuffix(text)
        val lastFour = extractLastFour(text, accountSuffix)
        val date = extractTimestamp(text, receivedAt)
        val paymentMethodHint = detectPaymentMethod(text)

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
        if (accountSuffix != null) confidence += 0.05f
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
            accountSuffix = accountSuffix,
            signProvided = selected.sign != null,
            paymentMethodHint = paymentMethodHint,
        )
    }

    /**
     * Infers an obvious payment/receipt method from normalised SMS wording. Ambiguous messages
     * (plain «خرید», plain «انتقال») return null so the user is never mislabelled.
     */
    private fun detectPaymentMethod(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("کارت به کارت") ||
                lower.contains("کارت‌به‌کارت") ||
                lower.contains("کارت به کار") ||
                lower.contains("c2c") -> ir.hesabyar.app.domain.model.DefaultPaymentMethods.CARD_TO_CARD

            lower.contains("کارتخوان") ||
                lower.contains("کارت خوان") ||
                lower.contains("پوز") ||
                lower.contains("پایانه فروش") ||
                lower.contains("پایانه") ||
                POS_WORD.containsMatchIn(lower) -> ir.hesabyar.app.domain.model.DefaultPaymentMethods.POS

            lower.contains("پایا") ||
                lower.contains("ساتنا") ||
                lower.contains("حواله پل") ||
                lower.contains("شبا") -> ir.hesabyar.app.domain.model.DefaultPaymentMethods.BANK_TRANSFER

            else -> null
        }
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
        val sign: Char?,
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
        val match = BALANCE.findAll(text).firstOrNull { isRealBalance(text, it) } ?: return null
        val raw = match.groupValues[2].filter { it.isDigit() }.toLongOrNull() ?: return null
        val rials = toRials(raw, match.groupValues[4]) ?: return null
        val negative = match.groupValues[1].isNotEmpty() ||
            match.groupValues[3].isNotEmpty() ||
            match.groupValues[5].isNotEmpty()
        return (if (negative) -rials else rials) to match.range
    }

    /**
     * Bank Melli and several other banks print `مانده: 320,791,083` with no currency
     * unit; those amounts are in Rials, like the transaction amount on the line above.
     */
    private fun findBareBalance(text: String): Pair<Long, IntRange>? {
        val match = BARE_BALANCE.findAll(text).firstOrNull { isRealBalance(text, it) } ?: return null
        val raw = match.groupValues[2].filter { it.isDigit() }.toLongOrNull() ?: return null
        val negative = match.groupValues[1].isNotEmpty() || match.groupValues[3].isNotEmpty()
        return (if (negative) -raw else raw) to match.range
    }

    private fun isRealBalance(text: String, match: MatchResult): Boolean {
        // "افزایش موجودی: ..." / "کاهش موجودی: ..." describe the transaction itself,
        // not a running balance, so they must not swallow the amount.
        val prefix = text.substring(maxOf(0, match.range.first - 12), match.range.first)
        return !prefix.contains("افزایش") && !prefix.contains("کاهش") &&
            !prefix.contains("واریز") && !prefix.contains("برداشت")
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
            SelectedAmount(amount, label, signAfter(text, amount.end), score)
        }

        return scored
            .sortedWith(compareByDescending<SelectedAmount> { it.score }.thenBy { it.amount.start })
            .firstOrNull()
    }

    /**
     * Fallback for messages that omit the currency unit. The value is treated as Rials —
     * the convention used by Iranian bank SMS — and only numbers attached to a known
     * transaction label qualify, so dates, card/account numbers and balances stay out.
     */
    private fun selectBareAmount(text: String, balanceRange: IntRange?): SelectedAmount? {
        for (match in BARE_AMOUNT.findAll(text)) {
            val digits = match.groupValues[2].filter { it.isDigit() }
            if (digits.length < 3) continue
            // `برداشت 1403/08/12` names a date, not an amount.
            if (looksLikeDateTail(text, match.range.last + 1)) continue
            val value = digits.toLongOrNull() ?: continue
            if (value <= 0L) continue
            val overlapsBalance = balanceRange != null &&
                match.range.first <= balanceRange.last &&
                match.range.last >= balanceRange.first
            if (overlapsBalance) continue
            return SelectedAmount(
                amount = AmountMatch(value, "ریال", match.range.first, match.range.last + 1),
                label = match.groupValues[1],
                sign = signAfter(text, match.range.last + 1),
                score = 0,
            )
        }
        return null
    }

    /**
     * Final fallback for banks that invent new labels (`حواله پل`, `انتقالی`,
     * `خریداینترنتی`, …): a bare number carrying an explicit trailing sign is an amount
     * regardless of the word before it. The sign must not be followed by a digit, which
     * keeps the dash inside `0917-09:58` and `1405/04/01` from looking like a minus.
     */
    private fun selectSignedAmount(text: String, balanceRange: IntRange?): SelectedAmount? {
        for (match in SIGNED_BARE_AMOUNT.findAll(text)) {
            val digits = match.groupValues[1].filter { it.isDigit() }
            if (digits.length < 3) continue
            val value = digits.toLongOrNull() ?: continue
            if (value <= 0L) continue
            val overlapsBalance = balanceRange != null &&
                match.range.first <= balanceRange.last &&
                match.range.last >= balanceRange.first
            if (overlapsBalance) continue
            return SelectedAmount(
                amount = AmountMatch(value, "ریال", match.range.first, match.range.last + 1),
                label = null,
                sign = match.groupValues[2][0],
                score = 0,
            )
        }
        return null
    }

    private fun looksLikeDateTail(text: String, index: Int): Boolean {
        var i = index
        while (i < text.length && text[i] == ' ') i++
        if (i >= text.length || text[i] !in "/-:.") return false
        var j = i + 1
        while (j < text.length && text[j] == ' ') j++
        return j < text.length && text[j].isDigit()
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

    /**
     * Bank SMS encode the direction as a trailing sign: `برداشت:4,750,000-` and
     * `انتقال:7,000,000+`. The sign wins over keywords because `انتقال` is used for
     * both outgoing and incoming transfers.
     */
    private fun signAfter(text: String, index: Int): Char? {
        var i = index
        while (i < text.length && text[i] == ' ') i++
        return if (i < text.length && text[i] in "+-−") text[i] else null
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

    private fun detectType(text: String, amountLabel: String?, sign: Char?): TransactionType? {
        // A trailing sign is explicit and unambiguous; it overrides keywords.
        when (sign) {
            '+' -> return TransactionType.INCOME
            '-', '−' -> return TransactionType.EXPENSE
        }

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

    private fun extractLastFour(text: String, accountSuffix: String?): String? {
        MASKED_DIGITS.find(text)?.let { match ->
            val trailing = match.groupValues[2].filter { it.isDigit() }
            if (trailing.length >= 2) return trailing.takeLast(4)
        }

        // An unmasked 16-digit card number, when the bank prints the whole thing.
        CARD_16.find(text)?.value?.let { return it.takeLast(4) }

        CARD_LABEL.find(text)?.let { match ->
            val digits = match.groupValues[1].filter { it.isDigit() }
            if (digits.length >= 2) return digits.takeLast(4)
        }

        return accountSuffix?.takeLast(4)
    }

    /**
     * Last five digits of the account number, e.g. `شماره حساب: 1234567890` -> `67890`.
     *
     * Banks also print a masked form (`حساب: 0105...89`); in that case the visible digits
     * are all we have, and [extractLastFour] still gets a usable hint from them.
     */
    private fun extractAccountSuffix(text: String): String? {
        for (match in ACCOUNT_LABEL.findAll(text)) {
            val prefix = text.substring(maxOf(0, match.range.first - 16), match.range.first)
            if (prefix.contains("موجودی") || prefix.contains("مانده") ||
                prefix.contains("باقی‌مانده") || prefix.contains("باقیمانده") ||
                prefix.contains("قابل برداشت")
            ) {
                continue
            }
            // `به حساب 25,000,000 ریال` names the amount, not an account number.
            val after = text.substring(minOf(text.length, match.range.last + 1)).trimStart()
            if (after.startsWith("ریال") || after.startsWith("تومان") || after.startsWith("تومن")) {
                continue
            }
            val digits = match.groupValues[1].filter { it.isDigit() }
            if (digits.length >= 2) return digits.takeLast(ACCOUNT_SUFFIX_LENGTH)
        }
        return null
    }

    private data class ParsedDate(val timestamp: Long, val fromMessage: Boolean)

    private fun extractTimestamp(text: String, fallback: Long): ParsedDate {
        JALALI_DATE.find(text)?.let { return parseFullDate(it, text, fallback) }
        SHORT_MONTH_DAY_TIME.find(text)?.let { return parseMonthDayTime(it, fallback) }
        return ParsedDate(fallback, fromMessage = false)
    }

    private fun parseFullDate(match: MatchResult, text: String, fallback: Long): ParsedDate {
        val values = match.groupValues
        val rawYear = values[1].toIntOrNull() ?: return ParsedDate(fallback, false)
        // Two-digit years (`03/08/12`) are common; they belong to the 1400s.
        val year = when (rawYear) {
            in 1300..1500 -> rawYear
            in 0..99 -> 1400 + rawYear
            else -> return ParsedDate(fallback, false)
        }
        val month = values[2].toIntOrNull() ?: return ParsedDate(fallback, false)
        val day = values[3].toIntOrNull() ?: return ParsedDate(fallback, false)
        if (month !in 1..12) return ParsedDate(fallback, false)
        if (day !in 1..JalaliCalendar.daysInMonth(year, month)) return ParsedDate(fallback, false)

        // Time may sit next to the date (`1403/08/12-14:30`), after the word ساعت, or on
        // its own line; fall back to the first clock-looking value anywhere in the message.
        val time = if (values[4].isNotBlank()) {
            Triple(values[4], values[5], values[6])
        } else {
            TIME_ONLY.find(text)?.let {
                Triple(it.groupValues[1], it.groupValues[2], it.groupValues[3])
            }
        }
        return ParsedDate(
            timestamp = timestampAt(year, month, day, time),
            fromMessage = true,
        )
    }

    /**
     * Bank Melli prints the date as `MMDD-HH:MM` (`0916-22:33`) without a year; the
     * year comes from the SMS receive time.
     */
    private fun parseMonthDayTime(match: MatchResult, fallback: Long): ParsedDate {
        val month = match.groupValues[1].toIntOrNull() ?: return ParsedDate(fallback, false)
        val day = match.groupValues[2].toIntOrNull() ?: return ParsedDate(fallback, false)
        val year = JalaliDate.fromEpochMillis(fallback).year
        if (month !in 1..12) return ParsedDate(fallback, false)
        if (day !in 1..JalaliCalendar.daysInMonth(year, month)) return ParsedDate(fallback, false)
        val time = Triple(match.groupValues[3], match.groupValues[4], match.groupValues[5])
        return ParsedDate(timestampAt(year, month, day, time), fromMessage = true)
    }

    private fun timestampAt(
        year: Int,
        month: Int,
        day: Int,
        time: Triple<String, String, String>?,
    ): Long {
        val hour = time?.first?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val minute = time?.second?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val second = time?.third?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return JalaliDate(year, month, day).startOfDayMillis() +
            hour * 3_600_000L + minute * 60_000L + second * 1_000L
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

    private const val MINUS_SIGN = """[-−–—]"""

    // Dots are also accepted as thousands separators: "1.234.567 ریال" is common.
    private val CURRENCY_AMOUNT = Regex("""(\d(?:[\d,.\s]*\d)?)\s*(ریال|تومان|تومن)""")

    // A reported balance may be negative (overdraft): "-7,000,000 ریال", "7,000,000- ریال",
    // "۷,۰۰۰,۰۰۰- ریال" or "7,000,000 ریال-". The sign can be on either side of the number.
    private val BALANCE = Regex(
        """(?:مانده|موجودی|باقیمانده)(?:\s*(?:حساب|کارت))?(?:\s*شما)?""" +
            """(?:\s*(?:قابل\s*برداشت|قابل\s*استفاده|در\s*دسترس))?""" +
            """\s*[:=]?\s*($MINUS_SIGN)?\s*(\d(?:[\d,.\s]*\d)?)\s*($MINUS_SIGN)?\s*""" +
            """(ریال|تومان|تومن)(?:\s*($MINUS_SIGN))?""",
    )

    private val BARE_BALANCE = Regex(
        """(?:مانده|موجودی|باقیمانده)(?:\s*(?:حساب|کارت))?(?:\s*شما)?""" +
            """(?:\s*(?:قابل\s*برداشت|قابل\s*استفاده|در\s*دسترس))?""" +
            """\s*[:=]?\s*($MINUS_SIGN)?\s*(\d[\d,.]*)(?:\s*($MINUS_SIGN))?""",
    )

    private val JALALI_DATE = Regex(
        """(\d{2,4})\s*[/\-.]\s*(\d{1,2})\s*[/\-.]\s*(\d{1,2})""" +
            """(?:[\s\-–—]*(?:ساعت)?[\s\-–—]*(\d{1,2}):(\d{2})(?::(\d{2}))?)?""",
    )

    /** `MMDD-HH:MM`, e.g. `0916-22:33`; the year is implied by the receive time. */
    private val SHORT_MONTH_DAY_TIME = Regex(
        """(?<![\d/.\-])(\d{2})(\d{2})-(\d{2}):(\d{2})(?::(\d{2}))?""",
    )

    private val TIME_ONLY = Regex("""(\d{1,2}):(\d{2})(?::(\d{2}))?""")

    private val CARD_16 = Regex("""(?<!\d)\d{16}(?!\d)""")

    private val MASKED_DIGITS = Regex("""(\d{2,8})[\s.\u2026*xX•\-]{2,}(\d{2,6})""")

    private val CARD_LABEL = Regex(
        """کارت\s*(?:شماره)?\s*[:=]?\s*(\d{4,26})""",
    )

    // Possessive quantifiers stop the engine backtracking a long account number down to
    // a short "amount" when the text after it turns out to be a currency word.
    private val ACCOUNT_LABEL = Regex(
        """(?:شماره\s*حساب|حساب)\s*(?:شماره)?\s*(?:شما)?\s*[:=]?\s*""" +
            """((?:\d{4,26}+)|(?:\d{2,5}+(?:[\s\-]\d{2,5}+){1,5}+))""",
    )

    /** Fallback for SMS that say `مبلغ: 1,500,000` without a ریال/تومان suffix. */
    private val BARE_AMOUNT = Regex(
        """(حواله\s*پل|حواله|خرید\s*اینترنتی|خرید|انتقالی|انتقال|برداشت|پرداخت|واریز|کسر|افزایش|مبلغ)""" +
            """\s*[:=]?\s*(\d[\d,.]*)""",
    )

    /**
     * A bare number with a trailing sign, used when the bank invents a label the parser
     * does not know yet. Signed amounts are unambiguous, so the label can be ignored.
     */
    private val SIGNED_BARE_AMOUNT = Regex("""(\d[\d,.]*)\s*([+\-−])(?!\s*\d)""")

    private const val ACCOUNT_SUFFIX_LENGTH = 5

    private val AMOUNT_LABELS = listOf(
        "انتقال وجه",
        "برداشت وجه",
        "واریز وجه",
        "خرید اینترنتی",
        "خریداینترنتی",
        "پرداخت اینترنتی",
        "کارت به کارت",
        "خرید شارژ",
        "برداشت نقدی",
        "حواله پل",
        "مبلغ",
        "برداشت",
        "واریز",
        "خرید",
        "پرداخت",
        "انتقالی",
        "انتقال",
        "حواله",
        "کسر",
        "افزایش",
        "سود",
        "دریافت",
        "بستانکار",
        "بدهکار",
    )

    private val EXPENSE_LABELS = setOf(
        "برداشت", "خرید", "خرید اینترنتی", "خریداینترنتی", "پرداخت", "انتقال",
        "انتقالی", "حواله", "حواله پل", "کسر", "بدهکار",
    )
    private val INCOME_LABELS = setOf("واریز", "افزایش", "سود", "دریافت", "بستانکار")

    private val EXPENSE_KEYWORDS = mapOf(
        "برداشت" to 3,
        "خرید" to 3,
        "کسر" to 3,
        "پرداخت" to 2,
        "انتقال از" to 2,
        "بدهکار" to 2,
        "شارژ" to 2,
        "قبض" to 1,
        "انتقال" to 1,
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
        "واریزی" to 2,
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
        // Generic "خرید" appears in promotions too, so require the transaction phrasing.
        "خرید از",
        "خرید شارژ",
        "خرید اینترنتی",
        "پرداخت",
        "انتقال",
        "شارژ",
        "قبض",
    )

    private val POS_WORD = Regex("""\bpos\b""")
}
