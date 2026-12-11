package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountBudget
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlin.math.roundToInt

/**
 * One account and how much of its monthly spending limit is used.
 *
 * Budgets are whole-account budgets: every `EXPENSE` row on the card counts, whether it was
 * entered by hand or imported from an SMS, and whatever category it carries (or does not).
 */
data class AccountBudgetStatus(
    val accountId: Long,
    val bankName: String,
    val lastFour: String,
    val colorHex: String,
    val tag: String?,
    val budgetRials: Long,
    val spentRials: Long,
) {
    val remainingRials: Long get() = budgetRials - spentRials
    val isOverBudget: Boolean get() = spentRials > budgetRials

    /** 0..∞; over-budget accounts report more than 100, never clamped. */
    val usedPercent: Int
        get() = if (budgetRials <= 0L) {
            0
        } else {
            ((spentRials.toDouble() / budgetRials.toDouble()) * 100.0).roundToInt()
        }
}

/** Budget state of every active account that has a limit for one month, plus combined totals. */
data class AccountBudgetSummary(
    val rows: List<AccountBudgetStatus> = emptyList(),
    val totalBudgetRials: Long = 0L,
    val totalSpentRials: Long = 0L,
) {
    val hasBudgets: Boolean get() = rows.isNotEmpty()
    val remainingRials: Long get() = totalBudgetRials - totalSpentRials
    val isOverBudget: Boolean get() = hasBudgets && totalSpentRials > totalBudgetRials
    val usedPercent: Int
        get() = if (totalBudgetRials <= 0L) {
            0
        } else {
            ((totalSpentRials.toDouble() / totalBudgetRials.toDouble()) * 100.0).roundToInt()
        }
}

/**
 * Pure monthly budget math for whole accounts.
 *
 * Only `EXPENSE` rows inside the Jalali month are summed. Income and internal transfers are
 * not spending, so they never consume a budget. Category is deliberately ignored: an SMS
 * expense that was never categorized still belongs to the account that paid it.
 *
 * Budgets are looked up per month, so the same calculator produces this month's progress and
 * next month's plan (which naturally has no spending yet).
 */
object AccountBudgetCalculator {

    /** Expense totals per account id for [month]; accounts with no spending are absent. */
    fun spentByAccount(
        transactions: List<Transaction>,
        month: JalaliDate,
    ): Map<Long, Long> {
        val range = JalaliCalendar.monthRange(month)
        return transactions.asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in range }
            .groupBy({ it.accountId }, { it.amountRials })
            .mapValues { (_, amounts) -> amounts.sum() }
    }

    /**
     * Budgets for [month]. [budgets] may contain other months (the budget screen observes all
     * rows); only matching rows are used. Rows are ordered by usage, then by bank/last four.
     */
    fun summarize(
        accounts: List<Account>,
        budgets: List<AccountBudget>,
        transactions: List<Transaction>,
        month: JalaliDate,
    ): AccountBudgetSummary {
        val spent = spentByAccount(transactions, month)
        val limits = budgets.asSequence()
            .filter { it.isFor(month) && it.budgetRials > 0L }
            .associate { it.accountId to it.budgetRials }

        val rows = accounts.asSequence()
            .filter { it.isActive }
            .mapNotNull { account ->
                val budget = limits[account.id] ?: return@mapNotNull null
                AccountBudgetStatus(
                    accountId = account.id,
                    bankName = account.bankName,
                    lastFour = account.lastFourDigits,
                    colorHex = account.colorHex,
                    tag = account.budgetTag,
                    budgetRials = budget,
                    spentRials = spent[account.id] ?: 0L,
                )
            }
            .sortedWith(
                compareByDescending<AccountBudgetStatus> { it.usedPercent }
                    .thenBy { it.bankName }
                    .thenBy { it.lastFour },
            )
            .toList()

        return AccountBudgetSummary(
            rows = rows,
            totalBudgetRials = rows.sumOf { it.budgetRials },
            totalSpentRials = rows.sumOf { it.spentRials },
        )
    }
}
