package ir.hesabyar.app.domain.credit

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.IncomeProfile
import ir.hesabyar.app.domain.model.IncomeType
import ir.hesabyar.app.util.PersianDigits
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Rules for the «حساب جاری» overdraft (اضافه برداشت) simulation.
 *
 * Iranian current accounts may have an agreed overdraft ceiling with profit/interest charged on
 * the negative balance. Neither the ceiling nor the rate is universal — each bank sets them in
 * the account contract (salary-based facilities, average balance, collateral, etc.) — so the
 * app treats both as user-editable values and only offers clearly labelled suggestions:
 *
 * - suggested ceiling: 3× fixed monthly salary for salaried employees, 1× average monthly income
 *   for freelancers/variable earners;
 * - default annual rate: 24.00% (editable per account), used only for the simulator.
 */
object OverdraftPolicy {

    const val FIXED_SALARY_LIMIT_MONTHS = 3
    const val FLEXIBLE_INCOME_LIMIT_MONTHS = 1
    const val DAYS_PER_YEAR = 365
    const val MAX_RATE_BPS = 10_000

    /** Suggested overdraft ceiling in Rials; 0 when income is unknown. */
    fun suggestedLimitRials(profile: IncomeProfile?): Long {
        if (profile == null) return 0L
        return suggestedLimitRials(profile.incomeType, profile.monthlyIncomeRials)
    }

    fun suggestedLimitRials(type: IncomeType?, monthlyIncomeRials: Long): Long {
        if (type == null || monthlyIncomeRials <= 0L) return 0L
        val months = when (type) {
            IncomeType.FIXED_SALARY -> FIXED_SALARY_LIMIT_MONTHS
            IncomeType.FLEXIBLE -> FLEXIBLE_INCOME_LIMIT_MONTHS
        }
        return if (monthlyIncomeRials > Long.MAX_VALUE / months) {
            Long.MAX_VALUE
        } else {
            monthlyIncomeRials * months
        }
    }

    /** Human-readable multiplier explanation for the suggestion. */
    fun suggestionFactorFa(type: IncomeType?): String = when (type) {
        IncomeType.FIXED_SALARY -> "$FIXED_SALARY_LIMIT_MONTHS برابر حقوق ماهانه (کارمند)"
        IncomeType.FLEXIBLE -> "$FLEXIBLE_INCOME_LIMIT_MONTHS برابر میانگین درآمد ماهانه (آزادکار)"
        null -> ""
    }

    /** Remaining spendable credit on a current account; other account types have none. */
    fun availableCreditRials(account: Account): Long =
        if (account.accountType == AccountType.CURRENT) {
            (account.balanceRials + account.overdraftLimitRials).coerceAtLeast(0L)
        } else {
            0L
        }

    /** How much more can be spent from [account] while respecting its type rules. */
    fun availableSpendRials(account: Account): Long =
        if (account.accountType == AccountType.CURRENT) {
            (account.balanceRials + account.overdraftLimitRials).coerceAtLeast(0L)
        } else {
            account.balanceRials.coerceAtLeast(0L)
        }

    /** Negative balance treated as overdraft debt in Rials. */
    fun overdraftDebtRials(balanceRials: Long): Long = (-balanceRials).coerceAtLeast(0L)

    /**
     * Returns a Persian error message when [projectedBalanceRials] breaks the account's type
     * rules, or null when the balance is allowed.
     */
    fun violationMessage(account: Account, projectedBalanceRials: Long): String? {
        if (projectedBalanceRials >= 0L) return null
        return when (account.accountType) {
            AccountType.SHORT_TERM, AccountType.QARZ_AL_HASANEH ->
                "این حساب «${account.accountType.labelFa}» است و امکان اضافه برداشت ندارد؛ موجودی کافی نیست."
            AccountType.CURRENT ->
                when {
                    account.overdraftLimitRials <= 0L ->
                        "این حساب جاری سقف اضافه برداشت ندارد. برای استفاده از اعتبار، سقف اضافه برداشت را در ویرایش حساب تنظیم کنید."
                    projectedBalanceRials < -account.overdraftLimitRials ->
                        "مبلغ از سقف اضافه برداشت این حساب بیشتر است."
                    else -> null
                }
        }
    }

    /**
     * Simple daily overdraft profit/interest in Rials on [debtRials], rounded half-up.
     * Integer basis points and BigDecimal keep money away from floating point.
     */
    fun dailyInterestRials(debtRials: Long, annualRateBps: Int): Long {
        if (debtRials <= 0L || annualRateBps <= 0) return 0L
        val rate = annualRateBps.coerceAtMost(MAX_RATE_BPS).toLong()
        return BigDecimal.valueOf(debtRials)
            .multiply(BigDecimal.valueOf(rate))
            .divide(BigDecimal.valueOf(10_000L * DAYS_PER_YEAR), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    /**
     * Parses a percentage written by the user (Persian/Latin digits, optional decimal point)
     * into basis points (24 -> 2400, 24.5 -> 2450). Returns null when invalid or above 100%.
     */
    fun parseRateBps(input: String): Int? {
        val normalized = PersianDigits.normalize(input)
            .trim()
            .replace('٫', '.')
            .replace(',', '.')
        if (normalized.isEmpty()) return null
        if (normalized.count { it == '.' } > 1) return null
        val parts = normalized.split('.')
        val wholeText = parts[0].ifEmpty { "0" }
        if (wholeText.length > 3 || !wholeText.all { it.isDigit() }) return null
        val fraction = parts.getOrNull(1).orEmpty()
        if (fraction.length > 2 || !fraction.all { it.isDigit() }) return null
        val whole = wholeText.toIntOrNull() ?: return null
        val fractionBps = when (fraction.length) {
            0 -> 0
            1 -> (fraction.toIntOrNull() ?: return null) * 10
            else -> fraction.toIntOrNull() ?: return null
        }
        val bps = whole * 100 + fractionBps
        return bps.takeIf { it in 0..MAX_RATE_BPS }
    }

    /** 2400 -> "24", 2450 -> "24.5", 2425 -> "24.25", for editing an existing account. */
    fun formatRatePercent(bps: Int): String {
        val safe = bps.coerceIn(0, MAX_RATE_BPS)
        val whole = safe / 100
        val fraction = safe % 100
        return when {
            fraction == 0 -> whole.toString()
            fraction % 10 == 0 -> "$whole.${fraction / 10}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }

    /** Sanitises free-form rate typing: Persian digits and a single decimal point, max 5 chars. */
    fun filterRateInput(raw: String): String {
        val normalized = PersianDigits.normalize(raw).replace('٫', '.')
        val builder = StringBuilder()
        var dots = 0
        for (ch in normalized) {
            when {
                ch.isDigit() -> builder.append(ch)
                ch == '.' && dots == 0 && builder.isNotEmpty() -> {
                    dots += 1
                    builder.append('.')
                }
            }
            if (builder.length >= 6) break
        }
        return builder.toString()
    }
}
