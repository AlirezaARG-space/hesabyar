package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import kotlin.math.roundToInt

/** One expense category and its share of the selected month. */
data class CategorySlice(
    val name: String,
    val amountRials: Long,
    /** Share of [totalRials] in basis points (10000 = 100%). */
    val shareBasisPoints: Int,
)

/** Income/expense totals for one Jalali month. */
data class MonthSeries(
    val month: JalaliDate,
    val label: String,
    val incomeRials: Long,
    val expenseRials: Long,
)

/**
 * Pure analytics used by the dashboard; no Android dependency so it stays unit-testable.
 *
 * Internal transfers are deliberately excluded from both income and expense.
 */
object AnalyticsCalculator {

    const val UNCATEGORIZED = "بدون دسته‌بندی"

    fun expenseBreakdown(transactions: List<Transaction>): List<CategorySlice> {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amountRials }
        if (total <= 0L) return emptyList()

        return expenses
            .groupBy { it.categoryName?.takeIf { name -> name.isNotBlank() } ?: UNCATEGORIZED }
            .map { (name, rows) ->
                val amount = rows.sumOf { it.amountRials }
                CategorySlice(
                    name = name,
                    amountRials = amount,
                    shareBasisPoints = ((amount.toDouble() / total) * 10_000.0).roundToInt(),
                )
            }
            .sortedByDescending { it.amountRials }
    }

    /** The last [months] Jalali months ending at [endMonth], oldest first. */
    fun monthlySeries(
        transactions: List<Transaction>,
        endMonth: JalaliDate,
        months: Int = 6,
    ): List<MonthSeries> {
        check(months > 0) { "months must be positive" }
        return (months - 1 downTo 0).map { offset ->
            val month = shiftMonth(endMonth, -offset)
            val income = transactions
                .filter {
                    it.type == TransactionType.INCOME &&
                        JalaliDate.fromEpochMillis(it.timestamp).let { date ->
                            date.year == month.year && date.month == month.month
                        }
                }
                .sumOf { it.amountRials }
            val expense = transactions
                .filter {
                    it.type == TransactionType.EXPENSE &&
                        JalaliDate.fromEpochMillis(it.timestamp).let { date ->
                            date.year == month.year && date.month == month.month
                        }
                }
                .sumOf { it.amountRials }
            MonthSeries(
                month = month,
                label = JalaliCalendar.MONTH_NAMES[month.month - 1],
                incomeRials = income,
                expenseRials = expense,
            )
        }
    }

    /**
     * Total balance of the active accounts at the end of [month], derived from today's
     * stored balances by removing every income/expense that happened afterwards.
     *
     * Accounts whose first transaction is after [month] are treated as not existing yet, so
     * a card added later does not leak its opening balance into older months. Internal
     * transfers move money between two of the user's accounts, so they cancel out in the
     * total and are ignored here.
     */
    fun endOfMonthBalance(
        accounts: List<Account>,
        transactions: List<Transaction>,
        month: JalaliDate,
    ): Long {
        val monthEnd = JalaliCalendar.monthRange(month).last
        val firstTransactionAt = transactions
            .groupBy { it.accountId }
            .mapValues { (_, rows) -> rows.minOf { it.timestamp } }

        return accounts.asSequence()
            .filter { it.isActive }
            .filter { account -> (firstTransactionAt[account.id] ?: Long.MAX_VALUE) <= monthEnd }
            .sumOf { account ->
                val laterNet = transactions.asSequence()
                    .filter { it.accountId == account.id && it.timestamp > monthEnd }
                    .sumOf { transaction ->
                        when (transaction.type) {
                            TransactionType.INCOME -> transaction.amountRials
                            TransactionType.EXPENSE -> -transaction.amountRials
                            TransactionType.INTERNAL_TRANSFER -> 0L
                        }
                    }
                account.balanceRials - laterNet
            }
    }

    /** Jalali month arithmetic that keeps the day within the target month. */
    fun shiftMonth(date: JalaliDate, delta: Int): JalaliDate {
        var year = date.year
        var month = date.month + delta
        while (month > 12) {
            month -= 12
            year += 1
        }
        while (month < 1) {
            month += 12
            year -= 1
        }
        val day = date.day.coerceAtMost(JalaliCalendar.daysInMonth(year, month))
        return JalaliDate(year, month, day)
    }
}
