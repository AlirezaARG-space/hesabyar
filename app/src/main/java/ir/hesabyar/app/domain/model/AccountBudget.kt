package ir.hesabyar.app.domain.model

import ir.hesabyar.app.util.JalaliDate

/**
 * A monthly spending ceiling for one account and one Jalali month.
 *
 * Budgets are per month so next month can be planned while this month is still running.
 * A `(accountId, year, month)` pair is unique; clearing a budget deletes the row.
 */
data class AccountBudget(
    val accountId: Long,
    val year: Int,
    val month: Int,
    val budgetRials: Long,
) {
    val monthStart: JalaliDate get() = JalaliDate(year, month, 1)

    fun isFor(date: JalaliDate): Boolean = year == date.year && month == date.month
}
