package ir.hesabyar.app.domain.analytics

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorTest {

    private fun tx(
        amount: Long,
        type: TransactionType,
        date: JalaliDate,
        category: String? = null,
        id: Long = 0L,
        accountId: Long = 1L,
        targetAccountId: Long? = null,
        balanceAfterRials: Long? = null,
    ) = Transaction(
        id = id,
        accountId = accountId,
        targetAccountId = targetAccountId,
        type = type,
        amountRials = amount,
        categoryId = category?.let { 1L },
        timestamp = JalaliCalendar.toEpochMillis(date),
        categoryName = category,
        balanceAfterRials = balanceAfterRials,
    )

    private fun account(
        id: Long,
        balanceRials: Long,
        isActive: Boolean = true,
    ) = Account(
        id = id,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        balanceRials = balanceRials,
        colorHex = "#B71C1C",
        isActive = isActive,
    )

    @Test
    fun `expense breakdown groups categories and ignores income and transfers`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(1_000_000L, TransactionType.EXPENSE, month, "خوراک", 1L),
            tx(500_000L, TransactionType.EXPENSE, month, "خوراک", 2L),
            tx(500_000L, TransactionType.EXPENSE, month, "حمل‌ونقل", 3L),
            tx(9_000_000L, TransactionType.EXPENSE, month, null, 4L),
            tx(7_000_000L, TransactionType.INCOME, month, "حقوق", 5L),
            tx(3_000_000L, TransactionType.INTERNAL_TRANSFER, month, null, 6L),
        )

        val slices = AnalyticsCalculator.expenseBreakdown(transactions)

        assertEquals(3, slices.size)
        assertEquals("بدون دسته‌بندی", slices[0].name)
        assertEquals(9_000_000L, slices[0].amountRials)
        assertEquals("خوراک", slices[1].name)
        assertEquals(1_500_000L, slices[1].amountRials)
        assertEquals(11_000_000L, slices.sumOf { it.amountRials })
        assertTrue(slices.sumOf { it.shareBasisPoints } in 9_990..10_010)
    }

    @Test
    fun `monthly series covers six months ending at the selected month`() {
        val end = JalaliDate(1403, 12, 15)
        val transactions = listOf(
            tx(1_000_000L, TransactionType.INCOME, JalaliDate(1403, 7, 10)),
            tx(2_000_000L, TransactionType.EXPENSE, JalaliDate(1403, 7, 10)),
            tx(3_000_000L, TransactionType.INCOME, JalaliDate(1403, 12, 1)),
            tx(4_000_000L, TransactionType.EXPENSE, JalaliDate(1403, 12, 2)),
            tx(9_000_000L, TransactionType.INCOME, JalaliDate(1403, 6, 1)),
        )

        val series = AnalyticsCalculator.monthlySeries(transactions, end)

        assertEquals(6, series.size)
        assertEquals(JalaliDate(1403, 7, 1).month, series.first().month.month)
        assertEquals(JalaliDate(1403, 12, 1).month, series.last().month.month)
        assertEquals(1_000_000L, series.first().incomeRials)
        assertEquals(2_000_000L, series.first().expenseRials)
        assertEquals(3_000_000L, series.last().incomeRials)
        assertEquals(4_000_000L, series.last().expenseRials)
        // The month before the window is not included.
        assertTrue(series.none { it.incomeRials == 9_000_000L })
    }

    @Test
    fun `shift month crosses the year in both directions`() {
        assertEquals(
            JalaliDate(1402, 12, 1),
            AnalyticsCalculator.shiftMonth(JalaliDate(1403, 1, 1), -1),
        )
        assertEquals(
            JalaliDate(1404, 1, 1),
            AnalyticsCalculator.shiftMonth(JalaliDate(1403, 12, 1), 1),
        )
    }

    @Test
    fun `end of month balance removes later income and expense`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(1_000_000L, TransactionType.INCOME, JalaliDate(1403, 9, 10)),
            tx(500_000L, TransactionType.INCOME, JalaliDate(1403, 10, 5)),
            tx(200_000L, TransactionType.EXPENSE, JalaliDate(1403, 10, 6)),
            tx(900_000L, TransactionType.EXPENSE, JalaliDate(1403, 12, 1)),
        )

        val balance = AnalyticsCalculator.endOfMonthBalance(
            accounts = listOf(account(1L, balanceRials = 1_000_000L)),
            transactions = transactions,
            month = month,
        )

        // 1,000,000 - 500,000 + 200,000 + 900,000
        assertEquals(1_600_000L, balance)
    }

    @Test
    fun `an account added after the month does not leak into older balances`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(300_000L, TransactionType.EXPENSE, JalaliDate(1403, 9, 12), accountId = 1L),
            tx(1_000_000L, TransactionType.INCOME, JalaliDate(1404, 1, 3), accountId = 2L),
        )

        val balance = AnalyticsCalculator.endOfMonthBalance(
            accounts = listOf(
                account(1L, balanceRials = 700_000L),
                account(2L, balanceRials = 5_000_000L),
            ),
            transactions = transactions,
            month = month,
        )

        assertEquals(700_000L, balance)
    }

    @Test
    fun `internal transfers cancel out of the historical total`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(2_000_000L, TransactionType.INCOME, JalaliDate(1403, 9, 2), accountId = 1L),
            tx(2_000_000L, TransactionType.INCOME, JalaliDate(1403, 9, 2), accountId = 2L),
            tx(
                2_000_000L,
                TransactionType.INTERNAL_TRANSFER,
                JalaliDate(1403, 10, 1),
                accountId = 1L,
                targetAccountId = 2L,
            ),
        )

        val balance = AnalyticsCalculator.endOfMonthBalance(
            accounts = listOf(
                account(1L, balanceRials = 500_000L),
                account(2L, balanceRials = 3_500_000L),
            ),
            transactions = transactions,
            month = month,
        )

        assertEquals(4_000_000L, balance)
    }

    @Test
    fun `reported sms balance wins over the back-computed balance`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(
                amount = 1_000_000L,
                type = TransactionType.INCOME,
                date = JalaliDate(1403, 9, 10),
                balanceAfterRials = 5_000_000L,
            ),
            tx(2_000_000L, TransactionType.INCOME, JalaliDate(1403, 10, 5)),
        )

        val balance = AnalyticsCalculator.endOfMonthBalance(
            // Today's balance is deliberately unrelated to the September history.
            accounts = listOf(account(1L, balanceRials = 100_000L)),
            transactions = transactions,
            month = month,
        )

        assertEquals(5_000_000L, balance)
    }

    @Test
    fun `movements after the last reported balance still adjust the month`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(
                amount = 200_000L,
                type = TransactionType.EXPENSE,
                date = JalaliDate(1403, 9, 5),
                balanceAfterRials = 2_000_000L,
            ),
            tx(300_000L, TransactionType.EXPENSE, JalaliDate(1403, 9, 20)),
            tx(900_000L, TransactionType.EXPENSE, JalaliDate(1403, 10, 1)),
        )

        val balance = AnalyticsCalculator.endOfMonthBalance(
            accounts = listOf(account(1L, balanceRials = 100_000L)),
            transactions = transactions,
            month = month,
        )

        assertEquals(1_700_000L, balance)
    }

    @Test
    fun `a transfer balance belongs to the source card only`() {
        val month = JalaliDate(1403, 9, 1)
        val transactions = listOf(
            tx(
                amount = 1_000_000L,
                type = TransactionType.INTERNAL_TRANSFER,
                date = JalaliDate(1403, 9, 10),
                accountId = 1L,
                targetAccountId = 2L,
                balanceAfterRials = 4_000_000L,
            ),
        )

        val source = AnalyticsCalculator.accountBalanceAt(
            account(1L, balanceRials = 4_000_000L),
            transactions,
            JalaliCalendar.monthRange(month).last,
        )
        val destination = AnalyticsCalculator.accountBalanceAt(
            account(2L, balanceRials = 1_000_000L),
            transactions,
            JalaliCalendar.monthRange(month).last,
        )

        assertEquals(4_000_000L, source)
        assertEquals(1_000_000L, destination)
    }
}
