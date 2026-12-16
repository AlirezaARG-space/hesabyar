package ir.hesabyar.app.domain.model

/** «بانکی» (usually linked to one of the user's accounts) or «شخصی / سایر». */
enum class DebtKind { BANK, PERSONAL }

/**
 * Money the user owes.
 *
 * [totalAmountRials] is the original amount and [paidAmountRials] what has been repaid so far;
 * the remaining balance is always derived from those two numbers so it can never drift.
 *
 * A debt is either **due-dated** ([isContinuous] false, with [dueTimestamp] set to the start of
 * the chosen Jalali day) or **continuous** ([isContinuous] true, no due date): revolving balances
 * and informal loans that have no fixed deadline. A continuous debt is never shown as overdue.
 * Bank debts can optionally point at the account they belong to; deleting that account clears
 * the link without deleting the debt.
 *
 * [autoLinkSms] (bank debts with a linked account) turns on automatic SMS matching: an incoming
 * bank SMS that mentions a loan/installment word and belongs to that account is linked to this
 * debt as a repayment when it is the account's only auto-link debt. Manual linking/unlinking from
 * a transaction works regardless of this flag.
 */
data class Debt(
    val id: Long = 0L,
    val title: String,
    val creditor: String? = null,
    val kind: DebtKind = DebtKind.BANK,
    val accountId: Long? = null,
    val totalAmountRials: Long,
    val paidAmountRials: Long = 0L,
    val isContinuous: Boolean = false,
    val dueTimestamp: Long? = null,
    val createdAt: Long = 0L,
    val autoLinkSms: Boolean = false,
)
