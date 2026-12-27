package ir.hesabyar.app.domain.credit

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.IncomeProfile
import ir.hesabyar.app.domain.model.IncomeType

/**
 * Rules for the «حساب جاری» overdraft (اضافه برداشت).
 *
 * Iranian current accounts may have an agreed overdraft ceiling set by the bank per contract
 * (salary-based facilities, average balance, collateral, etc.). The app treats the ceiling as a
 * user-editable value with a clearly labelled suggestion:
 *
 * - suggested ceiling: 3× fixed monthly salary for salaried employees, 1× average monthly income
 *   for freelancers/variable earners.
 *
 * Profit/interest on the negative balance is intentionally not modelled for now
 * (`overdraftRateBps` remains only in the database/backup for backward compatibility).
 */
object OverdraftPolicy {

    const val FIXED_SALARY_LIMIT_MONTHS = 3
    const val FLEXIBLE_INCOME_LIMIT_MONTHS = 1

    /** Kept for legacy backup/save validation of the hidden rate column. */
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

    /**
     * Remaining credit for a current account balance/ceiling pair: `balance + ceiling`, never
     * below zero. Example: ceiling 14, balance -7 → 7 still available.
     */
    fun availableCreditRials(balanceRials: Long, overdraftLimitRials: Long): Long =
        (balanceRials + overdraftLimitRials).coerceAtLeast(0L)

    /** Remaining spendable credit on a current account; other account types have none. */
    fun availableCreditRials(account: Account): Long =
        if (account.accountType == AccountType.CURRENT) {
            availableCreditRials(account.balanceRials, account.overdraftLimitRials)
        } else {
            0L
        }

    /** How much more can be spent from [account] while respecting its type rules. */
    fun availableSpendRials(account: Account): Long =
        if (account.accountType == AccountType.CURRENT) {
            availableCreditRials(account.balanceRials, account.overdraftLimitRials)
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
            AccountType.SHORT_TERM, AccountType.QARZ_AL_HASANEH, AccountType.CASH ->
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
}
