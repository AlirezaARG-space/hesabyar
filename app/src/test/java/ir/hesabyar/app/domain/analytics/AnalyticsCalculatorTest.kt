package ir.hesabyar.app.domain.analytics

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
    ) = Transaction(
        id = id,
        accountId = 1L,
        type = type,
        amountRials = amount,
        categoryId = category?.let { 1L },
        timestamp = JalaliCalendar.toEpochMillis(date),
        categoryName = category,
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
}
