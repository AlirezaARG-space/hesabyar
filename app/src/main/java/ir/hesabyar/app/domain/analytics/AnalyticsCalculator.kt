package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.ledger.BalanceDeltas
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
     * Total balance of the active accounts at the end of [month].
     *
     * Each card uses the last balance its bank reported on or before the month end (`مانده`
     * in the SMS), then applies any later movements up to that point. Only when a card has
     * never reported a balance does it fall back to today's stored balance minus every
     * movement after [month]. Accounts whose first transaction is after [month] are treated
     * as not existing yet, so a card added later does not leak its opening balance into
     * older months. Internal transfers move money between two of the user's accounts, so
     * they cancel out in the total.
     */
    fun endOfMonthBalance(
        accounts: List<Account>,
        transactions: List<Transaction>,
        month: JalaliDate,
    ): Long = balanceAt(
        accounts = accounts,
        transactions = transactions,
        endMillis = JalaliCalendar.monthRange(month).last,
    )

    /** Same as [endOfMonthBalance] but for any instant (e.g. the end of a Jalali year). */
    fun balanceAt(
        accounts: List<Account>,
        transactions: List<Transaction>,
        endMillis: Long,
    ): Long = accounts.asSequence()
        .filter { it.isActive }
        .mapNotNull { accountBalanceAt(it, transactions, endMillis) }
        .sumOf { it }

    /**
     * Balance of one card at [endMillis].
     *
     * Returns null when the card had no activity at or before that instant, which lets
     * callers treat it as not existing yet and leave it out of historical totals.
     */
    fun accountBalanceAt(
        account: Account,
        transactions: List<Transaction>,
        endMillis: Long,
    ): Long? {
        // A reported balance always belongs to the row's own account, never to the
        // destination of a transfer, so only `accountId` rows can anchor the balance.
        val anchor = transactions.asSequence()
            .filter {
                it.accountId == account.id &&
                    it.balanceAfterRials != null &&
                    it.timestamp <= endMillis
            }
            .maxWithOrNull(compareBy({ it.timestamp }, { it.id }))

        if (anchor != null) {
            return anchor.balanceAfterRials!! + netDelta(
                transactions = transactions,
                accountId = account.id,
                fromExclusiveTimestamp = anchor.timestamp,
                fromExclusiveId = anchor.id,
                toInclusiveTimestamp = endMillis,
            )
        }

        val firstActivityAt = transactions.asSequence()
            .filter { it.touches(account.id) }
            .minOfOrNull { it.timestamp }
        if (firstActivityAt == null || firstActivityAt > endMillis) return null

        val laterNet = netDelta(
            transactions = transactions,
            accountId = account.id,
            fromExclusiveTimestamp = endMillis,
            fromExclusiveId = Long.MAX_VALUE,
            toInclusiveTimestamp = Long.MAX_VALUE,
        )
        return account.balanceRials - laterNet
    }

    private fun Transaction.touches(accountId: Long): Boolean =
        this.accountId == accountId || targetAccountId == accountId

    private fun netDelta(
        transactions: List<Transaction>,
        accountId: Long,
        fromExclusiveTimestamp: Long,
        fromExclusiveId: Long,
        toInclusiveTimestamp: Long,
    ): Long = transactions.asSequence()
        .filter {
            it.timestamp <= toInclusiveTimestamp &&
                (it.timestamp > fromExclusiveTimestamp ||
                    (it.timestamp == fromExclusiveTimestamp && it.id > fromExclusiveId))
        }
        .flatMap { BalanceDeltas.forTransaction(it).asSequence() }
        .filter { it.accountId == accountId }
        .sumOf { it.deltaRials }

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
