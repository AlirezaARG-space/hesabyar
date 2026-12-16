package ir.hesabyar.app.domain.debt

import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.sms.SmsTextNormalizer

/**
 * Decides which incoming bank SMS can be treated as a loan/installment repayment and which debt it
 * belongs to.
 *
 * Only messages whose text mentions a loan or installment word qualify, so ordinary card-purchase
 * SMS on the same account are never mistaken for a repayment. Among the debts linked to the same
 * account, only those with automatic SMS linking enabled and something still unpaid are
 * candidates; if more than one qualifies the match is ambiguous and is left for a manual link from
 * the transaction's detail screen.
 */
object DebtSmsMatcher {

    /** Loan/installment markers checked against the normalized SMS body. */
    val LOAN_KEYWORDS = listOf("قسط", "اقساط", "وام", "تسهیلات", "قرض", "بدهی")

    fun looksLikeLoanPayment(smsBody: String): Boolean {
        val normalized = SmsTextNormalizer.normalize(smsBody)
        return LOAN_KEYWORDS.any { keyword -> normalized.contains(keyword) }
    }

    /** The single auto-link debt for [accountId], or null when none or several candidates exist. */
    fun pickAutoLinkDebt(debts: List<Debt>, accountId: Long): Debt? =
        debts.filter { debt -> isCandidate(debt, accountId) }.singleOrNull()

    private fun isCandidate(debt: Debt, accountId: Long): Boolean =
        debt.accountId == accountId &&
            debt.autoLinkSms &&
            (debt.totalAmountRials - debt.paidAmountRials.coerceAtMost(debt.totalAmountRials)) > 0L
}
